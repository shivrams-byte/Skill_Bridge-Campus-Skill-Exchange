package com.skillbridge.dao;

import com.skillbridge.exception.ConflictException;
import com.skillbridge.model.Skill;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC DAO for the canonical skills catalog (Lab 11).
 */
public class SkillDao {

    public List<Skill> findAll(String categoryFilter, String searchQuery) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT id, name, category, description FROM skills WHERE 1=1");
        List<String> params = new ArrayList<>();
        if (categoryFilter != null && !categoryFilter.isBlank() && !categoryFilter.equalsIgnoreCase("All")) {
            sql.append(" AND lower(category) = lower(?)");
            params.add(categoryFilter.trim());
        }
        if (searchQuery != null && !searchQuery.isBlank()) {
            sql.append(" AND (lower(name) LIKE lower(?) OR lower(description) LIKE lower(?))");
            String pattern = "%" + searchQuery.trim() + "%";
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY category ASC, name ASC");

        List<Skill> result = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Skill(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("category"),
                            rs.getString("description")
                    ));
                }
            }
        }
        return result;
    }

    public Optional<Skill> findById(int skillId) throws SQLException {
        String sql = "SELECT id, name, category, description FROM skills WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, skillId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Skill(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("category"),
                            rs.getString("description")
                    ));
                }
                return Optional.empty();
            }
        }
    }

    public Optional<Skill> findByName(String name) throws SQLException {
        String sql = "SELECT id, name, category, description FROM skills WHERE lower(name) = lower(?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Skill(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("category"),
                            rs.getString("description")
                    ));
                }
                return Optional.empty();
            }
        }
    }

    public Skill create(String name, String category, String description) throws SQLException, ConflictException {
        if (findByName(name).isPresent()) {
            throw new ConflictException("Skill '" + name + "' already exists in the catalog.");
        }
        String sql = "INSERT INTO skills (name, category, description) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name.trim());
            ps.setString(2, category);
            ps.setString(3, description != null ? description.trim() : "");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return new Skill(keys.getInt(1), name.trim(), category, description != null ? description.trim() : "");
                }
                throw new SQLException("Failed to retrieve generated skill id.");
            }
        }
    }
}
