package com.skillbridge.dao;

import com.skillbridge.exception.ConflictException;
import com.skillbridge.model.AvailabilitySlot;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC DAO for student weekly availability slots (Lab 11).
 */
public class AvailabilityDao {

    public List<AvailabilitySlot> findByUserId(int userId) throws SQLException {
        String sql = "SELECT id, user_id, day_of_week, start_time, end_time, preferred_mode "
                + "FROM availability WHERE user_id = ? "
                + "ORDER BY CASE day_of_week "
                + "WHEN 'MON' THEN 1 WHEN 'TUE' THEN 2 WHEN 'WED' THEN 3 "
                + "WHEN 'THU' THEN 4 WHEN 'FRI' THEN 5 WHEN 'SAT' THEN 6 ELSE 7 END, start_time ASC";
        List<AvailabilitySlot> slots = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    slots.add(mapRow(rs));
                }
            }
        }
        return slots;
    }

    public List<AvailabilitySlot> findAll() throws SQLException {
        String sql = "SELECT id, user_id, day_of_week, start_time, end_time, preferred_mode FROM availability";
        List<AvailabilitySlot> slots = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                slots.add(mapRow(rs));
            }
        }
        return slots;
    }

    public Optional<AvailabilitySlot> findById(int id) throws SQLException {
        String sql = "SELECT id, user_id, day_of_week, start_time, end_time, preferred_mode FROM availability WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public AvailabilitySlot create(int userId, String dayOfWeek, String startTime, String endTime, String preferredMode)
            throws SQLException, ConflictException {
        String sql = "INSERT INTO availability (user_id, day_of_week, start_time, end_time, preferred_mode) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, dayOfWeek);
            ps.setString(3, startTime);
            ps.setString(4, endTime);
            ps.setString(5, preferredMode);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return new AvailabilitySlot(keys.getInt(1), userId, dayOfWeek, startTime, endTime, preferredMode);
                }
                throw new SQLException("Failed to retrieve availability id.");
            }
        } catch (SQLException ex) {
            if (ex.getMessage() != null && ex.getMessage().toLowerCase().contains("unique")) {
                throw new ConflictException("This availability time slot is already added.");
            }
            throw ex;
        }
    }

    public boolean delete(int slotId, int userId) throws SQLException {
        String sql = "DELETE FROM availability WHERE id = ? AND user_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, slotId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    private AvailabilitySlot mapRow(ResultSet rs) throws SQLException {
        return new AvailabilitySlot(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("day_of_week"),
                rs.getString("start_time"),
                rs.getString("end_time"),
                rs.getString("preferred_mode")
        );
    }
}
