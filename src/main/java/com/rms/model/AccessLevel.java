package com.rms.model;

/** Who is allowed to see and reserve a resource. */
public enum AccessLevel {
    ALL_USERS("Students and faculty"),
    FACULTY_ONLY("Faculty members only");

    private final String label;

    AccessLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String getName() {
        return name();
    }
}
