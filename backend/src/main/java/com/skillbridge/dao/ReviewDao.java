package com.skillbridge.dao;

import com.skillbridge.exception.ConflictException;
import com.skillbridge.model.Review;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC DAO for post-session participant reviews (Lab 11).
 */
public class ReviewDao {

    public Review create(int sessionId, int reviewerId, int revieweeId, int rating, String comment)
            throws SQLException, ConflictException {
        String sql = "INSERT INTO reviews (session_id, reviewer_id, reviewee_id, rating, comment) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, sessionId);
            ps.setInt(2, reviewerId);
            ps.setInt(3, revieweeId);
            ps.setInt(4, rating);
            ps.setString(5, comment != null ? comment.trim() : "");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getInt(1));
                }
                throw new SQLException("Failed to retrieve review id.");
            }
        } catch (SQLException ex) {
            if (ex.getMessage() != null && ex.getMessage().toLowerCase().contains("unique")) {
                throw new ConflictException("You have already submitted a review for this session.");
            }
            throw ex;
        }
    }

    public List<Review> findByRevieweeId(int revieweeId) throws SQLException {
        String sql = "SELECT r.id, r.session_id, r.reviewer_id, u.full_name AS reviewer_name, "
                + "r.reviewee_id, r.rating, r.comment, r.created_at "
                + "FROM reviews r JOIN users u ON u.id = r.reviewer_id "
                + "WHERE r.reviewee_id = ? ORDER BY r.id DESC";
        List<Review> reviews = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, revieweeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    reviews.add(mapRow(rs));
                }
            }
        }
        return reviews;
    }

    public List<Review> findAll() throws SQLException {
        String sql = "SELECT r.id, r.session_id, r.reviewer_id, u.full_name AS reviewer_name, "
                + "r.reviewee_id, r.rating, r.comment, r.created_at "
                + "FROM reviews r JOIN users u ON u.id = r.reviewer_id ORDER BY r.id DESC";
        List<Review> reviews = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                reviews.add(mapRow(rs));
            }
        }
        return reviews;
    }

    private Review findById(int reviewId) throws SQLException {
        String sql = "SELECT r.id, r.session_id, r.reviewer_id, u.full_name AS reviewer_name, "
                + "r.reviewee_id, r.rating, r.comment, r.created_at "
                + "FROM reviews r JOIN users u ON u.id = r.reviewer_id WHERE r.id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reviewId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                throw new SQLException("Inserted review not found.");
            }
        }
    }

    private Review mapRow(ResultSet rs) throws SQLException {
        Review r = new Review();
        r.setId(rs.getInt("id"));
        r.setSessionId(rs.getInt("session_id"));
        r.setReviewerId(rs.getInt("reviewer_id"));
        r.setReviewerName(rs.getString("reviewer_name"));
        r.setRevieweeId(rs.getInt("reviewee_id"));
        r.setRating(rs.getInt("rating"));
        r.setComment(rs.getString("comment"));
        r.setCreatedAt(rs.getString("created_at"));
        return r;
    }
}
