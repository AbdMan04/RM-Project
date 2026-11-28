package com.rms.model;

public enum MaintenanceStatus {
    SCHEDULED("Scheduled", "info"),
    IN_PROGRESS("In Progress", "warning"),
    COMPLETED("Completed", "success"),
    CANCELLED("Cancelled", "secondary");

    private final String label;
    private final String badge;

    MaintenanceStatus(String label, String badge) {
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

    /** Scheduled and in-progress windows block reservations. */
    public boolean isActive() {
        return this == SCHEDULED || this == IN_PROGRESS;
    }
}
