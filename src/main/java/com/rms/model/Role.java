package com.rms.model;

/** The four user roles defined by the project specification. */
public enum Role {
    STUDENT("Student"),
    FACULTY("Faculty Member"),
    LAB_ADMIN("Laboratory Administrator"),
    SYSTEM_ADMIN("System Administrator");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String getName() {
        return name();
    }

    /** Lab administrators and system administrators. */
    public boolean isAdmin() {
        return this == LAB_ADMIN || this == SYSTEM_ADMIN;
    }

    /** Only students and faculty members submit reservation requests. */
    public boolean canReserve() {
        return this == STUDENT || this == FACULTY;
    }

    /** Roles a visitor may pick on the public registration page. */
    public boolean isSelfRegistrable() {
        return this == STUDENT || this == FACULTY;
    }
}
