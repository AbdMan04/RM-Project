package com.rms.factory;

/**
 * Where a factory reads raw field values from. The same field names are used
 * by the HTML forms and by the database columns, so one factory can build a
 * resource both from a submitted form and from a database row.
 */
@FunctionalInterface
public interface FieldSource {

    /** Raw value of the field, or {@code null} when absent. */
    String get(String field);
}
