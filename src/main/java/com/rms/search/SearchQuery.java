package com.rms.search;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Collects the SQL conditions and their parameters contributed by search
 * strategies. Conditions are always combined with AND, and values are always
 * passed as prepared-statement parameters (never concatenated into SQL).
 *
 * <p>Table aliases available to strategies: {@code r} resources,
 * {@code d} departments, {@code f} faculties, {@code c} categories,
 * {@code l} laboratories, {@code cw} computer_workstations,
 * {@code se} scientific_equipment, {@code mr} meeting_rooms.</p>
 */
public class SearchQuery {

    private final List<String> conditions = new ArrayList<>();
    private final List<Object> parameters = new ArrayList<>();

    public SearchQuery where(String condition, Object... params) {
        conditions.add(condition);
        Collections.addAll(parameters, params);
        return this;
    }

    /** {@code ""} when there are no conditions, otherwise {@code " WHERE (a) AND (b)"}. */
    public String whereClause() {
        if (conditions.isEmpty()) {
            return "";
        }
        return " WHERE (" + String.join(") AND (", conditions) + ")";
    }

    public List<String> getConditions() {
        return Collections.unmodifiableList(conditions);
    }

    public List<Object> getParameters() {
        return Collections.unmodifiableList(parameters);
    }
}
