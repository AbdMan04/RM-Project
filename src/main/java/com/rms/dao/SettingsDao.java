package com.rms.dao;

import com.rms.model.SystemSetting;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SettingsDao {

    public List<SystemSetting> findAll(Connection c) throws SQLException {
        List<SystemSetting> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT setting_key, setting_value, description FROM system_settings ORDER BY setting_key");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new SystemSetting(rs.getString(1), rs.getString(2), rs.getString(3)));
            }
        }
        return list;
    }

    /** Inserts or updates one setting. */
    public void upsert(Connection c, String key, String value, String description) throws SQLException {
        String sql = "INSERT INTO system_settings (setting_key, setting_value, description) VALUES (?, ?, ?)"
                + " ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.setString(3, description);
            ps.executeUpdate();
        }
    }
}
