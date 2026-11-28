package com.rms.dao;

import com.rms.db.JdbcUtil;
import com.rms.model.ResourceType;
import com.rms.model.ResourceUsage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Aggregate queries for the statistics / utilization pages. */
public class StatisticsDao {

    /**
     * Per-resource request counts and booked hours for reservations dated
     * within [from, to]. Booked hours count approved and completed reservations.
     */
    public List<ResourceUsage> usage(Connection c, Integer departmentId, LocalDate from, LocalDate to) throws SQLException {
        String sql = """
                SELECT r.id, r.name, r.resource_type, d.name AS department_name, r.open_time, r.close_time, r.status,
                       COUNT(rv.id) AS total,
                       COALESCE(SUM(rv.status = 'PENDING'), 0)   AS pending,
                       COALESCE(SUM(rv.status = 'APPROVED'), 0)  AS approved,
                       COALESCE(SUM(rv.status = 'COMPLETED'), 0) AS completed,
                       COALESCE(SUM(rv.status = 'REJECTED'), 0)  AS rejected,
                       COALESCE(SUM(rv.status = 'CANCELLED'), 0) AS cancelled,
                       COALESCE(SUM(CASE WHEN rv.status IN ('APPROVED', 'COMPLETED')
                                         THEN TIME_TO_SEC(TIMEDIFF(rv.end_time, rv.start_time)) ELSE 0 END), 0) AS booked_seconds
                FROM resources r
                JOIN departments d ON d.id = r.department_id
                LEFT JOIN reservations rv ON rv.resource_id = r.id AND rv.reservation_date BETWEEN ? AND ?
                """
                + (departmentId == null ? "" : " WHERE r.department_id = ?")
                + " GROUP BY r.id, r.name, r.resource_type, d.name, r.open_time, r.close_time, r.status"
                + " ORDER BY booked_seconds DESC, total DESC, r.name";
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        List<ResourceUsage> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (departmentId == null) {
                JdbcUtil.bind(ps, from, to);
            } else {
                JdbcUtil.bind(ps, from, to, departmentId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ResourceUsage u = new ResourceUsage();
                    u.setResourceId(rs.getInt("id"));
                    u.setResourceName(rs.getString("name"));
                    u.setResourceType(ResourceType.valueOf(rs.getString("resource_type")));
                    u.setDepartmentName(rs.getString("department_name"));
                    u.setTotalRequests(rs.getInt("total"));
                    u.setPending(rs.getInt("pending"));
                    u.setApproved(rs.getInt("approved"));
                    u.setCompleted(rs.getInt("completed"));
                    u.setRejected(rs.getInt("rejected"));
                    u.setCancelled(rs.getInt("cancelled"));
                    u.setBookedHours(rs.getLong("booked_seconds") / 3600.0);
                    LocalTime open = JdbcUtil.getLocalTime(rs, "open_time");
                    LocalTime close = JdbcUtil.getLocalTime(rs, "close_time");
                    double hoursPerDay = Duration.between(open, close).toMinutes() / 60.0;
                    boolean inactive = "INACTIVE".equals(rs.getString("status"));
                    u.setAvailableHours(inactive ? 0 : hoursPerDay * days);
                    list.add(u);
                }
            }
        }
        return list;
    }

    /** Number of reservations per day in [from, to] (days without reservations are included as 0). */
    public Map<LocalDate, Integer> reservationsPerDay(Connection c, Integer departmentId, LocalDate from, LocalDate to)
            throws SQLException {
        Map<LocalDate, Integer> perDay = new LinkedHashMap<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            perDay.put(d, 0);
        }
        String sql = "SELECT rv.reservation_date, COUNT(*) FROM reservations rv JOIN resources r ON r.id = rv.resource_id"
                + " WHERE rv.reservation_date BETWEEN ? AND ? AND rv.status IN ('PENDING', 'APPROVED', 'COMPLETED')"
                + (departmentId == null ? "" : " AND r.department_id = ?")
                + " GROUP BY rv.reservation_date";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (departmentId == null) {
                JdbcUtil.bind(ps, from, to);
            } else {
                JdbcUtil.bind(ps, from, to, departmentId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    perDay.put(JdbcUtil.getLocalDate(rs, "reservation_date"), rs.getInt(2));
                }
            }
        }
        return perDay;
    }
}
