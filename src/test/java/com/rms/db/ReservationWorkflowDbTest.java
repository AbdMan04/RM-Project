package com.rms.db;

import com.rms.TestDatabase;
import com.rms.exception.AccessDeniedException;
import com.rms.exception.ConflictException;
import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.Reservation;
import com.rms.model.ReservationHistory;
import com.rms.model.ReservationPurpose;
import com.rms.model.ReservationStatus;
import com.rms.model.ResourceType;
import com.rms.search.ResourceSearchService;
import com.rms.search.SearchCriteria;
import com.rms.service.MaintenanceService;
import com.rms.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Database: reservation workflow, cancellation and overlap prevention")
class ReservationWorkflowDbTest {

    private static final LocalDate DAY = LocalDate.now().plusDays(5);
    private static final LocalTime T09 = LocalTime.of(9, 0);
    private static final LocalTime T10 = LocalTime.of(10, 0);
    private static final LocalTime T11 = LocalTime.of(11, 0);
    private static final LocalTime T12 = LocalTime.of(12, 0);

    private final ReservationService service = new ReservationService();

    @BeforeEach
    void resetDatabase() {
        TestDatabase.reset();
    }

    private Reservation book(com.rms.model.SessionUser user, int resourceId, LocalTime start, LocalTime end) {
        ReservationPurpose purpose = user.isFaculty() ? ReservationPurpose.TEACHING : ReservationPurpose.STUDY;
        return service.create(user, resourceId, DAY, start, end, purpose, null);
    }

    private ReservationStatus statusOf(int id) {
        return service.getForViewer(TestDatabase.SYSTEM_ADMIN, id).getStatus();
    }

    @Test
    @DisplayName("a request is recorded as Pending Approval with a history entry")
    void requestIsPending() {
        Reservation r = book(TestDatabase.STUDENT, 1, T10, T11);
        assertEquals(ReservationStatus.PENDING, statusOf(r.getId()));
        List<ReservationHistory> history = service.history(r.getId());
        assertEquals(1, history.size());
        assertEquals(ReservationStatus.PENDING, history.get(0).getNewStatus());
    }

    @Test
    @DisplayName("overlapping requests for the same resource are refused")
    void overlapsAreRefused() {
        book(TestDatabase.STUDENT, 1, T10, T12);
        assertThrows(ConflictException.class, () -> book(TestDatabase.FACULTY, 1, T10, T12), "same slot");
        assertThrows(ConflictException.class, () -> book(TestDatabase.FACULTY, 1, T09, LocalTime.of(10, 30)), "overlaps the start");
        assertThrows(ConflictException.class, () -> book(TestDatabase.FACULTY, 1, LocalTime.of(10, 30), LocalTime.of(11, 30)), "inside");
        assertThrows(ConflictException.class, () -> book(TestDatabase.FACULTY, 1, T09, LocalTime.of(13, 0)), "covers it");

        // touching slots are fine, and other resources are independent
        book(TestDatabase.FACULTY, 1, T09, T10);
        book(TestDatabase.FACULTY, 1, T12, LocalTime.of(13, 0));
        book(TestDatabase.FACULTY, 2, T10, T12);
        assertEquals(4, TestDatabase.count("SELECT COUNT(*) FROM reservations WHERE status = 'PENDING'"));
    }

    @Test
    @DisplayName("request rules: future time, operating hours, max length, purpose per role")
    void requestRules() {
        assertThrows(ValidationException.class, () -> service.create(TestDatabase.STUDENT, 1, LocalDate.now().minusDays(1), T10, T11, ReservationPurpose.STUDY, null));
        assertThrows(ValidationException.class, () -> service.create(TestDatabase.STUDENT, 1, DAY, LocalTime.of(7, 0), T09, ReservationPurpose.STUDY, null), "before opening");
        assertThrows(ValidationException.class, () -> service.create(TestDatabase.STUDENT, 1, DAY, T09, LocalTime.of(14, 0), ReservationPurpose.STUDY, null), "longer than 4 hours");
        assertThrows(ValidationException.class, () -> service.create(TestDatabase.STUDENT, 1, DAY, T11, T10, ReservationPurpose.STUDY, null), "end before start");
        assertThrows(ValidationException.class, () -> service.create(TestDatabase.STUDENT, 1, DAY, T10, T11, ReservationPurpose.TEACHING, null), "teaching is for faculty");
        assertThrows(NotFoundException.class, () -> book(TestDatabase.STUDENT, 2, T10, T11), "faculty-only resource");
        assertThrows(NotFoundException.class, () -> book(TestDatabase.STUDENT, 5, T10, T11), "inactive resource");
        assertThrows(AccessDeniedException.class, () -> service.create(TestDatabase.LAB_ADMIN, 1, DAY, T10, T11, ReservationPurpose.OTHER, null));
    }

    @Test
    @DisplayName("users cancel before the start time and the slot becomes available again")
    void cancellationFreesTheSlot() {
        Reservation r = book(TestDatabase.STUDENT, 1, T10, T11);
        assertThrows(AccessDeniedException.class, () -> service.cancelByOwner(TestDatabase.FACULTY, r.getId(), null),
                "only the owner can cancel");
        service.cancelByOwner(TestDatabase.STUDENT, r.getId(), "Plans changed");
        assertEquals(ReservationStatus.CANCELLED, statusOf(r.getId()));
        assertThrows(ValidationException.class, () -> service.cancelByOwner(TestDatabase.STUDENT, r.getId(), null), "already cancelled");

        Reservation again = book(TestDatabase.FACULTY, 1, T10, T11);
        assertEquals(ReservationStatus.PENDING, statusOf(again.getId()));
    }

    @Test
    void cannotCancelAfterTheStartTime() {
        TestDatabase.execute("INSERT INTO reservations (id, resource_id, user_id, reservation_date, start_time, end_time, purpose, status)"
                + " VALUES (900, 1, 4, ?, '08:00', '09:00', 'STUDY', 'APPROVED')", LocalDate.now().minusDays(1));
        assertThrows(ValidationException.class, () -> service.cancelByOwner(TestDatabase.STUDENT, 900, null));
    }

    @Test
    @DisplayName("the lab admin approves or rejects (with a reason); the history records each step")
    void approveAndReject() {
        Reservation a = book(TestDatabase.STUDENT, 1, T09, T10);
        Reservation b = book(TestDatabase.FACULTY, 1, T10, T11);

        service.approve(TestDatabase.LAB_ADMIN, a.getId());
        assertThrows(ValidationException.class, () -> service.reject(TestDatabase.LAB_ADMIN, b.getId(), " "), "reason required");
        service.reject(TestDatabase.LAB_ADMIN, b.getId(), "Lab reserved for an exam");

        assertEquals(ReservationStatus.APPROVED, statusOf(a.getId()));
        Reservation rejected = service.getForViewer(TestDatabase.FACULTY, b.getId());
        assertEquals(ReservationStatus.REJECTED, rejected.getStatus());
        assertEquals("Lab reserved for an exam", rejected.getStatusReason());

        List<ReservationHistory> history = service.history(a.getId());
        assertEquals(2, history.size());
        assertEquals(ReservationStatus.PENDING, history.get(1).getOldStatus());
        assertEquals(ReservationStatus.APPROVED, history.get(1).getNewStatus());
        assertEquals(2, history.get(1).getChangedBy());

        assertThrows(ValidationException.class, () -> service.approve(TestDatabase.LAB_ADMIN, a.getId()), "already approved");
        service.complete(TestDatabase.LAB_ADMIN, a.getId());
        assertEquals(ReservationStatus.COMPLETED, statusOf(a.getId()));
    }

    @Test
    @DisplayName("a lab admin cannot manage another department's reservations")
    void labAdminScope() {
        Reservation r = book(TestDatabase.STUDENT_OTHER_DEPT, 4, T10, T11);
        assertThrows(AccessDeniedException.class, () -> service.approve(TestDatabase.LAB_ADMIN, r.getId()));
        service.approve(TestDatabase.SYSTEM_ADMIN, r.getId());
        assertEquals(ReservationStatus.APPROVED, statusOf(r.getId()));
    }

    @Test
    @DisplayName("a resource is never approved for overlapping reservations")
    void approvalRechecksOverlap() {
        Reservation pending = book(TestDatabase.STUDENT, 1, T10, T11);
        // simulate an approved booking that slipped in (e.g. legacy data) for the same slot
        TestDatabase.execute("INSERT INTO reservations (resource_id, user_id, reservation_date, start_time, end_time, purpose, status)"
                + " VALUES (1, 3, ?, '10:30', '11:30', 'TEACHING', 'APPROVED')", DAY);
        assertThrows(ConflictException.class, () -> service.approve(TestDatabase.LAB_ADMIN, pending.getId()));
        assertEquals(ReservationStatus.PENDING, statusOf(pending.getId()));
    }

    @Test
    @DisplayName("maintenance blocks reservations and cancels clashing ones")
    void maintenanceBlocksReservations() {
        Reservation approved = book(TestDatabase.STUDENT, 1, T09, T10);
        service.approve(TestDatabase.LAB_ADMIN, approved.getId());
        Reservation pending = book(TestDatabase.FACULTY, 1, T11, T12);

        MaintenanceService maintenance = new MaintenanceService();
        MaintenanceService.ScheduleResult result = maintenance.schedule(TestDatabase.LAB_ADMIN, 1,
                LocalDateTime.of(DAY, LocalTime.of(9, 30)), LocalDateTime.of(DAY, LocalTime.of(11, 30)), "Electrical work");

        assertEquals(2, result.affectedReservations());
        assertEquals(ReservationStatus.CANCELLED, statusOf(approved.getId()));
        assertEquals(ReservationStatus.REJECTED, statusOf(pending.getId()));
        assertTrue(service.getForViewer(TestDatabase.STUDENT, approved.getId()).getStatusReason().contains("maintenance"));

        assertThrows(ConflictException.class, () -> book(TestDatabase.STUDENT, 1, T10, T11));
        book(TestDatabase.STUDENT, 1, LocalTime.of(14, 0), LocalTime.of(15, 0)); // outside the window: fine

        // the date-time search strategy also hides the resource during maintenance
        SearchCriteria criteria = new SearchCriteria();
        criteria.setType(ResourceType.LABORATORY);
        criteria.setDateTime(DAY, T10, T11);
        assertTrue(new ResourceSearchService().search(criteria, TestDatabase.STUDENT).isEmpty());

        maintenance.cancel(TestDatabase.LAB_ADMIN, result.maintenanceId());
        book(TestDatabase.STUDENT, 1, T10, T11);
    }
}
