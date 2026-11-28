package com.rms.model;

import java.util.Arrays;
import java.util.List;

/** Why a resource is being reserved. "Teaching" is only offered to faculty members. */
public enum ReservationPurpose {
    STUDY("Study / Coursework"),
    TEACHING("Teaching"),
    RESEARCH("Research"),
    MEETING("Meeting"),
    OTHER("Other");

    private final String label;

    ReservationPurpose(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String getName() {
        return name();
    }

    public boolean isAllowedFor(Role role) {
        if (this == TEACHING) {
            return role == Role.FACULTY;
        }
        if (this == STUDY) {
            return role == Role.STUDENT;
        }
        return true;
    }

    public static List<ReservationPurpose> forRole(Role role) {
        return Arrays.stream(values()).filter(p -> p.isAllowedFor(role)).toList();
    }
}
