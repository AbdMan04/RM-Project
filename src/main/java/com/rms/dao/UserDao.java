package com.rms.dao;

import com.rms.db.JdbcUtil;
import com.rms.model.Role;
import com.rms.model.User;
import com.rms.model.UserStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class UserDao {

    private static final String SELECT = """
            SELECT u.id, u.full_name, u.email, u.password_hash, u.university_id, u.department_id,
                   d.name AS department_name, d.faculty_id, f.name AS faculty_name,
                   u.role, u.status, u.created_at
            FROM users u
            JOIN departments d ON d.id = u.department_id
            JOIN faculties f ON f.id = d.faculty_id
            """;

    public Optional<User> findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE u.id = ?")) {
            ps.setInt(1, id);
            return single(ps);
        }
    }

    public Optional<User> findByEmail(Connection c, String email) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE u.email = ?")) {
            ps.setString(1, email);
            return single(ps);
        }
    }

    public Optional<User> findByEmailOrUniversityId(Connection c, String identifier) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE u.email = ? OR u.university_id = ?")) {
            ps.setString(1, identifier);
            ps.setString(2, identifier);
            return single(ps);
        }
    }

    public boolean emailExists(Connection c, String email, Integer excludeUserId) throws SQLException {
        return exists(c, "SELECT 1 FROM users WHERE email = ? AND id <> ?", email, excludeUserId == null ? 0 : excludeUserId);
    }

    public boolean universityIdExists(Connection c, String universityId, Integer excludeUserId) throws SQLException {
        return exists(c, "SELECT 1 FROM users WHERE university_id = ? AND id <> ?", universityId,
                excludeUserId == null ? 0 : excludeUserId);
    }

    private boolean exists(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(Connection c, User u) throws SQLException {
        String sql = "INSERT INTO users (full_name, email, password_hash, university_id, department_id, role, status)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            JdbcUtil.bind(ps, u.getFullName(), u.getEmail(), u.getPasswordHash(), u.getUniversityId(),
                    u.getDepartmentId(), u.getRole(), u.getStatus() == null ? UserStatus.ACTIVE : u.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public void updateProfile(Connection c, int id, String fullName, int departmentId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET full_name = ?, department_id = ? WHERE id = ?")) {
            JdbcUtil.bind(ps, fullName, departmentId, id);
            ps.executeUpdate();
        }
    }

    public void updateByAdmin(Connection c, User u) throws SQLException {
        String sql = "UPDATE users SET full_name = ?, email = ?, university_id = ?, department_id = ?, role = ? WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, u.getFullName(), u.getEmail(), u.getUniversityId(), u.getDepartmentId(), u.getRole(), u.getId());
            ps.executeUpdate();
        }
    }

    public void updatePassword(Connection c, int id, String passwordHash) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?")) {
            JdbcUtil.bind(ps, passwordHash, id);
            ps.executeUpdate();
        }
    }

    public void updateStatus(Connection c, int id, UserStatus status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET status = ? WHERE id = ?")) {
            JdbcUtil.bind(ps, status, id);
            ps.executeUpdate();
        }
    }

    public void delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /** Admin user list with optional text / role / status filters. */
    public List<User> search(Connection c, String text, Role role, UserStatus status) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (text != null && !text.isBlank()) {
            sql.append(" AND (u.full_name LIKE ? OR u.email LIKE ? OR u.university_id LIKE ?)");
            String like = JdbcUtil.likeContains(text.trim());
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (role != null) {
            sql.append(" AND u.role = ?");
            params.add(role);
        }
        if (status != null) {
            sql.append(" AND u.status = ?");
            params.add(status);
        }
        sql.append(" ORDER BY u.role, u.full_name");
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            JdbcUtil.bind(ps, params);
            return list(ps);
        }
    }

    public Map<Role, Integer> countByRole(Connection c) throws SQLException {
        Map<Role, Integer> counts = new EnumMap<>(Role.class);
        for (Role r : Role.values()) {
            counts.put(r, 0);
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT role, COUNT(*) FROM users GROUP BY role");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(Role.valueOf(rs.getString(1)), rs.getInt(2));
            }
        }
        return counts;
    }

    public int countByStatus(Connection c, UserStatus status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM users WHERE status = ?")) {
            JdbcUtil.bind(ps, status);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public int countActiveSystemAdmins(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM users WHERE role = 'SYSTEM_ADMIN' AND status = 'ACTIVE'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private Optional<User> single(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(map(rs)) : Optional.empty();
        }
    }

    private List<User> list(PreparedStatement ps) throws SQLException {
        List<User> users = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(map(rs));
            }
        }
        return users;
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setUniversityId(rs.getString("university_id"));
        u.setDepartmentId(rs.getInt("department_id"));
        u.setDepartmentName(rs.getString("department_name"));
        u.setFacultyId(rs.getInt("faculty_id"));
        u.setFacultyName(rs.getString("faculty_name"));
        u.setRole(Role.valueOf(rs.getString("role")));
        u.setStatus(UserStatus.valueOf(rs.getString("status")));
        u.setCreatedAt(JdbcUtil.getLocalDateTime(rs, "created_at"));
        return u;
    }
}
