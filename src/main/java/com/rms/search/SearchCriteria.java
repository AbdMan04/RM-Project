package com.rms.search;

import com.rms.factory.FieldSource;
import com.rms.model.ResourceStatus;
import com.rms.model.ResourceType;
import com.rms.util.Formats;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * The search form values, parsed and validated. Invalid criteria are dropped
 * (and reported in {@link #getErrors()}) so the remaining ones still work.
 */
public class SearchCriteria {

    private String name;
    private ResourceType type;
    private Integer facultyId;
    private Integer departmentId;
    private String location;
    private ResourceStatus status;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer minCapacity;
    private String specification;
    private final List<String> errors = new ArrayList<>();

    public static SearchCriteria from(FieldSource params) {
        SearchCriteria c = new SearchCriteria();
        c.name = text(params.get("q"), 100);
        c.type = ResourceType.parse(params.get("type"));
        c.facultyId = positiveInt(params.get("facultyId"));
        c.departmentId = positiveInt(params.get("departmentId"));
        c.location = text(params.get("location"), 100);
        c.specification = text(params.get("spec"), 100);

        String status = params.get("status");
        if (status != null && !status.isBlank()) {
            try {
                c.status = ResourceStatus.valueOf(status.trim());
            } catch (IllegalArgumentException e) {
                c.errors.add("Unknown availability status.");
            }
        }

        String capacity = params.get("minCapacity");
        if (capacity != null && !capacity.isBlank()) {
            Integer value = positiveInt(capacity);
            if (value == null) {
                c.errors.add("Capacity must be a positive whole number.");
            } else {
                c.minCapacity = value;
            }
        }

        c.parseDateTime(params.get("date"), params.get("start"), params.get("end"));
        return c;
    }

    private void parseDateTime(String dateValue, String startValue, String endValue) {
        boolean anyGiven = !isBlank(dateValue) || !isBlank(startValue) || !isBlank(endValue);
        if (!anyGiven) {
            return;
        }
        if (isBlank(dateValue) || isBlank(startValue) || isBlank(endValue)) {
            errors.add("To search by date and time, enter a date, a start time and an end time.");
            return;
        }
        try {
            LocalDate d = LocalDate.parse(dateValue.trim());
            LocalTime s = LocalTime.parse(startValue.trim());
            LocalTime e = LocalTime.parse(endValue.trim());
            if (!e.isAfter(s)) {
                errors.add("The end time must be after the start time.");
                return;
            }
            if (d.isBefore(LocalDate.now())) {
                errors.add("Choose today or a future date.");
                return;
            }
            date = d;
            startTime = s;
            endTime = e;
        } catch (DateTimeParseException ex) {
            errors.add("Enter a valid date and time.");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String text(String value, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }

    private static Integer positiveInt(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            int n = Integer.parseInt(value.trim());
            return n > 0 ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public boolean isDateTimeSearch() {
        return date != null && startTime != null && endTime != null;
    }

    public boolean hasAnyFilter() {
        return name != null || type != null || facultyId != null || departmentId != null || location != null
                || status != null || isDateTimeSearch() || minCapacity != null || specification != null;
    }

    // ------------------------------------------------------- getters/setters

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ResourceType getType() {
        return type;
    }

    public void setType(ResourceType type) {
        this.type = type;
    }

    public Integer getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(Integer facultyId) {
        this.facultyId = facultyId;
    }

    public Integer getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Integer departmentId) {
        this.departmentId = departmentId;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public ResourceStatus getStatus() {
        return status;
    }

    public void setStatus(ResourceStatus status) {
        this.status = status;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setDateTime(LocalDate date, LocalTime start, LocalTime end) {
        this.date = date;
        this.startTime = start;
        this.endTime = end;
    }

    public Integer getMinCapacity() {
        return minCapacity;
    }

    public void setMinCapacity(Integer minCapacity) {
        this.minCapacity = minCapacity;
    }

    public String getSpecification() {
        return specification;
    }

    public void setSpecification(String specification) {
        this.specification = specification;
    }

    public List<String> getErrors() {
        return errors;
    }

    /** Values for re-filling the HTML form. */
    public String getDateValue() {
        return date == null ? "" : date.toString();
    }

    public String getStartValue() {
        return Formats.time(startTime);
    }

    public String getEndValue() {
        return Formats.time(endTime);
    }
}
