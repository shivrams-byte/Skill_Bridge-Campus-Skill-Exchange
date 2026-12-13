package com.skillbridge.dao;

import com.skillbridge.exception.InvalidSkillException;
import com.skillbridge.model.UserSkill;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC DAO for student TEACH and LEARN skill listings (Lab 11).
 */
public class UserSkillDao {

    private static final String SELECT_BASE =
            "SELECT us.id, us.user_id, us.skill_id, s.name AS skill_name, s.category AS skill_category, "
            + "us.direction, us.proficiency, us.experience_notes, us.created_at "
            + "FROM user_skills us "
            + "JOIN skills s ON s.id = us.skill_id ";

    public List<UserSkill> findByUserId(int userId) throws SQLException {
        String sql = SELECT_BASE + "WHERE us.user_id = ? ORDER BY us.direction ASC, s.name ASC";
        List<UserSkill> items = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        }
        return items;
    }

    public List<UserSkill> findAllTeachListings() throws SQLException {
        String sql = SELECT_BASE + "WHERE us.direction = 'TEACH' ORDER BY us.user_id ASC, s.name ASC";
        List<UserSkill> items = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(mapRow(rs));
            }
        }
        return items;
    }

    public Optional<UserSkill> findById(int id) throws SQLException {
        String sql = SELECT_BASE + "WHERE us.id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public boolean existsForUser(int userId, int skillId, String direction) throws SQLException {
        String sql = "SELECT 1 FROM user_skills WHERE user_id = ? AND skill_id = ? AND direction = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, skillId);
            ps.setString(3, direction);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public UserSkill create(int userId, int skillId, String direction, String proficiency, String experienceNotes)
            throws SQLException, InvalidSkillException {
        if (existsForUser(userId, skillId, direction)) {
            throw new InvalidSkillException(
                    "Duplicate skill listing: you already listed this skill under " + direction + ".", 409);
        }
        String sql = "INSERT INTO user_skills (user_id, skill_id, direction, proficiency, experience_notes) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setInt(2, skillId);
            ps.setString(3, direction);
            ps.setString(4, proficiency);
            ps.setString(5, experienceNotes != null ? experienceNotes.trim() : "");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getInt(1)).orElseThrow();
                }
                throw new SQLException("Failed to retrieve user_skill id.");
            }
        }
    }

    public UserSkill update(int id, String proficiency, String experienceNotes) throws SQLException {
        String sql = "UPDATE user_skills SET proficiency = ?, experience_notes = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, proficiency);
            ps.setString(2, experienceNotes != null ? experienceNotes.trim() : "");
            ps.setInt(3, id);
            ps.executeUpdate();
        }
        return findById(id).orElseThrow();
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM user_skills WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private UserSkill mapRow(ResultSet rs) throws SQLException {
        UserSkill item = new UserSkill();
        item.setId(rs.getInt("id"));
        item.setUserId(rs.getInt("user_id"));
        item.setSkillId(rs.getInt("skill_id"));
        item.setSkillName(rs.getString("skill_name"));
        item.setSkillCategory(rs.getString("skill_category"));
        item.setDirection(rs.getString("direction"));
        item.setProficiency(rs.getString("proficiency"));
        item.setExperienceNotes(rs.getString("experience_notes"));
        item.setCreatedAt(rs.getString("created_at"));
        return item;
    }
}
