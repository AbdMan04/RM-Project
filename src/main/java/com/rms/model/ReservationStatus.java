package com.rms.model;

/** Reservation workflow states. */
public enum ReservationStatus {
    PENDING("Pending Approval", "warning"),
    APPROVED("Approved", "success"),
    REJECTED("Rejected", "danger"),
    CANCELLED("Cancelled", "secondary"),
    COMPLETED("Completed", "primary");

    private final String label;
    private final String badge;

    ReservationStatus(String label, String badge) {
        this.label = label;
        this.badge = badge;
    }

    public String getLabel() {
        return label;
    }

    public String getBadge() {
        return badge;
    }

    public String getName() {
        return name();
    }

    /** Pending and approved reservations hold their time slot. */
    public boolean isActive() {
        return this == PENDING || this == APPROVED;
    }

    public static ReservationStatus parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
