package com.skillbridge.dao;

import com.skillbridge.exception.ConflictException;
import com.skillbridge.model.StudentUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for student accounts and starter wallets (Java Lab 11).
 */
public class UserDao {
    public static final int STARTER_SKILL_MINUTES = 60;

    private static final String USER_SELECT =
            "SELECT u.id, u.full_name, u.email, u.usn, u.department, u.semester, u.bio, "
            + "u.password_hash, u.created_at, "
            + "COALESCE((SELECT ROUND(AVG(r.rating), 2) FROM reviews r WHERE r.reviewee_id = u.id), 0.0) AS avg_rating, "
            + "COALESCE((SELECT COUNT(*) FROM reviews r WHERE r.reviewee_id = u.id), 0) AS review_count, "
            + "COALESCE((SELECT COUNT(*) FROM sessions s WHERE s.mentor_id = u.id AND s.status = 'COMPLETED'), 0) AS completed_count "
            + "FROM users u ";

    /**
     * Inserts a new student and atomically creates their 60-minute starter wallet and transaction.
     */
    public StudentUser createStudentWithStarterWallet(StudentUser user) throws SQLException, ConflictException {
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (existsByEmail(conn, user.getEmail())) {
                    throw new ConflictException("An account with this email already exists.");
                }
                if (user.getUsn() != null && existsByUsn(conn, user.getUsn())) {
                    throw new ConflictException("An account with this USN already exists.");
                }

                String insertUserSql =
                        "INSERT INTO users (full_name, email, usn, department, semester, bio, password_hash) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)";
                int userId;
                try (PreparedStatement ps = conn.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, user.getFullName());
                    ps.setString(2, user.getEmail());
                    if (user.getUsn() != null && !user.getUsn().isBlank()) {
                        ps.setString(3, user.getUsn());
                    } else {
                        ps.setNull(3, Types.VARCHAR);
                    }
                    ps.setString(4, user.getDepartment());
                    ps.setInt(5, user.getSemester());
                    ps.setString(6, user.getBio() != null ? user.getBio() : "");
                    ps.setString(7, user.getPasswordHash());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to retrieve generated user id.");
                        }
                        userId = keys.getInt(1);
                    }
                }

                String insertWalletSql =
                        "INSERT INTO credit_wallets (user_id, balance, total_earned, total_spent) VALUES (?, ?, 0, 0)";
                try (PreparedStatement ps = conn.prepareStatement(insertWalletSql)) {
                    ps.setInt(1, userId);
                    ps.setInt(2, STARTER_SKILL_MINUTES);
                    ps.executeUpdate();
                }

                String insertBonusTxSql =
                        "INSERT INTO credit_transactions (user_id, session_id, event_key, tx_type, amount, balance_after, description) "
                        + "VALUES (?, NULL, ?, 'STARTER_BONUS', ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertBonusTxSql)) {
                    ps.setInt(1, userId);
                    ps.setString(2, "STARTER_BONUS_USER_" + userId);
                    ps.setInt(3, STARTER_SKILL_MINUTES);
                    ps.setInt(4, STARTER_SKILL_MINUTES);
                    ps.setString(5, "Welcome starter grant of 60 Skill Minutes");
                    ps.executeUpdate();
                }

                conn.commit();
                return findById(userId).orElseThrow();
            } catch (SQLException | ConflictException ex) {
                conn.rollback();
                if (ex instanceof SQLException sqlEx && sqlEx.getMessage() != null
                        && sqlEx.getMessage().toLowerCase().contains("unique")) {
                    throw new ConflictException("Email or USN is already registered.");
                }
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public Optional<StudentUser> findById(int userId) throws SQLException {
        String sql = USER_SELECT + "WHERE u.id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<StudentUser> findByEmail(String email) throws SQLException {
        String sql = USER_SELECT + "WHERE lower(u.email) = lower(?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<StudentUser> findAll() throws SQLException {
        String sql = USER_SELECT + "ORDER BY u.id ASC";
        List<StudentUser> users = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(mapRow(rs));
            }
        }
        return users;
    }

    public StudentUser updateProfile(int userId, String fullName, String usn, String department, int semester, String bio)
            throws SQLException, ConflictException {
        try (Connection conn = DatabaseManager.getConnection()) {
            if (usn != null && existsByUsnExcludingUser(conn, usn, userId)) {
                throw new ConflictException("Another student is already registered with USN " + usn);
            }
            String sql = "UPDATE users SET full_name = ?, usn = ?, department = ?, semester = ?, bio = ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, fullName);
                if (usn != null && !usn.isBlank()) {
                    ps.setString(2, usn);
                } else {
                    ps.setNull(2, Types.VARCHAR);
                }
                ps.setString(3, department);
                ps.setInt(4, semester);
                ps.setString(5, bio != null ? bio : "");
                ps.setInt(6, userId);
                ps.executeUpdate();
            }
        }
        return findById(userId).orElseThrow();
    }

    public int countUsers() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private boolean existsByEmail(Connection conn, String email) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM users WHERE lower(email) = lower(?)")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean existsByUsn(Connection conn, String usn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM users WHERE lower(usn) = lower(?)")) {
            ps.setString(1, usn);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean existsByUsnExcludingUser(Connection conn, String usn, int excludedUserId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM users WHERE lower(usn) = lower(?) AND id != ?")) {
            ps.setString(1, usn);
            ps.setInt(2, excludedUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private StudentUser mapRow(ResultSet rs) throws SQLException {
        StudentUser user = new StudentUser(
                rs.getInt("id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("usn"),
                rs.getString("department"),
                rs.getInt("semester"),
                rs.getString("bio"),
                rs.getString("password_hash"),
                rs.getString("created_at")
        );
        user.setAverageRating(rs.getDouble("avg_rating"));
        user.setReviewCount(rs.getInt("review_count"));
        user.setCompletedSessionsCount(rs.getInt("completed_count"));
        return user;
    }
}
