package com.rms.dao;

import com.rms.model.Department;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DepartmentDao {

    private static final String SELECT = """
            SELECT d.id, d.faculty_id, f.name AS faculty_name, d.name,
                   (SELECT COUNT(*) FROM users u WHERE u.department_id = d.id) AS user_count,
                   (SELECT COUNT(*) FROM resources r WHERE r.department_id = d.id) AS resource_count
            FROM departments d
            JOIN faculties f ON f.id = d.faculty_id
            """;

    public List<Department> findAll(Connection c) throws SQLException {
        List<Department> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + " ORDER BY f.name, d.name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public Optional<Department> findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE d.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public void insert(Connection c, int facultyId, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO departments (faculty_id, name) VALUES (?, ?)")) {
            ps.setInt(1, facultyId);
            ps.setString(2, name);
            ps.executeUpdate();
        }
    }

    public int update(Connection c, int id, int facultyId, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE departments SET faculty_id = ?, name = ? WHERE id = ?")) {
            ps.setInt(1, facultyId);
            ps.setString(2, name);
            ps.setInt(3, id);
            return ps.executeUpdate();
        }
    }

    public int delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM departments WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }

    private Department map(ResultSet rs) throws SQLException {
        Department d = new Department();
        d.setId(rs.getInt("id"));
        d.setFacultyId(rs.getInt("faculty_id"));
        d.setFacultyName(rs.getString("faculty_name"));
        d.setName(rs.getString("name"));
        d.setUserCount(rs.getInt("user_count"));
        d.setResourceCount(rs.getInt("resource_count"));
        return d;
    }
}
