package com.rms.model;

public enum UserStatus {
    ACTIVE("Active", "success"),
    BLOCKED("Blocked", "danger");

    private final String label;
    private final String badge;

    UserStatus(String label, String badge) {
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
}
