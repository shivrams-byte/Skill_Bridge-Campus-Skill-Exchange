package com.skillbridge.dao;

import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.model.LearningSession;
import com.skillbridge.model.MatchRequest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC DAO for peer learning requests and atomic request acceptance -> session creation (Lab 11).
 */
public class MatchRequestDao {

    private static final String SELECT_BASE =
            "SELECT mr.id, mr.requester_id, req.full_name AS requester_name, req.usn AS requester_usn, "
            + "mr.mentor_id, men.full_name AS mentor_name, men.usn AS mentor_usn, "
            + "mr.skill_id, s.name AS skill_name, s.category AS skill_category, "
            + "mr.proposed_time, mr.duration_minutes, mr.mode, mr.note, mr.status, "
            + "mr.created_at, mr.updated_at "
            + "FROM match_requests mr "
            + "JOIN users req ON req.id = mr.requester_id "
            + "JOIN users men ON men.id = mr.mentor_id "
            + "JOIN skills s ON s.id = mr.skill_id ";

    public MatchRequest create(
            int requesterId,
            int mentorId,
            int skillId,
            String proposedTime,
            int durationMinutes,
            String mode,
            String note
    ) throws SQLException {
        String sql = "INSERT INTO match_requests "
                + "(requester_id, mentor_id, skill_id, proposed_time, duration_minutes, mode, note, status) "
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
                if (keys.next()) {
                    return findById(keys.getInt(1)).orElseThrow();
                }
                throw new SQLException("Failed to retrieve match request id.");
            }
        }
    }

    public Optional<MatchRequest> findById(int id) throws SQLException {
        String sql = SELECT_BASE + "WHERE mr.id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<MatchRequest> findForUser(int userId, String typeFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_BASE);
        if ("incoming".equalsIgnoreCase(typeFilter)) {
            sql.append("WHERE mr.mentor_id = ? ");
        } else if ("outgoing".equalsIgnoreCase(typeFilter)) {
            sql.append("WHERE mr.requester_id = ? ");
        } else {
            sql.append("WHERE (mr.requester_id = ? OR mr.mentor_id = ?) ");
        }
        sql.append("ORDER BY mr.id DESC");

        List<MatchRequest> items = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setInt(1, userId);
            if (!"incoming".equalsIgnoreCase(typeFilter) && !"outgoing".equalsIgnoreCase(typeFilter)) {
                ps.setInt(2, userId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        }
        return items;
    }

    /**
     * Atomically marks a PENDING request ACCEPTED and creates a SCHEDULED LearningSession.
     */
    public LearningSession acceptRequestAndCreateSession(
            int requestId,
            String scheduledAtOverride,
            String locationOrLink
    ) throws SQLException, ResourceNotFoundException, ConflictException {
        try (Connection conn = DatabaseManager.getImmediateConnection()) {
            conn.setAutoCommit(false);
            try {
                MatchRequest req = findByIdWithConn(conn, requestId)
                        .orElseThrow(() -> new ResourceNotFoundException("Learning request not found."));
                if (!"PENDING".equals(req.getStatus())) {
                    throw new ConflictException("Only PENDING requests can be accepted (current: " + req.getStatus() + ").");
                }

                String now = Instant.now().toString();
                String updateReqSql = "UPDATE match_requests SET status = 'ACCEPTED', updated_at = ? "
                        + "WHERE id = ? AND status = 'PENDING'";
                try (PreparedStatement ps = conn.prepareStatement(updateReqSql)) {
                    ps.setString(1, now);
                    ps.setInt(2, requestId);
                    if (ps.executeUpdate() != 1) {
                        throw new ConflictException("Request could not be accepted because its status changed.");
                    }
                }

                String scheduledAt = (scheduledAtOverride != null && !scheduledAtOverride.isBlank())
                        ? scheduledAtOverride.trim()
                        : req.getProposedTime();
                String defaultLocation = "ONLINE".equals(req.getMode())
                        ? "Campus Meet / Video Link shared in session"
                        : "DSCE Campus Library / Innovation Lab";
                String effectiveLocation = (locationOrLink != null && !locationOrLink.isBlank())
                        ? locationOrLink.trim()
                        : defaultLocation;

                String insertSessionSql = "INSERT INTO sessions "
                        + "(request_id, learner_id, mentor_id, skill_id, scheduled_at, duration_minutes, mode, location_or_link, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'SCHEDULED')";
                int sessionId;
                try (PreparedStatement ps = conn.prepareStatement(insertSessionSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, req.getId());
                    ps.setInt(2, req.getRequesterId());
                    ps.setInt(3, req.getMentorId());
                    ps.setInt(4, req.getSkillId());
                    ps.setString(5, scheduledAt);
                    ps.setInt(6, req.getDurationMinutes());
                    ps.setString(7, req.getMode());
                    ps.setString(8, effectiveLocation);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to retrieve created session id.");
                        }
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
        String sql = "UPDATE match_requests SET status = ?, updated_at = ? WHERE id = ? AND status = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setString(2, Instant.now().toString());
            ps.setInt(3, requestId);
            ps.setString(4, expectedCurrentStatus);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                MatchRequest existing = findById(requestId)
                        .orElseThrow(() -> new ResourceNotFoundException("Learning request not found."));
                throw new ConflictException(
                        "Cannot change request from " + existing.getStatus() + " to " + newStatus + ".");
            }
        }
        return findById(requestId).orElseThrow();
    }

    private Optional<MatchRequest> findByIdWithConn(Connection conn, int id) throws SQLException {
        String sql = SELECT_BASE + "WHERE mr.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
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
