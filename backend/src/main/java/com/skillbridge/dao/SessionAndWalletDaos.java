package com.skillbridge.dao;

import com.skillbridge.exception.SkillBridgeException.AuthorizationException;
import com.skillbridge.exception.SkillBridgeException.ConflictException;
import com.skillbridge.exception.SkillBridgeException.InsufficientCreditException;
import com.skillbridge.exception.SkillBridgeException.InvalidSessionException;
import com.skillbridge.exception.SkillBridgeException.ResourceNotFoundException;
import com.skillbridge.model.DomainModels.CreditTransaction;
import com.skillbridge.model.DomainModels.CreditWallet;
import com.skillbridge.model.DomainModels.LearningSession;
import com.skillbridge.model.DomainModels.MatchRequest;
import com.skillbridge.model.DomainModels.Review;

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
 * JDBC DAOs for learning requests, sessions, atomic Skill Minutes transfers, wallets, and reviews (Lab 11).
 */
public final class SessionAndWalletDaos {

    private SessionAndWalletDaos() { }

    public static class MatchRequestDao {
        private static final String SELECT_BASE =
                "SELECT mr.id, mr.requester_id, req.full_name AS requester_name, req.usn AS requester_usn, "
                + "mr.mentor_id, men.full_name AS mentor_name, men.usn AS mentor_usn, "
                + "mr.skill_id, s.name AS skill_name, s.category AS skill_category, "
                + "mr.proposed_time, mr.duration_minutes, mr.mode, mr.note, mr.status, "
                + "mr.created_at, mr.updated_at FROM match_requests mr "
                + "JOIN users req ON req.id = mr.requester_id "
                + "JOIN users men ON men.id = mr.mentor_id "
                + "JOIN skills s ON s.id = mr.skill_id ";

        public MatchRequest create(int requesterId, int mentorId, int skillId, String proposedTime,
                                   int durationMinutes, String mode, String note) throws SQLException {
            String sql = "INSERT INTO match_requests (requester_id, mentor_id, skill_id, proposed_time, duration_minutes, mode, note, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING')";
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, requesterId);
                ps.setInt(2, mentorId);
                ps.setInt(3, skillId);
                ps.setString(4, proposedTime);
                ps.setInt(5, durationMinutes);
                ps.setString(6, mode);
                ps.setString(7, note != null ? note.trim() : "");
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) return findById(keys.getInt(1)).orElseThrow();
                    throw new SQLException("Failed to retrieve match request id.");
                }
            }
        }

        public Optional<MatchRequest> findById(int id) throws SQLException {
            try (Connection conn = DatabaseManager.getConnection()) {
                return findByIdWithConn(conn, id);
            }
        }

        public List<MatchRequest> findForUser(int userId, String typeFilter) throws SQLException {
            StringBuilder sql = new StringBuilder(SELECT_BASE);
            boolean incoming = "incoming".equalsIgnoreCase(typeFilter);
            boolean outgoing = "outgoing".equalsIgnoreCase(typeFilter);
            if (incoming) sql.append("WHERE mr.mentor_id = ? ");
            else if (outgoing) sql.append("WHERE mr.requester_id = ? ");
            else sql.append("WHERE (mr.requester_id = ? OR mr.mentor_id = ?) ");
            sql.append("ORDER BY mr.id DESC");

            List<MatchRequest> items = new ArrayList<>();
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                ps.setInt(1, userId);
                if (!incoming && !outgoing) ps.setInt(2, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) items.add(mapRow(rs));
                }
            }
            return items;
        }

        public LearningSession acceptRequestAndCreateSession(int requestId, String scheduledAtOverride, String locationOrLink)
                throws SQLException, ResourceNotFoundException, ConflictException {
            try (Connection conn = DatabaseManager.getImmediateConnection()) {
                conn.setAutoCommit(false);
                try {
                    MatchRequest req = findByIdWithConn(conn, requestId)
                            .orElseThrow(() -> new ResourceNotFoundException("Learning request not found."));
                    if (!"PENDING".equals(req.getStatus())) {
                        throw new ConflictException("Only PENDING requests can be accepted (current: " + req.getStatus() + ").");
                    }
                    String now = Instant.now().toString();
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE match_requests SET status = 'ACCEPTED', updated_at = ? WHERE id = ? AND status = 'PENDING'")) {
                        ps.setString(1, now);
                        ps.setInt(2, requestId);
                        if (ps.executeUpdate() != 1) throw new ConflictException("Request status changed before acceptance.");
                    }

                    String scheduledAt = (scheduledAtOverride != null && !scheduledAtOverride.isBlank())
                            ? scheduledAtOverride.trim() : req.getProposedTime();
                    String defaultLoc = "ONLINE".equals(req.getMode())
                            ? "Campus Meet / Video Link shared in session" : "Campus Library / Innovation Lab";
                    String effectiveLoc = (locationOrLink != null && !locationOrLink.isBlank()) ? locationOrLink.trim() : defaultLoc;

                    int sessionId;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO sessions (request_id, learner_id, mentor_id, skill_id, scheduled_at, duration_minutes, mode, location_or_link, status) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'SCHEDULED')", Statement.RETURN_GENERATED_KEYS)) {
                        ps.setInt(1, req.getId());
                        ps.setInt(2, req.getRequesterId());
                        ps.setInt(3, req.getMentorId());
                        ps.setInt(4, req.getSkillId());
                        ps.setString(5, scheduledAt);
                        ps.setInt(6, req.getDurationMinutes());
                        ps.setString(7, req.getMode());
                        ps.setString(8, effectiveLoc);
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("Failed to retrieve created session id.");
                            sessionId = keys.getInt(1);
                        }
                    }
                    conn.commit();
                    return new SessionDao().findById(sessionId, req.getMentorId()).orElseThrow();
                } catch (SQLException | ResourceNotFoundException | ConflictException ex) {
                    conn.rollback();
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }
            }
        }

        public MatchRequest updateStatus(int requestId, String expectedCurrentStatus, String newStatus)
                throws SQLException, ResourceNotFoundException, ConflictException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "UPDATE match_requests SET status = ?, updated_at = ? WHERE id = ? AND status = ?")) {
                ps.setString(1, newStatus);
                ps.setString(2, Instant.now().toString());
                ps.setInt(3, requestId);
                ps.setString(4, expectedCurrentStatus);
                if (ps.executeUpdate() == 0) {
                    MatchRequest existing = findById(requestId)
                            .orElseThrow(() -> new ResourceNotFoundException("Learning request not found."));
                    throw new ConflictException("Cannot change request from " + existing.getStatus() + " to " + newStatus + ".");
                }
            }
            return findById(requestId).orElseThrow();
        }

        private Optional<MatchRequest> findByIdWithConn(Connection conn, int id) throws SQLException {
            try (PreparedStatement ps = conn.prepareStatement(SELECT_BASE + "WHERE mr.id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        }

        private MatchRequest mapRow(ResultSet rs) throws SQLException {
            MatchRequest mr = new MatchRequest();
            mr.setId(rs.getInt("id"));
            mr.setRequesterId(rs.getInt("requester_id"));
            mr.setRequesterName(rs.getString("requester_name"));
            mr.setRequesterUsn(rs.getString("requester_usn"));
            mr.setMentorId(rs.getInt("mentor_id"));
            mr.setMentorName(rs.getString("mentor_name"));
            mr.setMentorUsn(rs.getString("mentor_usn"));
            mr.setSkillId(rs.getInt("skill_id"));
            mr.setSkillName(rs.getString("skill_name"));
            mr.setSkillCategory(rs.getString("skill_category"));
            mr.setProposedTime(rs.getString("proposed_time"));
            mr.setDurationMinutes(rs.getInt("duration_minutes"));
            mr.setMode(rs.getString("mode"));
            mr.setNote(rs.getString("note"));
            mr.setStatus(rs.getString("status"));
            mr.setCreatedAt(rs.getString("created_at"));
            mr.setUpdatedAt(rs.getString("updated_at"));
            return mr;
        }
    }

    public static class SessionDao {
        private static final String SELECT_BASE =
                "SELECT s.id, s.request_id, s.learner_id, lrn.full_name AS learner_name, "
                + "s.mentor_id, men.full_name AS mentor_name, "
                + "s.skill_id, sk.name AS skill_name, sk.category AS skill_category, "
                + "s.scheduled_at, s.duration_minutes, s.mode, s.location_or_link, "
                + "s.status, s.learner_confirmed, s.mentor_confirmed, s.credit_settled, "
                + "s.created_at, s.completed_at, "
                + "CASE WHEN ? > 0 AND EXISTS (SELECT 1 FROM reviews r WHERE r.session_id = s.id AND r.reviewer_id = ?) "
                + "THEN 1 ELSE 0 END AS user_reviewed "
                + "FROM sessions s JOIN users lrn ON lrn.id = s.learner_id "
                + "JOIN users men ON men.id = s.mentor_id JOIN skills sk ON sk.id = s.skill_id ";

        public LearningSession createDirectSession(Integer requestId, int learnerId, int mentorId, int skillId,
                                                   String scheduledAt, int durationMinutes, String mode, String locationOrLink)
                throws SQLException {
            String sql = "INSERT INTO sessions (request_id, learner_id, mentor_id, skill_id, scheduled_at, duration_minutes, mode, location_or_link, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'SCHEDULED')";
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                if (requestId != null) ps.setInt(1, requestId); else ps.setNull(1, Types.INTEGER);
                ps.setInt(2, learnerId);
                ps.setInt(3, mentorId);
                ps.setInt(4, skillId);
                ps.setString(5, scheduledAt);
                ps.setInt(6, durationMinutes);
                ps.setString(7, mode);
                ps.setString(8, locationOrLink != null ? locationOrLink.trim() : "");
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) return findById(keys.getInt(1), learnerId).orElseThrow();
                    throw new SQLException("Failed to retrieve session id.");
                }
            }
        }

        public Optional<LearningSession> findById(int sessionId, int viewerUserId) throws SQLException {
            try (Connection conn = DatabaseManager.getConnection()) {
                return findByIdWithConn(conn, sessionId, viewerUserId);
            }
        }

        public List<LearningSession> findForUser(int userId, String statusFilter) throws SQLException {
            boolean hasFilter = statusFilter != null && !statusFilter.isBlank() && !statusFilter.equalsIgnoreCase("ALL");
            String sql = SELECT_BASE + "WHERE (s.learner_id = ? OR s.mentor_id = ?) "
                    + (hasFilter ? "AND upper(s.status) = upper(?) " : "") + "ORDER BY s.id DESC";
            List<LearningSession> items = new ArrayList<>();
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, userId);
                ps.setInt(3, userId);
                ps.setInt(4, userId);
                if (hasFilter) ps.setString(5, statusFilter.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) items.add(mapRow(rs));
                }
            }
            return items;
        }

        public List<LearningSession> findByStatus(String status) throws SQLException {
            List<LearningSession> items = new ArrayList<>();
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(SELECT_BASE + "WHERE s.status = ? ORDER BY s.id DESC")) {
                ps.setInt(1, 0);
                ps.setInt(2, 0);
                ps.setString(3, status);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) items.add(mapRow(rs));
                }
            }
            return items;
        }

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
                    if ((isLearner && session.isLearnerConfirmed()) || (isMentor && session.isMentorConfirmed())) {
                        throw new InvalidSessionException("You have already confirmed completion for this session.");
                    }

                    String col = isLearner ? "learner_confirmed" : "mentor_confirmed";
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE sessions SET " + col + " = 1 WHERE id = ? AND status = 'SCHEDULED'")) {
                        ps.setInt(1, sessionId);
                        if (ps.executeUpdate() != 1) throw new InvalidSessionException("Session state changed before confirmation.");
                    }

                    boolean bothConfirmed = (isLearner || session.isLearnerConfirmed())
                            && (isMentor || session.isMentorConfirmed());
                    if (bothConfirmed) {
                        int duration = session.getDurationMinutes();
                        int learnerBal = readWalletBalance(conn, session.getLearnerId());
                        if (learnerBal < duration) throw new InsufficientCreditException(duration, learnerBal);
                        int mentorBal = readWalletBalance(conn, session.getMentorId());

                        int newLearnerBal = learnerBal - duration;
                        int newMentorBal = mentorBal + duration;
                        String now = Instant.now().toString();

                        updateWallet(conn, session.getLearnerId(), newLearnerBal, 0, duration, now);
                        updateWallet(conn, session.getMentorId(), newMentorBal, duration, 0, now);

                        insertTx(conn, session.getLearnerId(), sessionId, "SESSION_" + sessionId + "_SPEND_" + session.getLearnerId(),
                                "SPEND", duration, newLearnerBal, "Learned " + session.getSkillName() + " with " + session.getMentorName(), now);
                        insertTx(conn, session.getMentorId(), sessionId, "SESSION_" + sessionId + "_EARN_" + session.getMentorId(),
                                "EARN", duration, newMentorBal, "Taught " + session.getSkillName() + " to " + session.getLearnerName(), now);

                        try (PreparedStatement ps = conn.prepareStatement(
                                "UPDATE sessions SET status = 'COMPLETED', credit_settled = 1, completed_at = ? "
                                + "WHERE id = ? AND status = 'SCHEDULED' AND credit_settled = 0")) {
                            ps.setString(1, now);
                            ps.setInt(2, sessionId);
                            if (ps.executeUpdate() != 1) throw new InvalidSessionException("Duplicate credit settlement blocked.");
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
                        throw new InvalidSessionException("Only SCHEDULED sessions can be cancelled (current: " + session.getStatus() + ").");
                    }
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE sessions SET status = 'CANCELLED' WHERE id = ? AND status = 'SCHEDULED' AND credit_settled = 0")) {
                        ps.setInt(1, sessionId);
                        if (ps.executeUpdate() != 1) throw new InvalidSessionException("Cannot cancel a settled or non-scheduled session.");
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
                    if (!rs.next()) throw new ResourceNotFoundException("Wallet not found for user id " + userId);
                    return rs.getInt("balance");
                }
            }
        }

        private void updateWallet(Connection conn, int userId, int newBalance, int addEarned, int addSpent, String now)
                throws SQLException {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE credit_wallets SET balance = ?, total_earned = total_earned + ?, total_spent = total_spent + ?, updated_at = ? WHERE user_id = ?")) {
                ps.setInt(1, newBalance);
                ps.setInt(2, addEarned);
                ps.setInt(3, addSpent);
                ps.setString(4, now);
                ps.setInt(5, userId);
                ps.executeUpdate();
            }
        }

        private void insertTx(Connection conn, int userId, int sessionId, String eventKey, String txType,
                              int amount, int balanceAfter, String desc, String createdAt) throws SQLException {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO credit_transactions (user_id, session_id, event_key, tx_type, amount, balance_after, description, created_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setInt(1, userId);
                ps.setInt(2, sessionId);
                ps.setString(3, eventKey);
                ps.setString(4, txType);
                ps.setInt(5, amount);
                ps.setInt(6, balanceAfter);
                ps.setString(7, desc);
                ps.setString(8, createdAt);
                ps.executeUpdate();
            }
        }

        private Optional<LearningSession> findByIdWithConn(Connection conn, int sessionId, int viewerUserId) throws SQLException {
            try (PreparedStatement ps = conn.prepareStatement(SELECT_BASE + "WHERE s.id = ?")) {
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

    public static class WalletDao {
        public CreditWallet getWalletWithHistory(int userId) throws SQLException, ResourceNotFoundException {
            CreditWallet wallet = null;
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "SELECT user_id, balance, total_earned, total_spent, updated_at FROM credit_wallets WHERE user_id = ?")) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        wallet = new CreditWallet(rs.getInt("user_id"), rs.getInt("balance"),
                                rs.getInt("total_earned"), rs.getInt("total_spent"), rs.getString("updated_at"));
                    }
                }
            }
            if (wallet == null) throw new ResourceNotFoundException("Skill Wallet not found for user id " + userId);
            wallet.setTransactions(getTransactionsForUser(userId));
            return wallet;
        }

        public List<CreditTransaction> getTransactionsForUser(int userId) throws SQLException {
            List<CreditTransaction> items = new ArrayList<>();
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "SELECT id, user_id, session_id, event_key, tx_type, amount, balance_after, description, created_at "
                         + "FROM credit_transactions WHERE user_id = ? ORDER BY id DESC")) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        CreditTransaction tx = new CreditTransaction();
                        tx.setId(rs.getInt("id"));
                        tx.setUserId(rs.getInt("user_id"));
                        int sessionId = rs.getInt("session_id");
                        tx.setSessionId(rs.wasNull() ? null : sessionId);
                        tx.setEventKey(rs.getString("event_key"));
                        tx.setTxType(rs.getString("tx_type"));
                        tx.setAmount(rs.getInt("amount"));
                        tx.setBalanceAfter(rs.getInt("balance_after"));
                        tx.setDescription(rs.getString("description"));
                        tx.setCreatedAt(rs.getString("created_at"));
                        items.add(tx);
                    }
                }
            }
            return items;
        }
    }

    public static class ReviewDao {
        public Review create(int sessionId, int reviewerId, int revieweeId, int rating, String comment)
                throws SQLException, ConflictException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "INSERT INTO reviews (session_id, reviewer_id, reviewee_id, rating, comment) VALUES (?, ?, ?, ?, ?)",
                         Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, sessionId);
                ps.setInt(2, reviewerId);
                ps.setInt(3, revieweeId);
                ps.setInt(4, rating);
                ps.setString(5, comment != null ? comment.trim() : "");
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) return findById(keys.getInt(1));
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
            List<Review> reviews = new ArrayList<>();
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "SELECT r.id, r.session_id, r.reviewer_id, u.full_name AS reviewer_name, "
                         + "r.reviewee_id, r.rating, r.comment, r.created_at FROM reviews r "
                         + "JOIN users u ON u.id = r.reviewer_id WHERE r.reviewee_id = ? ORDER BY r.id DESC")) {
                ps.setInt(1, revieweeId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) reviews.add(mapRow(rs));
                }
            }
            return reviews;
        }

        private Review findById(int reviewId) throws SQLException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "SELECT r.id, r.session_id, r.reviewer_id, u.full_name AS reviewer_name, "
                         + "r.reviewee_id, r.rating, r.comment, r.created_at FROM reviews r "
                         + "JOIN users u ON u.id = r.reviewer_id WHERE r.id = ?")) {
                ps.setInt(1, reviewId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return mapRow(rs);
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
}
