package com.rms.factory;

import java.util.HashMap;
import java.util.Map;

/** Field values held in a map (used by forms and tests). */
public class MapFieldSource implements FieldSource {

    private final Map<String, String> values;

    public MapFieldSource(Map<String, String> values) {
        this.values = new HashMap<>(values);
    }

    @Override
    public String get(String field) {
        return values.get(field);
    }
}
