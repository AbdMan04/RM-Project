package com.rms.service;

import com.rms.dao.SettingsDao;
import com.rms.db.Db;
import com.rms.exception.ValidationException;
import com.rms.model.SystemSetting;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** System-wide settings managed by the system administrator (cached in memory). */
public class SettingsService {

    public static final String SYSTEM_NAME = "system_name";
    public static final String EMAIL_DOMAIN = "university_email_domain";
    public static final String MAX_RESERVATION_HOURS = "max_reservation_hours";
    public static final String MAX_ADVANCE_DAYS = "max_advance_booking_days";
    public static final String MAX_PENDING_PER_USER = "max_pending_requests_per_user";
    public static final String SESSION_TIMEOUT_MINUTES = "session_timeout_minutes";

    private static final Pattern DOMAIN = Pattern.compile("^([a-z0-9-]+\\.)+[a-z]{2,}$");

    private record Definition(String label, String defaultValue, String description, boolean numeric, int min, int max) {
    }

    private static final Map<String, Definition> DEFINITIONS = new LinkedHashMap<>();

    static {
        DEFINITIONS.put(SYSTEM_NAME, new Definition("System name", "UniReserve",
                "Name shown in the navigation bar", false, 2, 40));
        DEFINITIONS.put(EMAIL_DOMAIN, new Definition("University e-mail domain", "university.edu",
                "Only e-mails ending with @<domain> may register (leave empty to allow any domain)", false, 0, 100));
        DEFINITIONS.put(MAX_RESERVATION_HOURS, new Definition("Maximum reservation length (hours)", "4",
                "Maximum length of one reservation, in hours", true, 1, 24));
        DEFINITIONS.put(MAX_ADVANCE_DAYS, new Definition("Booking horizon (days)", "60",
                "How many days ahead a resource can be reserved", true, 1, 365));
        DEFINITIONS.put(MAX_PENDING_PER_USER, new Definition("Pending requests per user", "5",
                "Maximum number of pending requests a user can have at once", true, 1, 50));
        DEFINITIONS.put(SESSION_TIMEOUT_MINUTES, new Definition("Session timeout (minutes)", "30",
                "Inactive sessions expire after this many minutes", true, 5, 480));
    }

    private static volatile Map<String, String> cache;

    private final SettingsDao settingsDao = new SettingsDao();

    public static void invalidateCache() {
        cache = null;
    }

    private Map<String, String> values() {
        Map<String, String> current = cache;
        if (current == null) {
            Map<String, String> loaded = new HashMap<>();
            for (SystemSetting s : Db.withConnection(settingsDao::findAll)) {
                loaded.put(s.getKey(), s.getValue());
            }
            cache = current = loaded;
        }
        return current;
    }

    public String get(String key) {
        Definition def = DEFINITIONS.get(key);
        return values().getOrDefault(key, def == null ? "" : def.defaultValue());
    }

    public int getInt(String key) {
        try {
            return Integer.parseInt(get(key).trim());
        } catch (NumberFormatException e) {
            return Integer.parseInt(DEFINITIONS.get(key).defaultValue());
        }
    }

    /** All settings in display order with their current values. */
    public List<SystemSetting> findAll() {
        List<SystemSetting> list = new ArrayList<>();
        for (Map.Entry<String, Definition> e : DEFINITIONS.entrySet()) {
            Definition def = e.getValue();
            SystemSetting s = new SystemSetting(e.getKey(), get(e.getKey()), def.description());
            s.setLabel(def.label());
            s.setNumeric(def.numeric());
            s.setMin(def.min());
            s.setMax(def.max());
            list.add(s);
        }
        return list;
    }

    /** Validates and saves all submitted settings in one transaction. */
    public void update(Map<String, String> submitted) {
        List<String> errors = new ArrayList<>();
        Map<String, String> clean = new LinkedHashMap<>();
        for (Map.Entry<String, Definition> e : DEFINITIONS.entrySet()) {
            String key = e.getKey();
            Definition def = e.getValue();
            String value = submitted.get(key);
            value = value == null ? "" : value.trim();
            if (def.numeric()) {
                try {
                    int n = Integer.parseInt(value);
                    if (n < def.min() || n > def.max()) {
                        errors.add(def.label() + " must be between " + def.min() + " and " + def.max() + ".");
                    }
                } catch (NumberFormatException ex) {
                    errors.add(def.label() + " must be a whole number.");
                }
            } else if (key.equals(EMAIL_DOMAIN)) {
                value = value.toLowerCase().replaceFirst("^@", "");
                if (!value.isEmpty() && !DOMAIN.matcher(value).matches()) {
                    errors.add("Enter a valid e-mail domain such as university.edu (or leave it empty).");
                }
            } else if (value.length() < def.min() || value.length() > def.max()) {
                errors.add(def.label() + " must be " + def.min() + "-" + def.max() + " characters.");
            }
            clean.put(key, value);
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        Db.inTransaction(c -> {
            for (Map.Entry<String, String> e : clean.entrySet()) {
                settingsDao.upsert(c, e.getKey(), e.getValue(), DEFINITIONS.get(e.getKey()).description());
            }
            return null;
        });
        invalidateCache();
    }
}
