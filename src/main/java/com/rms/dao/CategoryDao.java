package com.rms.dao;

import com.rms.model.ResourceCategory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CategoryDao {

    private static final String SELECT = """
            SELECT c.id, c.name, c.description,
                   (SELECT COUNT(*) FROM resources r WHERE r.category_id = c.id) AS resource_count
            FROM resource_categories c
            """;

    public List<ResourceCategory> findAll(Connection c) throws SQLException {
        List<ResourceCategory> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(SELECT + " ORDER BY c.name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public Optional<ResourceCategory> findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE c.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public void insert(Connection c, String name, String description) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO resource_categories (name, description) VALUES (?, ?)")) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.executeUpdate();
        }
    }

    public int update(Connection c, int id, String name, String description) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE resource_categories SET name = ?, description = ? WHERE id = ?")) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setInt(3, id);
            return ps.executeUpdate();
        }
    }

    public int delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM resource_categories WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }

    private ResourceCategory map(ResultSet rs) throws SQLException {
        ResourceCategory cat = new ResourceCategory();
        cat.setId(rs.getInt("id"));
        cat.setName(rs.getString("name"));
        cat.setDescription(rs.getString("description"));
        cat.setResourceCount(rs.getInt("resource_count"));
        return cat;
    }
}
