package com.rms.search;

import com.rms.util.Formats;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Resource is free for the whole requested slot: it accepts bookings, the slot
 * is inside its operating hours, no pending/approved reservation overlaps it
 * and no active maintenance window overlaps it.
 *
 * <p>Two periods [s1, e1) and [s2, e2) overlap when {@code s1 < e2 AND e1 > s2}.</p>
 */
public class DateTimeSearchStrategy implements SearchStrategy {

    private final LocalDate date;
    private final LocalTime start;
    private final LocalTime end;

    public DateTimeSearchStrategy(LocalDate date, LocalTime start, LocalTime end) {
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be after start time");
        }
        this.date = date;
        this.start = start;
        this.end = end;
    }

    @Override
    public void apply(SearchQuery query) {
        query.where("r.status IN ('AVAILABLE', 'UNDER_MAINTENANCE') AND r.open_time <= ? AND r.close_time >= ?",
                start, end);
        query.where("NOT EXISTS (SELECT 1 FROM reservations x WHERE x.resource_id = r.id"
                        + " AND x.reservation_date = ? AND x.status IN ('PENDING', 'APPROVED')"
                        + " AND x.start_time < ? AND x.end_time > ?)",
                date, end, start);
        query.where("NOT EXISTS (SELECT 1 FROM maintenance_schedules m WHERE m.resource_id = r.id"
                        + " AND m.status IN ('SCHEDULED', 'IN_PROGRESS')"
                        + " AND m.start_datetime < ? AND m.end_datetime > ?)",
                LocalDateTime.of(date, end), LocalDateTime.of(date, start));
    }

    @Override
    public String describe() {
        return "Free on " + Formats.date(date) + ", " + Formats.time(start) + " – " + Formats.time(end);
    }
}
