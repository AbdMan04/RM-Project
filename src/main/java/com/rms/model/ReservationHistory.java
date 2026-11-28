package com.rms.model;

import com.rms.util.Formats;

import java.time.LocalDateTime;

/** One status change of a reservation (the approval history). */
public class ReservationHistory {

    private int id;
    private int reservationId;
    private ReservationStatus oldStatus;
    private ReservationStatus newStatus;
    private Integer changedBy;
    private String changedByName;
    private Role changedByRole;
    private String reason;
    private LocalDateTime changedAt;

    public String getChangedAtLabel() {
        return Formats.dateTime(changedAt);
    }

    /** "System" when the change was made automatically. */
    public String getActorLabel() {
        return changedByName == null ? "System (automatic)" : changedByName;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getReservationId() {
        return reservationId;
    }

    public void setReservationId(int reservationId) {
        this.reservationId = reservationId;
    }

    public ReservationStatus getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(ReservationStatus oldStatus) {
        this.oldStatus = oldStatus;
    }

    public ReservationStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(ReservationStatus newStatus) {
        this.newStatus = newStatus;
    }

    public Integer getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(Integer changedBy) {
        this.changedBy = changedBy;
    }

    public String getChangedByName() {
        return changedByName;
    }

    public void setChangedByName(String changedByName) {
        this.changedByName = changedByName;
    }

    public Role getChangedByRole() {
        return changedByRole;
    }

    public void setChangedByRole(Role changedByRole) {
        this.changedByRole = changedByRole;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }
}
