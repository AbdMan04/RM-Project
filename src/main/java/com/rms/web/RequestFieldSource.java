package com.rms.web;

import com.rms.factory.FieldSource;
import jakarta.servlet.http.HttpServletRequest;

import java.util.HashMap;
import java.util.Map;

/** Adapts submitted form parameters to the factories' {@link FieldSource}. */
public class RequestFieldSource implements FieldSource {

    private final HttpServletRequest request;

    public RequestFieldSource(HttpServletRequest request) {
        this.request = request;
    }

    @Override
    public String get(String field) {
        return request.getParameter(field);
    }

    /** All submitted single-value parameters (used to re-fill a form after a validation error). */
    public static Map<String, String> asMap(HttpServletRequest request) {
        Map<String, String> map = new HashMap<>();
        request.getParameterMap().forEach((k, v) -> {
            if (v != null && v.length > 0) {
                map.put(k, v[0]);
            }
        });
        return map;
    }
}
