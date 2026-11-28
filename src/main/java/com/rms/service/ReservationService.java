package com.rms.service;

import com.rms.dao.LockedResource;
import com.rms.dao.MaintenanceDao;
import com.rms.dao.ReservationDao;
import com.rms.dao.ReservationFilter;
import com.rms.dao.ReservationHistoryDao;
import com.rms.dao.ResourceDao;
import com.rms.db.Db;
import com.rms.exception.AccessDeniedException;
import com.rms.exception.ConflictException;
import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.Reservation;
import com.rms.model.ReservationHistory;
import com.rms.model.ReservationPurpose;
import com.rms.model.ReservationStatus;
import com.rms.model.SessionUser;
import com.rms.util.Formats;
import com.rms.util.Validator;
import com.rms.search.ResourceSearchService;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The reservation workflow.
 *
 * <h2>Concurrency</h2>
 * <p>Every operation that can create an overlap (requesting, approving,
 * scheduling maintenance) runs in one database transaction that first locks
 * the resource row with {@code SELECT ... FOR UPDATE}. A second request for
 * the same resource waits at that lock until the first transaction commits,
 * and then sees the first reservation in its overlap check. Two users can
 * therefore never both get the same slot, no matter how many requests arrive
 * at the same moment. Requests for <em>different</em> resources do not block
 * each other.</p>
 */
public class ReservationService {

    /** Statuses that hold a time slot. */
    private static final Set<ReservationStatus> ACTIVE = EnumSet.of(ReservationStatus.PENDING, ReservationStatus.APPROVED);
    private static final Set<ReservationStatus> APPROVED_ONLY = EnumSet.of(ReservationStatus.APPROVED);
    private static final int MIN_MINUTES = 15;

    private final ReservationDao reservationDao = new ReservationDao();
    private final ReservationHistoryDao historyDao = new ReservationHistoryDao();
    private final ResourceDao resourceDao = new ResourceDao();
    private final MaintenanceDao maintenanceDao = new MaintenanceDao();
    private final ResourceSearchService searchService = new ResourceSearchService();
    private final SettingsService settings = new SettingsService();
    private final Clock clock;

    public ReservationService() {
        this(Clock.systemDefaultZone());
    }

    public ReservationService(Clock clock) {
        this.clock = clock;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    // =================================================================== create

    /** Steps 2-5 of the workflow: validate, check availability, record as Pending Approval. */
    public Reservation create(SessionUser user, int resourceId, LocalDate date, LocalTime start, LocalTime end,
                              ReservationPurpose purpose, String notes) {
        if (!user.getRole().canReserve()) {
            throw new AccessDeniedException("Only students and faculty members can reserve resources.");
        }
        String cleanNotes = Validator.clean(notes);
        validateRequest(user, date, start, end, purpose, cleanNotes);

        // the user must be allowed to access the resource (same rules as the search page)
        searchService.findVisible(resourceId, user)
                .orElseThrow(() -> new NotFoundException("Resource not found."));
        int maxPending = settings.getInt(SettingsService.MAX_PENDING_PER_USER);

        return Db.inTransaction(c -> {
            // 1) lock the resource row - concurrent requests for this resource queue up here
            LockedResource resource = lockResource(c, resourceId);

            // 2) re-check everything while holding the lock
            if (!resource.status().isBookable()) {
                throw new ValidationException("\"" + resource.name() + "\" is "
                        + resource.status().getLabel().toLowerCase() + " and cannot be reserved.");
            }
            if (start.isBefore(resource.openTime()) || end.isAfter(resource.closeTime())) {
                throw new ValidationException("Choose a time within the operating hours ("
                        + Formats.time(resource.openTime()) + " – " + Formats.time(resource.closeTime()) + ").");
            }
            if (reservationDao.countPendingByUser(c, user.getId()) >= maxPending) {
                throw new ValidationException("You already have " + maxPending
                        + " pending requests. Wait for a decision or cancel one first.");
            }
            if (reservationDao.countOverlapping(c, resourceId, date, start, end, ACTIVE, null) > 0) {
                throw new ConflictException("This time slot is no longer available: it overlaps another reservation"
                        + " of this resource. Please choose a different time.");
            }
            if (maintenanceDao.countOverlapping(c, resourceId, LocalDateTime.of(date, start), LocalDateTime.of(date, end), null) > 0) {
                throw new ConflictException("The resource is scheduled for maintenance during the selected time.");
            }

            // 3) record the request + its first history entry (same transaction)
            Reservation reservation = new Reservation();
            reservation.setResourceId(resourceId);
            reservation.setResourceName(resource.name());
            reservation.setUserId(user.getId());
            reservation.setReservationDate(date);
            reservation.setStartTime(start);
            reservation.setEndTime(end);
            reservation.setPurpose(purpose);
            reservation.setNotes(cleanNotes);
            reservation.setStatus(ReservationStatus.PENDING);
            int id = reservationDao.insert(c, reservation);
            reservation.setId(id);
            historyDao.insert(c, id, null, ReservationStatus.PENDING, user.getId(), "Reservation requested");
            return reservation;
        });
    }

    private void validateRequest(SessionUser user, LocalDate date, LocalTime start, LocalTime end,
                                 ReservationPurpose purpose, String notes) {
        List<String> errors = new ArrayList<>();
        if (date == null) {
            errors.add("Choose a valid reservation date.");
        }
        if (start == null) {
            errors.add("Choose a valid start time.");
        }
        if (end == null) {
            errors.add("Choose a valid end time.");
        }
        if (purpose == null) {
            errors.add("Choose the purpose of the reservation.");
        } else if (!purpose.isAllowedFor(user.getRole())) {
            errors.add("The purpose \"" + purpose.getLabel() + "\" is not available for your role.");
        }
        if (notes != null && notes.length() > 500) {
            errors.add("Notes must be at most 500 characters.");
        }
        if (date != null && start != null && end != null) {
            if (!end.isAfter(start)) {
                errors.add("The end time must be after the start time.");
            } else {
                long minutes = Duration.between(start, end).toMinutes();
                int maxHours = settings.getInt(SettingsService.MAX_RESERVATION_HOURS);
                int maxDays = settings.getInt(SettingsService.MAX_ADVANCE_DAYS);
                if (!LocalDateTime.of(date, start).isAfter(now())) {
                    errors.add("The start time must be in the future.");
                }
                if (minutes < MIN_MINUTES) {
                    errors.add("A reservation must be at least " + MIN_MINUTES + " minutes long.");
                }
                if (minutes > maxHours * 60L) {
                    errors.add("A reservation can be at most " + maxHours + " hours long.");
                }
                if (date.isAfter(now().toLocalDate().plusDays(maxDays))) {
                    errors.add("Resources can be reserved at most " + maxDays + " days in advance.");
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    // ============================================================ admin actions

    /** Step 6: approve. Re-checks the overlap against approved reservations under the resource lock. */
    public void approve(SessionUser admin, int reservationId) {
        Db.inTransaction(c -> {
            Reservation reservation = lockForAdmin(c, admin, reservationId);
            LocalDateTime now = now();
            if (reservation.getStatus() != ReservationStatus.PENDING) {
                throw new ValidationException("Only pending requests can be approved. This request is "
                        + reservation.getStatus().getLabel().toLowerCase() + ".");
            }
            if (!reservation.getStartDateTime().isAfter(now)) {
                throw new ValidationException("The start time of this request has already passed.");
            }
            LockedResource resource = resourceDao.lockForUpdate(c, reservation.getResourceId()).orElseThrow();
            if (!resource.status().isBookable()) {
                throw new ValidationException("The resource is " + resource.status().getLabel().toLowerCase()
                        + ", so the request cannot be approved.");
            }
            if (reservationDao.countOverlapping(c, reservation.getResourceId(), reservation.getReservationDate(),
                    reservation.getStartTime(), reservation.getEndTime(), APPROVED_ONLY, reservationId) > 0) {
                throw new ConflictException("Cannot approve: the time overlaps an approved reservation.");
            }
            if (maintenanceDao.countOverlapping(c, reservation.getResourceId(), reservation.getStartDateTime(),
                    reservation.getEndDateTime(), null) > 0) {
                throw new ConflictException("Cannot approve: the resource is scheduled for maintenance at that time.");
            }
            changeStatus(c, reservation, ReservationStatus.APPROVED, admin.getId(), null);
            return null;
        });
    }

    /** Step 6: reject with a reason. */
    public void reject(SessionUser admin, int reservationId, String reason) {
        String why = requireReason(reason, "Please give a reason for the rejection.");
        Db.inTransaction(c -> {
            Reservation reservation = lockForAdmin(c, admin, reservationId);
            if (reservation.getStatus() != ReservationStatus.PENDING) {
                throw new ValidationException("Only pending requests can be rejected.");
            }
            changeStatus(c, reservation, ReservationStatus.REJECTED, admin.getId(), why);
            return null;
        });
    }

    /** Administrators may cancel pending or approved reservations when necessary. */
    public void cancelByAdmin(SessionUser admin, int reservationId, String reason) {
        String why = requireReason(reason, "Please give a reason for the cancellation.");
        Db.inTransaction(c -> {
            Reservation reservation = lockForAdmin(c, admin, reservationId);
            if (!reservation.getStatus().isActive()) {
                throw new ValidationException("Only pending or approved reservations can be cancelled.");
            }
            changeStatus(c, reservation, ReservationStatus.CANCELLED, admin.getId(), why);
            return null;
        });
    }

    public void complete(SessionUser admin, int reservationId) {
        Db.inTransaction(c -> {
            Reservation reservation = lockForAdmin(c, admin, reservationId);
            if (reservation.getStatus() != ReservationStatus.APPROVED) {
                throw new ValidationException("Only approved reservations can be marked as completed.");
            }
            changeStatus(c, reservation, ReservationStatus.COMPLETED, admin.getId(), null);
            return null;
        });
    }

    // ============================================================ owner actions

    /**
     * Users cancel their own pending/approved reservations before the start
     * time. The slot becomes free immediately because cancelled reservations
     * are ignored by the overlap check.
     */
    public void cancelByOwner(SessionUser user, int reservationId, String reason) {
        String why = Validator.clean(reason);
        if (why != null && why.length() > 500) {
            throw new ValidationException("The reason must be at most 500 characters.");
        }
        Db.inTransaction(c -> {
            Reservation reservation = reservationDao.lockById(c, reservationId)
                    .orElseThrow(() -> new NotFoundException("Reservation not found."));
            if (reservation.getUserId() != user.getId()) {
                throw new AccessDeniedException("You can only cancel your own reservations.");
            }
            if (!reservation.getStatus().isActive()) {
                throw new ValidationException("This reservation is already "
                        + reservation.getStatus().getLabel().toLowerCase() + ".");
            }
            if (!reservation.getStartDateTime().isAfter(now())) {
                throw new ValidationException("Reservations can only be cancelled before their start time.");
            }
            changeStatus(c, reservation, ReservationStatus.CANCELLED, user.getId(),
                    why == null ? "Cancelled by the user." : "Cancelled by the user: " + why);
            return null;
        });
    }

    // ================================================================== queries

    public List<Reservation> listForUser(int userId) {
        return Db.withConnection(c -> reservationDao.findByUser(c, userId));
    }

    public List<Reservation> upcomingForUser(int userId, int limit) {
        return Db.withConnection(c -> reservationDao.findUpcomingByUser(c, userId, now(), limit));
    }

    /** Reservations of the resources the administrator manages. */
    public List<Reservation> listForAdmin(SessionUser admin, ReservationFilter filter) {
        Permissions.requireAdmin(admin);
        filter.setDepartmentId(Permissions.departmentScope(admin));
        return Db.withConnection(c -> reservationDao.findByFilter(c, filter));
    }

    /** One reservation, visible to its owner and to administrators who manage the resource. */
    public Reservation getForViewer(SessionUser viewer, int reservationId) {
        Reservation reservation = Db.withConnection(c -> reservationDao.findById(c, reservationId))
                .orElseThrow(() -> new NotFoundException("Reservation not found."));
        boolean owner = reservation.getUserId() == viewer.getId();
        boolean manager = viewer.isAdmin() && Permissions.canManageDepartment(viewer, reservation.getResourceDepartmentId());
        if (!owner && !manager) {
            throw new AccessDeniedException("You are not allowed to view this reservation.");
        }
        return reservation;
    }

    public List<ReservationHistory> history(int reservationId) {
        return Db.withConnection(c -> historyDao.findByReservation(c, reservationId));
    }

    /** Pending/approved reservations of a resource on one day (shown as taken slots). */
    public List<Reservation> takenSlots(int resourceId, LocalDate date) {
        return Db.withConnection(c -> reservationDao.findActiveOnDate(c, resourceId, date));
    }

    // =========================================================== automatic jobs

    /** Approved reservations whose end time has passed become Completed. */
    public int completeFinished() {
        List<Integer> ids = Db.withConnection(c -> reservationDao.findFinishedApprovedIds(c, now()));
        int changed = 0;
        for (int id : ids) {
            boolean done = Db.inTransaction(c -> {
                if (reservationDao.updateStatusIf(c, id, ReservationStatus.APPROVED, ReservationStatus.COMPLETED, null)) {
                    historyDao.insert(c, id, ReservationStatus.APPROVED, ReservationStatus.COMPLETED, null,
                            "Automatically completed after the end time");
                    return true;
                }
                return false;
            });
            changed += done ? 1 : 0;
        }
        return changed;
    }

    /** Pending requests that were never reviewed before their start time are rejected. */
    public int expireStalePending() {
        String reason = "Request expired: it was not reviewed before the start time.";
        List<Integer> ids = Db.withConnection(c -> reservationDao.findExpiredPendingIds(c, now()));
        int changed = 0;
        for (int id : ids) {
            boolean done = Db.inTransaction(c -> {
                if (reservationDao.updateStatusIf(c, id, ReservationStatus.PENDING, ReservationStatus.REJECTED, reason)) {
                    historyDao.insert(c, id, ReservationStatus.PENDING, ReservationStatus.REJECTED, null, reason);
                    return true;
                }
                return false;
            });
            changed += done ? 1 : 0;
        }
        return changed;
    }

    // ================================================================== helpers

    private LockedResource lockResource(Connection c, int resourceId) throws SQLException {
        return resourceDao.lockForUpdate(c, resourceId)
                .orElseThrow(() -> new NotFoundException("Resource not found."));
    }

    /**
     * Loads the reservation, checks the admin manages its resource, then locks
     * the resource row before the reservation row (always in that order, so
     * concurrent transactions cannot deadlock each other).
     */
    private Reservation lockForAdmin(Connection c, SessionUser admin, int reservationId) throws SQLException {
        Permissions.requireAdmin(admin);
        Reservation current = reservationDao.findById(c, reservationId)
                .orElseThrow(() -> new NotFoundException("Reservation not found."));
        Permissions.requireManage(admin, current.getResourceDepartmentId());
        resourceDao.lockForUpdate(c, current.getResourceId());
        return reservationDao.lockById(c, reservationId)
                .orElseThrow(() -> new NotFoundException("Reservation not found."));
    }

    private void changeStatus(Connection c, Reservation reservation, ReservationStatus newStatus, Integer actorId,
                              String reason) throws SQLException {
        reservationDao.updateStatus(c, reservation.getId(), newStatus, reason);
        historyDao.insert(c, reservation.getId(), reservation.getStatus(), newStatus, actorId, reason);
        reservation.setStatus(newStatus);
    }

    private String requireReason(String reason, String message) {
        String why = Validator.clean(reason);
        if (why == null) {
            throw new ValidationException(message);
        }
        if (why.length() > 500) {
            throw new ValidationException("The reason must be at most 500 characters.");
        }
        return why;
    }
}
