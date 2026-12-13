package com.skillbridge.dao;

import com.skillbridge.exception.AuthorizationException;
import com.skillbridge.exception.InsufficientCreditException;
import com.skillbridge.exception.InvalidSessionException;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.model.LearningSession;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC DAO for peer learning sessions and atomic dual-confirmation Skill Minutes transfers (Labs 4 & 11).
 */
public class SessionDao {

    private static final String SELECT_BASE =
            "SELECT s.id, s.request_id, s.learner_id, lrn.full_name AS learner_name, "
            + "s.mentor_id, men.full_name AS mentor_name, "
            + "s.skill_id, sk.name AS skill_name, sk.category AS skill_category, "
            + "s.scheduled_at, s.duration_minutes, s.mode, s.location_or_link, "
            + "s.status, s.learner_confirmed, s.mentor_confirmed, s.credit_settled, "
            + "s.created_at, s.completed_at, "
            + "CASE WHEN ? > 0 AND EXISTS ("
            + "    SELECT 1 FROM reviews r WHERE r.session_id = s.id AND r.reviewer_id = ?"
            + ") THEN 1 ELSE 0 END AS user_reviewed "
            + "FROM sessions s "
            + "JOIN users lrn ON lrn.id = s.learner_id "
            + "JOIN users men ON men.id = s.mentor_id "
            + "JOIN skills sk ON sk.id = s.skill_id ";

    public LearningSession createDirectSession(
            Integer requestId,
            int learnerId,
            int mentorId,
            int skillId,
            String scheduledAt,
            int durationMinutes,
            String mode,
            String locationOrLink
    ) throws SQLException {
        String sql = "INSERT INTO sessions "
                + "(request_id, learner_id, mentor_id, skill_id, scheduled_at, duration_minutes, mode, location_or_link, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'SCHEDULED')";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (requestId != null) {
                ps.setInt(1, requestId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setInt(2, learnerId);
            ps.setInt(3, mentorId);
            ps.setInt(4, skillId);
            ps.setString(5, scheduledAt);
            ps.setInt(6, durationMinutes);
            ps.setString(7, mode);
            ps.setString(8, locationOrLink != null ? locationOrLink.trim() : "");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getInt(1), learnerId).orElseThrow();
                }
                throw new SQLException("Failed to retrieve session id.");
            }
        }
    }

    public Optional<LearningSession> findById(int sessionId, int viewerUserId) throws SQLException {
        String sql = SELECT_BASE + "WHERE s.id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, viewerUserId);
            ps.setInt(2, viewerUserId);
            ps.setInt(3, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<LearningSession> findForUser(int userId, String statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_BASE);
        sql.append("WHERE (s.learner_id = ? OR s.mentor_id = ?) ");
        if (statusFilter != null && !statusFilter.isBlank() && !statusFilter.equalsIgnoreCase("ALL")) {
            sql.append("AND upper(s.status) = upper(?) ");
        }
        sql.append("ORDER BY s.id DESC");

        List<LearningSession> items = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            ps.setInt(4, userId);
            if (statusFilter != null && !statusFilter.isBlank() && !statusFilter.equalsIgnoreCase("ALL")) {
                ps.setString(5, statusFilter.trim());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        }
        return items;
    }

    public List<LearningSession> findAllCompleted() throws SQLException {
        String sql = SELECT_BASE + "WHERE s.status = 'COMPLETED' ORDER BY s.id DESC";
        List<LearningSession> items = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, 0);
            ps.setInt(2, 0);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        }
        return items;
    }

    public List<LearningSession> findScheduledSessions() throws SQLException {
        String sql = SELECT_BASE + "WHERE s.status = 'SCHEDULED' ORDER BY s.scheduled_at ASC";
        List<LearningSession> items = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, 0);
            ps.setInt(2, 0);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        }
        return items;
    }

    /**
     * Records participant completion confirmation. When both learner and mentor have confirmed,
     * executes the atomic 7-step Skill Minutes transfer inside a single JDBC transaction:
     * 1. Validate session
     * 2. Verify learner balance
     * 3. Debit learner
     * 4. Credit mentor
     * 5. Insert unique-key ledger entries for both users
     * 6. Mark session COMPLETED & credit_settled=1
     * 7. Commit (or rollback everything on failure)
     */
    public LearningSession confirmSessionAtomic(int sessionId, int actorUserId)
            throws SQLException, ResourceNotFoundException, AuthorizationException,
                   InvalidSessionException, InsufficientCreditException {
        try (Connection conn = DatabaseManager.getImmediateConnection()) {
            conn.setAutoCommit(false);
            try {
                LearningSession session = findByIdWithConn(conn, sessionId, actorUserId)
                        .orElseThrow(() -> new ResourceNotFoundException("Session not found."));

                boolean isLearner = session.getLearnerId() == actorUserId;
                boolean isMentor = session.getMentorId() == actorUserId;
                if (!isLearner && !isMentor) {
                    throw new AuthorizationException("Only the learner or mentor can confirm this session.");
                }

                if ("CANCELLED".equals(session.getStatus())) {
                    throw new InvalidSessionException("Cancelled sessions cannot be confirmed or earn credits.");
                }
                if ("COMPLETED".equals(session.getStatus()) || session.isCreditSettled()) {
                    throw new InvalidSessionException("This session is already completed and settled.");
                }
                if (isLearner && session.isLearnerConfirmed()) {
                    throw new InvalidSessionException("You have already confirmed completion for this session.");
                }
                if (isMentor && session.isMentorConfirmed()) {
                    throw new InvalidSessionException("You have already confirmed completion for this session.");
                }

                // Update actor's confirmation flag
                String confirmColumn = isLearner ? "learner_confirmed" : "mentor_confirmed";
                String updateConfirmSql = "UPDATE sessions SET " + confirmColumn + " = 1 WHERE id = ? AND status = 'SCHEDULED'";
                try (PreparedStatement ps = conn.prepareStatement(updateConfirmSql)) {
                    ps.setInt(1, sessionId);
                    if (ps.executeUpdate() != 1) {
                        throw new InvalidSessionException("Session state changed before confirmation.");
                    }
                }

                boolean bothConfirmed = (isLearner || session.isLearnerConfirmed())
                        && (isMentor || session.isMentorConfirmed());

                if (bothConfirmed) {
                    int duration = session.getDurationMinutes();
                    int learnerBalance = readWalletBalance(conn, session.getLearnerId());
                    if (learnerBalance < duration) {
                        throw new InsufficientCreditException(duration, learnerBalance);
                    }
                    int mentorBalance = readWalletBalance(conn, session.getMentorId());

                    int newLearnerBalance = learnerBalance - duration;
                    int newMentorBalance = mentorBalance + duration;
                    String now = Instant.now().toString();

                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE credit_wallets SET balance = ?, total_spent = total_spent + ?, updated_at = ? WHERE user_id = ?")) {
                        ps.setInt(1, newLearnerBalance);
                        ps.setInt(2, duration);
                        ps.setString(3, now);
                        ps.setInt(4, session.getLearnerId());
                        ps.executeUpdate();
                    }

                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE credit_wallets SET balance = ?, total_earned = total_earned + ?, updated_at = ? WHERE user_id = ?")) {
                        ps.setInt(1, newMentorBalance);
                        ps.setInt(2, duration);
                        ps.setString(3, now);
                        ps.setInt(4, session.getMentorId());
                        ps.executeUpdate();
                    }

                    insertTransaction(
                            conn,
                            session.getLearnerId(),
                            sessionId,
                            "SESSION_" + sessionId + "_SPEND_" + session.getLearnerId(),
                            "SPEND",
                            duration,
                            newLearnerBalance,
                            "Learned " + session.getSkillName() + " with " + session.getMentorName(),
                            now
                    );

                    insertTransaction(
                            conn,
                            session.getMentorId(),
                            sessionId,
                            "SESSION_" + sessionId + "_EARN_" + session.getMentorId(),
                            "EARN",
                            duration,
                            newMentorBalance,
                            "Taught " + session.getSkillName() + " to " + session.getLearnerName(),
                            now
                    );

                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE sessions SET status = 'COMPLETED', credit_settled = 1, completed_at = ? "
                            + "WHERE id = ? AND status = 'SCHEDULED' AND credit_settled = 0")) {
                        ps.setString(1, now);
                        ps.setInt(2, sessionId);
                        if (ps.executeUpdate() != 1) {
                            throw new InvalidSessionException("Duplicate credit settlement blocked.");
                        }
                    }
                }

                conn.commit();
                return findById(sessionId, actorUserId).orElseThrow();
            } catch (SQLException | ResourceNotFoundException | AuthorizationException
                     | InvalidSessionException | InsufficientCreditException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public LearningSession cancelSession(int sessionId, int actorUserId)
            throws SQLException, ResourceNotFoundException, AuthorizationException, InvalidSessionException {
        try (Connection conn = DatabaseManager.getImmediateConnection()) {
            conn.setAutoCommit(false);
            try {
                LearningSession session = findByIdWithConn(conn, sessionId, actorUserId)
                        .orElseThrow(() -> new ResourceNotFoundException("Session not found."));
                if (session.getLearnerId() != actorUserId && session.getMentorId() != actorUserId) {
                    throw new AuthorizationException("Only session participants can cancel this session.");
                }
                if (!"SCHEDULED".equals(session.getStatus())) {
                    throw new InvalidSessionException(
                            "Only SCHEDULED sessions can be cancelled (current: " + session.getStatus() + ").");
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE sessions SET status = 'CANCELLED' WHERE id = ? AND status = 'SCHEDULED' AND credit_settled = 0")) {
                    ps.setInt(1, sessionId);
                    if (ps.executeUpdate() != 1) {
                        throw new InvalidSessionException("Cannot cancel a settled or non-scheduled session.");
                    }
                }
                conn.commit();
                return findById(sessionId, actorUserId).orElseThrow();
            } catch (SQLException | ResourceNotFoundException | AuthorizationException | InvalidSessionException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private int readWalletBalance(Connection conn, int userId) throws SQLException, ResourceNotFoundException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT balance FROM credit_wallets WHERE user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ResourceNotFoundException("Wallet not found for user id " + userId);
                }
                return rs.getInt("balance");
            }
        }
    }

    private void insertTransaction(
            Connection conn,
            int userId,
            int sessionId,
            String eventKey,
            String txType,
            int amount,
            int balanceAfter,
            String description,
            String createdAt
    ) throws SQLException {
        String sql = "INSERT INTO credit_transactions "
                + "(user_id, session_id, event_key, tx_type, amount, balance_after, description, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, sessionId);
            ps.setString(3, eventKey);
            ps.setString(4, txType);
            ps.setInt(5, amount);
            ps.setInt(6, balanceAfter);
            ps.setString(7, description);
            ps.setString(8, createdAt);
            ps.executeUpdate();
        }
    }

    private Optional<LearningSession> findByIdWithConn(Connection conn, int sessionId, int viewerUserId)
            throws SQLException {
        String sql = SELECT_BASE + "WHERE s.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, viewerUserId);
            ps.setInt(2, viewerUserId);
            ps.setInt(3, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    private LearningSession mapRow(ResultSet rs) throws SQLException {
        LearningSession s = new LearningSession();
        s.setId(rs.getInt("id"));
        int reqId = rs.getInt("request_id");
        s.setRequestId(rs.wasNull() ? null : reqId);
        s.setLearnerId(rs.getInt("learner_id"));
        s.setLearnerName(rs.getString("learner_name"));
        s.setMentorId(rs.getInt("mentor_id"));
        s.setMentorName(rs.getString("mentor_name"));
        s.setSkillId(rs.getInt("skill_id"));
        s.setSkillName(rs.getString("skill_name"));
        s.setSkillCategory(rs.getString("skill_category"));
        s.setScheduledAt(rs.getString("scheduled_at"));
        s.setDurationMinutes(rs.getInt("duration_minutes"));
        s.setMode(rs.getString("mode"));
        s.setLocationOrLink(rs.getString("location_or_link"));
        s.setStatus(rs.getString("status"));
        s.setLearnerConfirmed(rs.getInt("learner_confirmed") == 1);
        s.setMentorConfirmed(rs.getInt("mentor_confirmed") == 1);
        s.setCreditSettled(rs.getInt("credit_settled") == 1);
        s.setUserReviewed(rs.getInt("user_reviewed") == 1);
        s.setCreatedAt(rs.getString("created_at"));
        s.setCompletedAt(rs.getString("completed_at"));
        return s;
    }
}
