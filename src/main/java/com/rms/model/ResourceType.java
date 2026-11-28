package com.rms.model;

/** The four resource types. Each one has its own subclass and its own factory. */
public enum ResourceType {
    LABORATORY("Laboratory", "bi-building"),
    COMPUTER_WORKSTATION("Computer Workstation", "bi-pc-display"),
    SCIENTIFIC_EQUIPMENT("Scientific Equipment", "bi-eyedropper"),
    MEETING_ROOM("Meeting Room", "bi-people");

    private final String label;
    private final String icon;

    ResourceType(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String getLabel() {
        return label;
    }

    /** Bootstrap Icons class used in the UI. */
    public String getIcon() {
        return icon;
    }

    public String getName() {
        return name();
    }

    public static ResourceType parse(String value) {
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
