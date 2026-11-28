package com.rms.db;

import com.rms.TestDatabase;
import com.rms.exception.ConflictException;
import com.rms.exception.ValidationException;
import com.rms.factory.MapFieldSource;
import com.rms.model.Reservation;
import com.rms.model.ReservationPurpose;
import com.rms.model.ResourceType;
import com.rms.model.SessionUser;
import com.rms.service.ImageStorageService;
import com.rms.service.MaintenanceService;
import com.rms.service.ReservationService;
import com.rms.service.ResourceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Database: simultaneous requests and transaction integrity")
class ConcurrencyAndTransactionDbTest {

    private static final LocalDate DAY = LocalDate.now().plusDays(7);
    private static final int THREADS = 20;

    private final ReservationService service = new ReservationService();

    @TempDir
    Path uploads;

    @BeforeEach
    void resetDatabase() {
        TestDatabase.reset();
    }

    /** Starts all tasks at exactly the same moment and collects each outcome (result or exception). */
    private static List<Object> runSimultaneously(List<Callable<Object>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        for (Callable<Object> task : tasks) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                try {
                    return task.call();
                } catch (Exception e) {
                    return e;
                }
            }));
        }
        ready.await(10, TimeUnit.SECONDS);
        go.countDown();
        List<Object> outcomes = new ArrayList<>();
        for (Future<Object> f : futures) {
            outcomes.add(f.get(60, TimeUnit.SECONDS));
        }
        pool.shutdown();
        return outcomes;
    }

    @Test
    @DisplayName("20 users request the same slot at the same moment: exactly one succeeds")
    void simultaneousRequestsForTheSameSlot() throws Exception {
        SessionUser[] students = TestDatabase.createStudents(THREADS);
        List<Callable<Object>> tasks = new ArrayList<>();
        for (SessionUser student : students) {
            tasks.add(() -> service.create(student, 1, DAY, LocalTime.of(10, 0), LocalTime.of(12, 0), ReservationPurpose.STUDY, null));
        }

        List<Object> outcomes = runSimultaneously(tasks);

        long successes = outcomes.stream().filter(o -> o instanceof Reservation).count();
        long conflicts = outcomes.stream().filter(o -> o instanceof ConflictException).count();
        System.out.printf("[concurrency] %d simultaneous requests -> %d accepted, %d refused as overlapping%n",
                THREADS, successes, conflicts);
        assertEquals(1, successes, "exactly one request may win the slot");
        assertEquals(THREADS - 1, conflicts, "every other request is refused because it overlaps");
        assertEquals(1, TestDatabase.count("SELECT COUNT(*) FROM reservations WHERE resource_id = 1 AND reservation_date = ?", DAY));
    }

    @Test
    @DisplayName("simultaneous overlapping (not identical) requests never produce overlapping bookings")
    void simultaneousStaggeredRequests() throws Exception {
        SessionUser[] students = TestDatabase.createStudents(THREADS);
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            SessionUser student = students[i];
            LocalTime start = LocalTime.of(8, 0).plusMinutes(30L * i); // 08:00, 08:30, 09:00, ... each lasting 1 hour
            tasks.add(() -> service.create(student, 1, DAY, start, start.plusHours(1), ReservationPurpose.STUDY, null));
        }
        runSimultaneously(tasks);

        int overlappingPairs = TestDatabase.count("""
                SELECT COUNT(*) FROM reservations a JOIN reservations b
                  ON a.resource_id = b.resource_id AND a.reservation_date = b.reservation_date AND a.id < b.id
                 AND a.start_time < b.end_time AND a.end_time > b.start_time
                WHERE a.resource_id = 1 AND a.status IN ('PENDING','APPROVED') AND b.status IN ('PENDING','APPROVED')""");
        int booked = TestDatabase.count("SELECT COUNT(*) FROM reservations WHERE resource_id = 1 AND reservation_date = ?", DAY);
        System.out.printf("[concurrency] %d staggered simultaneous requests -> %d booked, %d overlapping pairs%n",
                THREADS, booked, overlappingPairs);
        assertEquals(0, overlappingPairs);
        assertTrue(booked >= 1);
    }

    @Test
    @DisplayName("simultaneous approvals of two overlapping requests: only one is approved")
    void simultaneousApprovals() throws Exception {
        // two overlapping pending requests (inserted directly, e.g. created before a rule change)
        TestDatabase.execute("INSERT INTO reservations (id, resource_id, user_id, reservation_date, start_time, end_time, purpose, status)"
                + " VALUES (501, 1, 4, ?, '10:00', '11:00', 'STUDY', 'PENDING'), (502, 1, 3, ?, '10:30', '11:30', 'TEACHING', 'PENDING')", DAY, DAY);
        List<Callable<Object>> tasks = List.of(
                () -> { service.approve(TestDatabase.LAB_ADMIN, 501); return "approved"; },
                () -> { service.approve(TestDatabase.SYSTEM_ADMIN, 502); return "approved"; });
        List<Object> outcomes = runSimultaneously(tasks);
        assertEquals(1, outcomes.stream().filter("approved"::equals).count());
        assertEquals(1, outcomes.stream().filter(o -> o instanceof ConflictException).count());
        assertEquals(1, TestDatabase.count("SELECT COUNT(*) FROM reservations WHERE status = 'APPROVED' AND id IN (501, 502)"));
    }

    @Test
    @DisplayName("a booking and a maintenance window created at the same moment never overlap")
    void bookingRacesMaintenance() throws Exception {
        MaintenanceService maintenance = new MaintenanceService();
        List<Callable<Object>> tasks = List.of(
                () -> service.create(TestDatabase.STUDENT, 1, DAY, LocalTime.of(10, 0), LocalTime.of(11, 0), ReservationPurpose.STUDY, null),
                () -> maintenance.schedule(TestDatabase.LAB_ADMIN, 1, LocalDateTime.of(DAY, LocalTime.of(9, 0)),
                        LocalDateTime.of(DAY, LocalTime.of(12, 0)), "Inspection"));
        runSimultaneously(tasks);
        // whichever ran first, no active reservation may be left inside the maintenance window
        assertEquals(1, TestDatabase.count("SELECT COUNT(*) FROM maintenance_schedules WHERE resource_id = 1"));
        assertEquals(0, TestDatabase.count("SELECT COUNT(*) FROM reservations WHERE resource_id = 1 AND reservation_date = ?"
                + " AND status IN ('PENDING','APPROVED')", DAY));
    }

    // ------------------------------------------------------- transaction integrity

    @Test
    @DisplayName("a failed transaction leaves no partial data (rollback)")
    void rollbackOnFailure() {
        int before = TestDatabase.count("SELECT COUNT(*) FROM reservations");
        assertThrows(IllegalStateException.class, () -> Db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO reservations (resource_id, user_id, reservation_date,"
                    + " start_time, end_time, purpose, status) VALUES (1, 4, ?, '10:00', '11:00', 'STUDY', 'PENDING')")) {
                ps.setObject(1, DAY);
                ps.executeUpdate();
            }
            throw new IllegalStateException("simulated crash after the first insert");
        }));
        assertEquals(before, TestDatabase.count("SELECT COUNT(*) FROM reservations"));
    }

    @Test
    @DisplayName("creating a resource writes both tables or neither")
    void resourceCreationIsAtomic() {
        ResourceService resources = new ResourceService(new ImageStorageService(uploads));
        Map<String, String> form = new HashMap<>();
        form.put("name", "Duplicate Serial Spectrometer");
        form.put("department_id", "1");
        form.put("location", "Building A");
        form.put("open_time", "08:00");
        form.put("close_time", "16:00");
        form.put("equipment_model", "MS-1");
        form.put("serial_number", "SER-0003"); // already used by resource 3

        int before = TestDatabase.count("SELECT COUNT(*) FROM resources");
        ValidationException ex = assertThrows(ValidationException.class,
                () -> resources.create(TestDatabase.LAB_ADMIN, ResourceType.SCIENTIFIC_EQUIPMENT, new MapFieldSource(form), null));
        assertTrue(ex.getMessage().contains("serial number"));
        assertEquals(before, TestDatabase.count("SELECT COUNT(*) FROM resources"),
                "the common row inserted before the failure was rolled back");

        form.put("serial_number", "SER-NEW");
        var created = resources.create(TestDatabase.LAB_ADMIN, ResourceType.SCIENTIFIC_EQUIPMENT, new MapFieldSource(form), null);
        assertInstanceOf(com.rms.model.ScientificEquipment.class, created);
        assertEquals(1, TestDatabase.count("SELECT COUNT(*) FROM scientific_equipment WHERE resource_id = ?", created.getId()));
    }

    @Test
    @DisplayName("a request and its first history entry are saved together")
    void reservationAndHistoryAreSavedTogether() {
        Reservation r = service.create(TestDatabase.STUDENT, 1, DAY, LocalTime.of(13, 0), LocalTime.of(14, 0), ReservationPurpose.STUDY, null);
        assertEquals(1, TestDatabase.count("SELECT COUNT(*) FROM reservation_history WHERE reservation_id = ?", r.getId()));
        // a refused (overlapping) request leaves neither a reservation nor a history row
        int history = TestDatabase.count("SELECT COUNT(*) FROM reservation_history");
        assertThrows(ConflictException.class, () -> service.create(TestDatabase.FACULTY, 1, DAY, LocalTime.of(13, 30),
                LocalTime.of(14, 30), ReservationPurpose.TEACHING, null));
        assertEquals(history, TestDatabase.count("SELECT COUNT(*) FROM reservation_history"));
        assertEquals(1, TestDatabase.count("SELECT COUNT(*) FROM reservations WHERE resource_id = 1"));
    }
}
