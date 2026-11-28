package com.rms.model;

/** Availability status of a resource. */
public enum ResourceStatus {
    AVAILABLE("Available", "success"),
    UNAVAILABLE("Unavailable", "secondary"),
    UNDER_MAINTENANCE("Under Maintenance", "warning"),
    INACTIVE("Inactive", "dark");

    private final String label;
    private final String badge;

    ResourceStatus(String label, String badge) {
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

    /**
     * Whether new reservation requests are accepted. A resource that is under
     * maintenance right now can still be booked for times after the maintenance
     * window (the time-overlap check takes care of the window itself).
     */
    public boolean isBookable() {
        return this == AVAILABLE || this == UNDER_MAINTENANCE;
    }

    /**
     * Statuses an administrator sets by hand. "Under Maintenance" is driven by
     * the maintenance schedule instead.
     */
    public boolean isManuallySettable() {
        return this != UNDER_MAINTENANCE;
    }
}
