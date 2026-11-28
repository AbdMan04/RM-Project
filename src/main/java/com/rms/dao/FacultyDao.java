package com.rms.dao;

import com.rms.model.Department;
import com.rms.model.Faculty;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class FacultyDao {

    /** All faculties, each with its departments (and usage counts), sorted by name. */
    public List<Faculty> findAllWithDepartments(Connection c) throws SQLException {
        Map<Integer, Faculty> faculties = new LinkedHashMap<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id, name FROM faculties ORDER BY name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                faculties.put(rs.getInt("id"), new Faculty(rs.getInt("id"), rs.getString("name")));
            }
        }
        for (Department d : new DepartmentDao().findAll(c)) {
            Faculty f = faculties.get(d.getFacultyId());
            if (f != null) {
                f.getDepartments().add(d);
            }
        }
        return new ArrayList<>(faculties.values());
    }

    public Optional<Faculty> findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id, name FROM faculties WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(new Faculty(rs.getInt("id"), rs.getString("name"))) : Optional.empty();
            }
        }
    }

    public void insert(Connection c, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO faculties (name) VALUES (?)")) {
            ps.setString(1, name);
            ps.executeUpdate();
        }
    }

    public int rename(Connection c, int id, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE faculties SET name = ? WHERE id = ?")) {
            ps.setString(1, name);
            ps.setInt(2, id);
            return ps.executeUpdate();
        }
    }

    public int delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM faculties WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }
}
