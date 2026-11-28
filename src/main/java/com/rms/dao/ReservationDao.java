package com.rms.dao;

import com.rms.db.JdbcUtil;
import com.rms.model.Reservation;
import com.rms.model.ReservationPurpose;
import com.rms.model.ReservationStatus;
import com.rms.model.ResourceType;
import com.rms.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class ReservationDao {

    private static final String SELECT = """
            SELECT rv.id, rv.resource_id, rv.user_id, rv.reservation_date, rv.start_time, rv.end_time,
                   rv.purpose, rv.notes, rv.status, rv.status_reason, rv.created_at, rv.updated_at,
                   r.name AS resource_name, r.resource_type, r.location AS resource_location,
                   r.department_id AS resource_department_id,
                   u.full_name AS user_full_name, u.email AS user_email, u.role AS user_role
            FROM reservations rv
            JOIN resources r ON r.id = rv.resource_id
            JOIN users u ON u.id = rv.user_id
            """;

    public int insert(Connection c, Reservation r) throws SQLException {
        String sql = "INSERT INTO reservations (resource_id, user_id, reservation_date, start_time, end_time, purpose, notes, status)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            JdbcUtil.bind(ps, r.getResourceId(), r.getUserId(), r.getReservationDate(), r.getStartTime(), r.getEndTime(),
                    r.getPurpose(), r.getNotes(), r.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public Optional<Reservation> findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE rv.id = ?")) {
            ps.setInt(1, id);
            List<Reservation> list = list(ps);
            return list.stream().findFirst();
        }
    }

    /** Locks the reservation row (only that row) and returns its current state. */
    public Optional<Reservation> lockById(Connection c, int id) throws SQLException {
        String sql = "SELECT id, resource_id, user_id, reservation_date, start_time, end_time, purpose, status"
                + " FROM reservations WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Reservation r = new Reservation();
                r.setId(rs.getInt("id"));
                r.setResourceId(rs.getInt("resource_id"));
                r.setUserId(rs.getInt("user_id"));
                r.setReservationDate(JdbcUtil.getLocalDate(rs, "reservation_date"));
                r.setStartTime(JdbcUtil.getLocalTime(rs, "start_time"));
                r.setEndTime(JdbcUtil.getLocalTime(rs, "end_time"));
                r.setPurpose(ReservationPurpose.valueOf(rs.getString("purpose")));
                r.setStatus(ReservationStatus.valueOf(rs.getString("status")));
                return Optional.of(r);
            }
        }
    }

    public void updateStatus(Connection c, int id, ReservationStatus status, String reason) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE reservations SET status = ?, status_reason = ? WHERE id = ?")) {
            JdbcUtil.bind(ps, status, reason, id);
            ps.executeUpdate();
        }
    }

    /** Conditional update used by background jobs; returns true if the row was still in {@code expected}. */
    public boolean updateStatusIf(Connection c, int id, ReservationStatus expected, ReservationStatus status, String reason)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE reservations SET status = ?, status_reason = ? WHERE id = ? AND status = ?")) {
            JdbcUtil.bind(ps, status, reason, id, expected);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Counts reservations of the resource on that day, in one of the given
     * statuses, whose time range overlaps [start, end).
     */
    public int countOverlapping(Connection c, int resourceId, LocalDate date, LocalTime start, LocalTime end,
                                Collection<ReservationStatus> statuses, Integer excludeReservationId) throws SQLException {
        String placeholders = statuses.stream().map(s -> "?").collect(Collectors.joining(", "));
        String sql = "SELECT COUNT(*) FROM reservations WHERE resource_id = ? AND reservation_date = ?"
                + " AND status IN (" + placeholders + ") AND start_time < ? AND end_time > ? AND id <> ?";
        List<Object> params = new ArrayList<>();
        params.add(resourceId);
        params.add(date);
        params.addAll(statuses);
        params.add(end);
        params.add(start);
        params.add(excludeReservationId == null ? 0 : excludeReservationId);
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Pending/approved reservations of the resource that overlap the [start, end) date-time window. */
    public List<Reservation> findActiveOverlapping(Connection c, int resourceId, LocalDateTime start, LocalDateTime end)
            throws SQLException {
        String sql = SELECT + " WHERE rv.resource_id = ? AND rv.status IN ('PENDING', 'APPROVED')"
                + " AND TIMESTAMP(rv.reservation_date, rv.start_time) < ? AND TIMESTAMP(rv.reservation_date, rv.end_time) > ?"
                + " ORDER BY rv.reservation_date, rv.start_time";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, resourceId, end, start);
            return list(ps);
        }
    }

    public int countPendingByUser(Connection c, int userId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM reservations WHERE user_id = ? AND status = 'PENDING'")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public List<Reservation> findByUser(Connection c, int userId) throws SQLException {
        String sql = SELECT + " WHERE rv.user_id = ? ORDER BY rv.reservation_date DESC, rv.start_time DESC";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return list(ps);
        }
    }

    /** Upcoming pending/approved reservations of a user, soonest first. */
    public List<Reservation> findUpcomingByUser(Connection c, int userId, LocalDateTime now, int limit) throws SQLException {
        String sql = SELECT + " WHERE rv.user_id = ? AND rv.status IN ('PENDING', 'APPROVED')"
                + " AND TIMESTAMP(rv.reservation_date, rv.start_time) > ?"
                + " ORDER BY rv.reservation_date, rv.start_time LIMIT ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, userId, now, limit);
            return list(ps);
        }
    }

    public List<Reservation> findByFilter(Connection c, ReservationFilter f) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (f.getDepartmentId() != null) {
            sql.append(" AND r.department_id = ?");
            params.add(f.getDepartmentId());
        }
        if (f.getResourceId() != null) {
            sql.append(" AND rv.resource_id = ?");
            params.add(f.getResourceId());
        }
        if (f.getStatus() != null) {
            sql.append(" AND rv.status = ?");
            params.add(f.getStatus());
        }
        if (f.getFromDate() != null) {
            sql.append(" AND rv.reservation_date >= ?");
            params.add(f.getFromDate());
        }
        if (f.getToDate() != null) {
            sql.append(" AND rv.reservation_date <= ?");
            params.add(f.getToDate());
        }
        if (f.getUserText() != null && !f.getUserText().isBlank()) {
            sql.append(" AND (u.full_name LIKE ? OR u.email LIKE ? OR r.name LIKE ?)");
            String like = JdbcUtil.likeContains(f.getUserText().trim());
            params.add(like);
            params.add(like);
            params.add(like);
        }
        // pending requests first (oldest first), everything else newest first
        sql.append(" ORDER BY (rv.status = 'PENDING') DESC,"
                + " CASE WHEN rv.status = 'PENDING' THEN TIMESTAMP(rv.reservation_date, rv.start_time) END ASC,"
                + " rv.reservation_date DESC, rv.start_time DESC LIMIT 500");
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            JdbcUtil.bind(ps, params);
            return list(ps);
        }
    }

    /** Pending/approved reservations of a resource on one day (to show taken time slots). */
    public List<Reservation> findActiveOnDate(Connection c, int resourceId, LocalDate date) throws SQLException {
        String sql = SELECT + " WHERE rv.resource_id = ? AND rv.reservation_date = ? AND rv.status IN ('PENDING', 'APPROVED')"
                + " ORDER BY rv.start_time";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, resourceId, date);
            return list(ps);
        }
    }

    public int countUpcomingActiveByResource(Connection c, int resourceId, LocalDateTime now) throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations WHERE resource_id = ? AND status IN ('PENDING', 'APPROVED')"
                + " AND TIMESTAMP(reservation_date, end_time) > ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, resourceId, now);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** IDs of approved reservations whose end time has passed. */
    public List<Integer> findFinishedApprovedIds(Connection c, LocalDateTime now) throws SQLException {
        return ids(c, "SELECT id FROM reservations WHERE status = 'APPROVED' AND TIMESTAMP(reservation_date, end_time) <= ?", now);
    }

    /** IDs of pending requests whose start time has passed without a decision. */
    public List<Integer> findExpiredPendingIds(Connection c, LocalDateTime now) throws SQLException {
        return ids(c, "SELECT id FROM reservations WHERE status = 'PENDING' AND TIMESTAMP(reservation_date, start_time) <= ?", now);
    }

    private List<Integer> ids(Connection c, String sql, Object param) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    /** Number of reservations per status, optionally limited to a department. */
    public Map<ReservationStatus, Integer> countByStatus(Connection c, Integer departmentId) throws SQLException {
        Map<ReservationStatus, Integer> counts = new EnumMap<>(ReservationStatus.class);
        for (ReservationStatus s : ReservationStatus.values()) {
            counts.put(s, 0);
        }
        String sql = "SELECT rv.status, COUNT(*) FROM reservations rv JOIN resources r ON r.id = rv.resource_id"
                + (departmentId == null ? "" : " WHERE r.department_id = ?") + " GROUP BY rv.status";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (departmentId != null) {
                ps.setInt(1, departmentId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    counts.put(ReservationStatus.valueOf(rs.getString(1)), rs.getInt(2));
                }
            }
        }
        return counts;
    }

    /** Approved reservations taking place today, optionally limited to a department. */
    public List<Reservation> findApprovedOn(Connection c, LocalDate date, Integer departmentId) throws SQLException {
        String sql = SELECT + " WHERE rv.status = 'APPROVED' AND rv.reservation_date = ?"
                + (departmentId == null ? "" : " AND r.department_id = ?") + " ORDER BY rv.start_time";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, java.sql.Date.valueOf(date));
            if (departmentId != null) {
                ps.setInt(2, departmentId);
            }
            return list(ps);
        }
    }

    private List<Reservation> list(PreparedStatement ps) throws SQLException {
        List<Reservation> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    private Reservation map(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setId(rs.getInt("id"));
        r.setResourceId(rs.getInt("resource_id"));
        r.setUserId(rs.getInt("user_id"));
        r.setReservationDate(JdbcUtil.getLocalDate(rs, "reservation_date"));
        r.setStartTime(JdbcUtil.getLocalTime(rs, "start_time"));
        r.setEndTime(JdbcUtil.getLocalTime(rs, "end_time"));
        r.setPurpose(ReservationPurpose.valueOf(rs.getString("purpose")));
        r.setNotes(rs.getString("notes"));
        r.setStatus(ReservationStatus.valueOf(rs.getString("status")));
        r.setStatusReason(rs.getString("status_reason"));
        r.setCreatedAt(JdbcUtil.getLocalDateTime(rs, "created_at"));
        r.setUpdatedAt(JdbcUtil.getLocalDateTime(rs, "updated_at"));
        r.setResourceName(rs.getString("resource_name"));
        r.setResourceType(ResourceType.valueOf(rs.getString("resource_type")));
        r.setResourceLocation(rs.getString("resource_location"));
        r.setResourceDepartmentId(rs.getInt("resource_department_id"));
        r.setUserFullName(rs.getString("user_full_name"));
        r.setUserEmail(rs.getString("user_email"));
        r.setUserRole(Role.valueOf(rs.getString("user_role")));
        return r;
    }
}
