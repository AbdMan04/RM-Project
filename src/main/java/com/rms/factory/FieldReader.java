package com.rms.factory;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

/**
 * Parses and validates raw field values. Problems are collected in the error
 * list (one friendly message per problem) instead of failing on the first one,
 * so a form can show every mistake at once.
 */
public final class FieldReader {

    private final FieldSource source;
    private final List<String> errors;

    public FieldReader(FieldSource source, List<String> errors) {
        this.source = source;
        this.errors = errors;
    }

    public void addError(String message) {
        errors.add(message);
    }

    public String raw(String field) {
        String value = source.get(field);
        return value == null ? null : value.trim();
    }

    /** Text value; {@code null} when empty. */
    public String text(String field, String label, boolean required, int maxLength) {
        String value = raw(field);
        if (value == null || value.isEmpty()) {
            if (required) {
                errors.add(label + " is required.");
            }
            return null;
        }
        if (value.length() > maxLength) {
            errors.add(label + " must be at most " + maxLength + " characters.");
        }
        return value;
    }

    /** Whole number within [min, max]; {@code null} when empty or invalid. */
    public Integer integer(String field, String label, boolean required, int min, int max) {
        String value = raw(field);
        if (value == null || value.isEmpty()) {
            if (required) {
                errors.add(label + " is required.");
            }
            return null;
        }
        try {
            int number = Integer.parseInt(value);
            if (number < min || number > max) {
                errors.add(label + " must be between " + min + " and " + max + ".");
                return null;
            }
            return number;
        } catch (NumberFormatException e) {
            errors.add(label + " must be a whole number.");
            return null;
        }
    }

    /** Time of day in HH:mm or HH:mm:ss; {@code null} when empty or invalid. */
    public LocalTime time(String field, String label, boolean required) {
        String value = raw(field);
        if (value == null || value.isEmpty()) {
            if (required) {
                errors.add(label + " is required.");
            }
            return null;
        }
        try {
            return LocalTime.parse(value);
        } catch (DateTimeParseException e) {
            errors.add(label + " must be a valid time (HH:mm).");
            return null;
        }
    }

    /** Checkbox / boolean column: "on", "true", "1" and "yes" mean true. */
    public boolean bool(String field) {
        String value = raw(field);
        if (value == null) {
            return false;
        }
        String v = value.toLowerCase(Locale.ROOT);
        return v.equals("on") || v.equals("true") || v.equals("1") || v.equals("yes");
    }

    public <E extends Enum<E>> E enumValue(String field, Class<E> type, String label, E defaultValue) {
        String value = raw(field);
        if (value == null || value.isEmpty()) {
            return defaultValue;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            errors.add(label + " has an invalid value.");
            return defaultValue;
        }
    }
}
