package com.rms.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Server-side input validation helpers (never trust the browser). */
public final class Validator {

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    /** Letters of any language, spaces, dots, apostrophes and hyphens. */
    private static final Pattern FULL_NAME = Pattern.compile("^[\\p{L}][\\p{L} .'-]{1,99}$");
    private static final Pattern UNIVERSITY_ID = Pattern.compile("^[A-Za-z0-9-]{4,20}$");

    public static final int PASSWORD_MIN = 8;
    /** BCrypt only uses the first 72 bytes of a password. */
    public static final int PASSWORD_MAX = 72;

    private Validator() {
    }

    /** Trims; returns {@code null} for null/blank input. */
    public static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static String normalizeEmail(String email) {
        String cleaned = clean(email);
        return cleaned == null ? null : cleaned.toLowerCase(Locale.ROOT);
    }

    public static boolean isValidEmail(String email) {
        return email != null && email.length() <= 150 && EMAIL.matcher(email).matches();
    }

    public static void checkFullName(String name, List<String> errors) {
        if (name == null) {
            errors.add("Full name is required.");
        } else if (!FULL_NAME.matcher(name).matches()) {
            errors.add("Full name must be 2-100 characters and contain only letters, spaces, dots, apostrophes or hyphens.");
        }
    }

    public static void checkEmail(String email, List<String> errors) {
        if (email == null) {
            errors.add("E-mail is required.");
        } else if (!isValidEmail(email)) {
            errors.add("Enter a valid e-mail address.");
        }
    }

    public static void checkUniversityId(String universityId, List<String> errors) {
        if (universityId == null) {
            errors.add("University ID is required.");
        } else if (!UNIVERSITY_ID.matcher(universityId).matches()) {
            errors.add("University ID must be 4-20 letters, digits or hyphens.");
        }
    }

    /** At least 8 characters with at least one letter and one digit. */
    public static void checkPassword(String password, List<String> errors) {
        if (password == null || password.isEmpty()) {
            errors.add("Password is required.");
            return;
        }
        if (password.length() < PASSWORD_MIN || password.length() > PASSWORD_MAX) {
            errors.add("Password must be between " + PASSWORD_MIN + " and " + PASSWORD_MAX + " characters.");
        }
        if (!password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            errors.add("Password must contain at least one letter and one digit.");
        }
    }

    public static Integer parseInt(String value) {
        String v = clean(value);
        if (v == null) {
            return null;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static LocalDate parseDate(String value) {
        String v = clean(value);
        if (v == null) {
            return null;
        }
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static LocalTime parseTime(String value) {
        String v = clean(value);
        if (v == null) {
            return null;
        }
        try {
            return LocalTime.parse(v);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Parses the value of an {@code <input type="datetime-local">} (yyyy-MM-ddTHH:mm). */
    public static LocalDateTime parseDateTime(String value) {
        String v = clean(value);
        if (v == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(v);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static <E extends Enum<E>> E parseEnum(Class<E> type, String value) {
        String v = clean(value);
        if (v == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, v);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
