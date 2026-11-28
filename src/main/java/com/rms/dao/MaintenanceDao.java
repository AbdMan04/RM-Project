package com.rms.dao;

import com.rms.db.JdbcUtil;
import com.rms.model.MaintenanceSchedule;
import com.rms.model.MaintenanceStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MaintenanceDao {

    private static final String SELECT = """
            SELECT m.id, m.resource_id, r.name AS resource_name, r.department_id AS resource_department_id,
                   m.start_datetime, m.end_datetime, m.description, m.status, m.scheduled_by,
                   u.full_name AS scheduled_by_name, m.created_at
            FROM maintenance_schedules m
            JOIN resources r ON r.id = m.resource_id
            LEFT JOIN users u ON u.id = m.scheduled_by
            """;

    public int insert(Connection c, MaintenanceSchedule m) throws SQLException {
        String sql = "INSERT INTO maintenance_schedules (resource_id, start_datetime, end_datetime, description, status, scheduled_by)"
                + " VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            JdbcUtil.bind(ps, m.getResourceId(), m.getStartDateTime(), m.getEndDateTime(), m.getDescription(),
                    m.getStatus(), m.getScheduledBy());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public Optional<MaintenanceSchedule> findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE m.id = ?")) {
            ps.setInt(1, id);
            return list(ps).stream().findFirst();
        }
    }

    public List<MaintenanceSchedule> findByResource(Connection c, int resourceId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE m.resource_id = ? ORDER BY m.start_datetime DESC")) {
            ps.setInt(1, resourceId);
            return list(ps);
        }
    }

    /** Active windows of the resource that end after {@code from}, soonest first. */
    public List<MaintenanceSchedule> findUpcomingByResource(Connection c, int resourceId, LocalDateTime from) throws SQLException {
        String sql = SELECT + " WHERE m.resource_id = ? AND m.status IN ('SCHEDULED', 'IN_PROGRESS') AND m.end_datetime > ?"
                + " ORDER BY m.start_datetime";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, resourceId, from);
            return list(ps);
        }
    }

    /** All windows (optionally of one department): active ones first, then most recent. */
    public List<MaintenanceSchedule> findAll(Connection c, Integer departmentId) throws SQLException {
        String sql = SELECT + (departmentId == null ? "" : " WHERE r.department_id = ?")
                + " ORDER BY m.status IN ('SCHEDULED', 'IN_PROGRESS') DESC, m.start_datetime DESC LIMIT 300";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (departmentId != null) {
                ps.setInt(1, departmentId);
            }
            return list(ps);
        }
    }

    public int countOverlapping(Connection c, int resourceId, LocalDateTime start, LocalDateTime end, Integer excludeId)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_schedules WHERE resource_id = ? AND status IN ('SCHEDULED', 'IN_PROGRESS')"
                + " AND start_datetime < ? AND end_datetime > ? AND id <> ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, resourceId, end, start, excludeId == null ? 0 : excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void updateStatus(Connection c, int id, MaintenanceStatus status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE maintenance_schedules SET status = ? WHERE id = ?")) {
            JdbcUtil.bind(ps, status, id);
            ps.executeUpdate();
        }
    }

    public boolean updateStatusIf(Connection c, int id, MaintenanceStatus expected, MaintenanceStatus status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE maintenance_schedules SET status = ? WHERE id = ? AND status = ?")) {
            JdbcUtil.bind(ps, status, id, expected);
            return ps.executeUpdate() == 1;
        }
    }

    /** Scheduled windows that have started but not ended. */
    public List<MaintenanceSchedule> findToStart(Connection c, LocalDateTime now) throws SQLException {
        String sql = SELECT + " WHERE m.status = 'SCHEDULED' AND m.start_datetime <= ? AND m.end_datetime > ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, now, now);
            return list(ps);
        }
    }

    /** Scheduled / in-progress windows that have ended. */
    public List<MaintenanceSchedule> findToFinish(Connection c, LocalDateTime now) throws SQLException {
        String sql = SELECT + " WHERE m.status IN ('SCHEDULED', 'IN_PROGRESS') AND m.end_datetime <= ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, now);
            return list(ps);
        }
    }

    /** Whether another active window covers {@code now} for the resource. */
    public boolean hasActiveWindowAt(Connection c, int resourceId, LocalDateTime now, int excludeId) throws SQLException {
        String sql = "SELECT 1 FROM maintenance_schedules WHERE resource_id = ? AND status IN ('SCHEDULED', 'IN_PROGRESS')"
                + " AND start_datetime <= ? AND end_datetime > ? AND id <> ? LIMIT 1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, resourceId, now, now, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int countActive(Connection c, Integer departmentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_schedules m JOIN resources r ON r.id = m.resource_id"
                + " WHERE m.status IN ('SCHEDULED', 'IN_PROGRESS')" + (departmentId == null ? "" : " AND r.department_id = ?");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (departmentId != null) {
                ps.setInt(1, departmentId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private List<MaintenanceSchedule> list(PreparedStatement ps) throws SQLException {
        List<MaintenanceSchedule> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MaintenanceSchedule m = new MaintenanceSchedule();
                m.setId(rs.getInt("id"));
                m.setResourceId(rs.getInt("resource_id"));
                m.setResourceName(rs.getString("resource_name"));
                m.setResourceDepartmentId(rs.getInt("resource_department_id"));
                m.setStartDateTime(JdbcUtil.getLocalDateTime(rs, "start_datetime"));
                m.setEndDateTime(JdbcUtil.getLocalDateTime(rs, "end_datetime"));
                m.setDescription(rs.getString("description"));
                m.setStatus(MaintenanceStatus.valueOf(rs.getString("status")));
                m.setScheduledBy(JdbcUtil.getInteger(rs, "scheduled_by"));
                m.setScheduledByName(rs.getString("scheduled_by_name"));
                m.setCreatedAt(JdbcUtil.getLocalDateTime(rs, "created_at"));
                list.add(m);
            }
        }
        return list;
    }
}
