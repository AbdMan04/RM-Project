package com.rms.service;

import com.rms.dao.LockedResource;
import com.rms.dao.MaintenanceDao;
import com.rms.dao.ReservationDao;
import com.rms.dao.ReservationHistoryDao;
import com.rms.dao.ResourceDao;
import com.rms.db.Db;
import com.rms.exception.ConflictException;
import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.MaintenanceSchedule;
import com.rms.model.MaintenanceStatus;
import com.rms.model.Reservation;
import com.rms.model.ReservationStatus;
import com.rms.model.Resource;
import com.rms.model.ResourceStatus;
import com.rms.model.SessionUser;
import com.rms.util.Validator;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Maintenance windows. Scheduling takes the same resource lock as booking, so a
 * reservation and a maintenance window can never be created for the same time.
 * Reservations that clash with a new window are cancelled (approved) or
 * rejected (pending), with the reason recorded in their history.
 */
public class MaintenanceService {

    /** Result of scheduling: the new window and how many reservations it cancelled. */
    public record ScheduleResult(int maintenanceId, int affectedReservations) {
    }

    private final MaintenanceDao maintenanceDao = new MaintenanceDao();
    private final ResourceDao resourceDao = new ResourceDao();
    private final ReservationDao reservationDao = new ReservationDao();
    private final ReservationHistoryDao historyDao = new ReservationHistoryDao();
    private final Clock clock;

    public MaintenanceService() {
        this(Clock.systemDefaultZone());
    }

    public MaintenanceService(Clock clock) {
        this.clock = clock;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).withNano(0);
    }

    public List<MaintenanceSchedule> listForAdmin(SessionUser admin) {
        Permissions.requireAdmin(admin);
        return Db.withConnection(c -> maintenanceDao.findAll(c, Permissions.departmentScope(admin)));
    }

    public List<MaintenanceSchedule> forResource(int resourceId) {
        return Db.withConnection(c -> maintenanceDao.findByResource(c, resourceId));
    }

    public List<MaintenanceSchedule> upcomingForResource(int resourceId) {
        return Db.withConnection(c -> maintenanceDao.findUpcomingByResource(c, resourceId, now()));
    }

    public ScheduleResult schedule(SessionUser admin, Integer resourceId, LocalDateTime start, LocalDateTime end,
                                   String description) {
        Permissions.requireAdmin(admin);
        List<String> errors = new ArrayList<>();
        String text = Validator.clean(description);
        LocalDateTime now = now();
        if (resourceId == null) {
            errors.add("Choose a resource.");
        }
        if (start == null || end == null) {
            errors.add("Enter a valid start and end date/time.");
        } else {
            if (!end.isAfter(start)) {
                errors.add("The maintenance must end after it starts.");
            }
            if (start.isBefore(now.minusMinutes(1))) {
                errors.add("Maintenance cannot start in the past.");
            }
        }
        if (text == null) {
            errors.add("Describe the maintenance work.");
        } else if (text.length() > 500) {
            errors.add("The description must be at most 500 characters.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        Resource resource = Db.withConnection(c -> resourceDao.findById(c, resourceId))
                .orElseThrow(() -> new NotFoundException("Resource not found."));
        Permissions.requireManage(admin, resource.getDepartmentId());

        return Db.inTransaction(c -> {
            LockedResource locked = resourceDao.lockForUpdate(c, resourceId).orElseThrow();
            if (maintenanceDao.countOverlapping(c, resourceId, start, end, null) > 0) {
                throw new ConflictException("This period overlaps another maintenance window of the same resource.");
            }
            boolean startsNow = !start.isAfter(now);
            MaintenanceSchedule m = new MaintenanceSchedule();
            m.setResourceId(resourceId);
            m.setStartDateTime(start);
            m.setEndDateTime(end);
            m.setDescription(text);
            m.setStatus(startsNow ? MaintenanceStatus.IN_PROGRESS : MaintenanceStatus.SCHEDULED);
            m.setScheduledBy(admin.getId());
            int id = maintenanceDao.insert(c, m);

            String reason = "The resource is scheduled for maintenance (" + m.getPeriodLabel() + ").";
            List<Reservation> clashing = reservationDao.findActiveOverlapping(c, resourceId, start, end);
            for (Reservation r : clashing) {
                ReservationStatus newStatus = r.getStatus() == ReservationStatus.APPROVED
                        ? ReservationStatus.CANCELLED : ReservationStatus.REJECTED;
                reservationDao.updateStatus(c, r.getId(), newStatus, reason);
                historyDao.insert(c, r.getId(), r.getStatus(), newStatus, admin.getId(), reason);
            }
            if (startsNow && locked.status() == ResourceStatus.AVAILABLE) {
                resourceDao.updateStatus(c, resourceId, ResourceStatus.UNDER_MAINTENANCE);
            }
            return new ScheduleResult(id, clashing.size());
        });
    }

    public void cancel(SessionUser admin, int maintenanceId) {
        finish(admin, maintenanceId, MaintenanceStatus.CANCELLED);
    }

    public void complete(SessionUser admin, int maintenanceId) {
        finish(admin, maintenanceId, MaintenanceStatus.COMPLETED);
    }

    private void finish(SessionUser admin, int maintenanceId, MaintenanceStatus newStatus) {
        Permissions.requireAdmin(admin);
        Db.inTransaction(c -> {
            MaintenanceSchedule m = maintenanceDao.findById(c, maintenanceId)
                    .orElseThrow(() -> new NotFoundException("Maintenance window not found."));
            Permissions.requireManage(admin, m.getResourceDepartmentId());
            resourceDao.lockForUpdate(c, m.getResourceId());
            if (!m.isActive()) {
                throw new ValidationException("This maintenance window is already " + m.getStatus().getLabel().toLowerCase() + ".");
            }
            maintenanceDao.updateStatus(c, maintenanceId, newStatus);
            restoreAvailabilityIfIdle(c, m.getResourceId(), maintenanceId);
            return null;
        });
    }

    /**
     * Background job: starts windows whose start time has come (resource becomes
     * "Under Maintenance") and finishes windows that have ended (resource becomes
     * "Available" again). Returns the number of windows changed.
     */
    public int applyScheduledTransitions() {
        LocalDateTime now = now();
        int changed = 0;
        for (MaintenanceSchedule m : Db.withConnection(c -> maintenanceDao.findToStart(c, now))) {
            changed += Db.inTransaction(c -> {
                resourceDao.lockForUpdate(c, m.getResourceId());
                if (maintenanceDao.updateStatusIf(c, m.getId(), MaintenanceStatus.SCHEDULED, MaintenanceStatus.IN_PROGRESS)) {
                    resourceDao.updateStatusIf(c, m.getResourceId(), ResourceStatus.AVAILABLE, ResourceStatus.UNDER_MAINTENANCE);
                    return 1;
                }
                return 0;
            });
        }
        for (MaintenanceSchedule m : Db.withConnection(c -> maintenanceDao.findToFinish(c, now))) {
            changed += Db.inTransaction(c -> {
                resourceDao.lockForUpdate(c, m.getResourceId());
                if (maintenanceDao.updateStatusIf(c, m.getId(), m.getStatus(), MaintenanceStatus.COMPLETED)) {
                    restoreAvailabilityIfIdle(c, m.getResourceId(), m.getId());
                    return 1;
                }
                return 0;
            });
        }
        return changed;
    }

    private void restoreAvailabilityIfIdle(Connection c, int resourceId, int finishedWindowId) throws SQLException {
        if (!maintenanceDao.hasActiveWindowAt(c, resourceId, now(), finishedWindowId)) {
            resourceDao.updateStatusIf(c, resourceId, ResourceStatus.UNDER_MAINTENANCE, ResourceStatus.AVAILABLE);
        }
    }
}
