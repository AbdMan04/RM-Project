package com.rms.dao;

import com.rms.db.JdbcUtil;
import com.rms.model.ReservationHistory;
import com.rms.model.ReservationStatus;
import com.rms.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Reservation approval / status history. */
public class ReservationHistoryDao {

    public void insert(Connection c, int reservationId, ReservationStatus oldStatus, ReservationStatus newStatus,
                       Integer changedBy, String reason) throws SQLException {
        String sql = "INSERT INTO reservation_history (reservation_id, old_status, new_status, changed_by, reason)"
                + " VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.bind(ps, reservationId, oldStatus, newStatus, changedBy, reason);
            ps.executeUpdate();
        }
    }

    public List<ReservationHistory> findByReservation(Connection c, int reservationId) throws SQLException {
        String sql = """
                SELECT h.id, h.reservation_id, h.old_status, h.new_status, h.changed_by, h.reason, h.changed_at,
                       u.full_name AS changed_by_name, u.role AS changed_by_role
                FROM reservation_history h
                LEFT JOIN users u ON u.id = h.changed_by
                WHERE h.reservation_id = ?
                ORDER BY h.changed_at, h.id
                """;
        List<ReservationHistory> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReservationHistory h = new ReservationHistory();
                    h.setId(rs.getInt("id"));
                    h.setReservationId(rs.getInt("reservation_id"));
                    h.setOldStatus(JdbcUtil.getEnum(rs, "old_status", ReservationStatus.class));
                    h.setNewStatus(JdbcUtil.getEnum(rs, "new_status", ReservationStatus.class));
                    h.setChangedBy(JdbcUtil.getInteger(rs, "changed_by"));
                    h.setChangedByName(rs.getString("changed_by_name"));
                    h.setChangedByRole(JdbcUtil.getEnum(rs, "changed_by_role", Role.class));
                    h.setReason(rs.getString("reason"));
                    h.setChangedAt(JdbcUtil.getLocalDateTime(rs, "changed_at"));
                    list.add(h);
                }
            }
        }
        return list;
    }
}
