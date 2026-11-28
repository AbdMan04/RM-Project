package com.rms.dao;

import com.rms.db.JdbcUtil;
import com.rms.model.ResourceAuthorization;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Training authorizations for equipment that requires them. */
public class AuthorizationDao {

    public void grant(Connection c, int userId, int resourceId, int grantedBy) throws SQLException {
        String sql = "INSERT INTO resource_authorizations (user_id, resource_id, granted_by) VALUES (?, ?, ?)"
                + " ON DUPLICATE KEY UPDATE granted_by = VALUES(granted_by), granted_at = CURRENT_TIMESTAMP";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, userId, resourceId, grantedBy);
            ps.executeUpdate();
        }
    }

    public int revoke(Connection c, int userId, int resourceId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "DELETE FROM resource_authorizations WHERE user_id = ? AND resource_id = ?")) {
            JdbcUtil.bind(ps, userId, resourceId);
            return ps.executeUpdate();
        }
    }

    public boolean isAuthorized(Connection c, int userId, int resourceId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM resource_authorizations WHERE user_id = ? AND resource_id = ?")) {
            JdbcUtil.bind(ps, userId, resourceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<ResourceAuthorization> findByResource(Connection c, int resourceId) throws SQLException {
        String sql = """
                SELECT a.user_id, a.resource_id, a.granted_at, u.full_name, u.email, u.university_id,
                       g.full_name AS granted_by_name
                FROM resource_authorizations a
                JOIN users u ON u.id = a.user_id
                LEFT JOIN users g ON g.id = a.granted_by
                WHERE a.resource_id = ?
                ORDER BY u.full_name
                """;
        List<ResourceAuthorization> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, resourceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ResourceAuthorization a = new ResourceAuthorization();
                    a.setUserId(rs.getInt("user_id"));
                    a.setResourceId(rs.getInt("resource_id"));
                    a.setGrantedAt(JdbcUtil.getLocalDateTime(rs, "granted_at"));
                    a.setUserFullName(rs.getString("full_name"));
                    a.setUserEmail(rs.getString("email"));
                    a.setUniversityId(rs.getString("university_id"));
                    a.setGrantedByName(rs.getString("granted_by_name"));
                    list.add(a);
                }
            }
        }
        return list;
    }
}
