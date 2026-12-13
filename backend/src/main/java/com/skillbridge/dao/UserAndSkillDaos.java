package com.skillbridge.dao;

import com.skillbridge.exception.SkillBridgeException.ConflictException;
import com.skillbridge.exception.SkillBridgeException.InvalidSkillException;
import com.skillbridge.model.DomainModels.AvailabilitySlot;
import com.skillbridge.model.DomainModels.Skill;
import com.skillbridge.model.DomainModels.UserSkill;
import com.skillbridge.model.StudentUser;
import com.skillbridge.security.AuthFilter.TokenService;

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
 * JDBC DAOs for student accounts, hashed tokens, skills catalog, user skills, and availability (Lab 11).
 */
public final class UserAndSkillDaos {

    private UserAndSkillDaos() { }

    public static class UserDao {
        public static final int STARTER_SKILL_MINUTES = 60;

        private static final String USER_SELECT =
                "SELECT u.id, u.full_name, u.email, u.usn, u.department, u.semester, u.bio, "
                + "u.password_hash, u.created_at, "
                + "COALESCE((SELECT ROUND(AVG(r.rating), 2) FROM reviews r WHERE r.reviewee_id = u.id), 0.0) AS avg_rating, "
                + "COALESCE((SELECT COUNT(*) FROM reviews r WHERE r.reviewee_id = u.id), 0) AS review_count, "
                + "COALESCE((SELECT COUNT(*) FROM sessions s WHERE s.mentor_id = u.id AND s.status = 'COMPLETED'), 0) AS completed_count "
                + "FROM users u ";

        public StudentUser createStudentWithStarterWallet(StudentUser user) throws SQLException, ConflictException {
            try (Connection conn = DatabaseManager.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    if (existsByField(conn, "email", user.getEmail(), 0)) {
                        throw new ConflictException("An account with this email already exists.");
                    }
                    if (user.getUsn() != null && existsByField(conn, "usn", user.getUsn(), 0)) {
                        throw new ConflictException("An account with this USN already exists.");
                    }

                    String insertUserSql =
                            "INSERT INTO users (full_name, email, usn, department, semester, bio, password_hash) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?)";
                    int userId;
                    try (PreparedStatement ps = conn.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, user.getFullName());
                        ps.setString(2, user.getEmail());
                        if (user.getUsn() != null && !user.getUsn().isBlank()) ps.setString(3, user.getUsn());
                        else ps.setNull(3, Types.VARCHAR);
                        ps.setString(4, user.getDepartment());
                        ps.setInt(5, user.getSemester());
                        ps.setString(6, user.getBio() != null ? user.getBio() : "");
                        ps.setString(7, user.getPasswordHash());
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("Failed to retrieve generated user id.");
                            userId = keys.getInt(1);
                        }
                    }

                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO credit_wallets (user_id, balance, total_earned, total_spent) VALUES (?, ?, 0, 0)")) {
                        ps.setInt(1, userId);
                        ps.setInt(2, STARTER_SKILL_MINUTES);
                        ps.executeUpdate();
                    }

                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO credit_transactions (user_id, session_id, event_key, tx_type, amount, balance_after, description) "
                            + "VALUES (?, NULL, ?, 'STARTER_BONUS', ?, ?, ?)")) {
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
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(USER_SELECT + "WHERE u.id = ?")) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        }

        public Optional<StudentUser> findByEmail(String email) throws SQLException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(USER_SELECT + "WHERE lower(u.email) = lower(?)")) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        }

        public List<StudentUser> findAll() throws SQLException {
            List<StudentUser> users = new ArrayList<>();
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(USER_SELECT + "ORDER BY u.id ASC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) users.add(mapRow(rs));
            }
            return users;
        }

        public StudentUser updateProfile(int userId, String fullName, String usn, String department, int semester, String bio)
                throws SQLException, ConflictException {
            try (Connection conn = DatabaseManager.getConnection()) {
                if (usn != null && existsByField(conn, "usn", usn, userId)) {
                    throw new ConflictException("Another student is already registered with USN " + usn);
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE users SET full_name = ?, usn = ?, department = ?, semester = ?, bio = ? WHERE id = ?")) {
                    ps.setString(1, fullName);
                    if (usn != null && !usn.isBlank()) ps.setString(2, usn);
                    else ps.setNull(2, Types.VARCHAR);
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
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM users");
                 ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }

        private boolean existsByField(Connection conn, String col, String value, int excludedId) throws SQLException {
            String sql = "SELECT 1 FROM users WHERE lower(" + col + ") = lower(?) AND id != ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, value);
                ps.setInt(2, excludedId);
                try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
            }
        }

        private StudentUser mapRow(ResultSet rs) throws SQLException {
            StudentUser user = new StudentUser(
                    rs.getInt("id"), rs.getString("full_name"), rs.getString("email"),
                    rs.getString("usn"), rs.getString("department"), rs.getInt("semester"),
                    rs.getString("bio"), rs.getString("password_hash"), rs.getString("created_at"));
            user.setAverageRating(rs.getDouble("avg_rating"));
            user.setReviewCount(rs.getInt("review_count"));
            user.setCompletedSessionsCount(rs.getInt("completed_count"));
            return user;
        }
    }

    public static class AuthTokenDao {
        public void saveTokenHash(int userId, String tokenHash, String expiresAtIso) throws SQLException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "INSERT INTO auth_tokens (user_id, token_hash, expires_at, revoked) VALUES (?, ?, ?, 0)")) {
                ps.setInt(1, userId);
                ps.setString(2, tokenHash);
                ps.setString(3, expiresAtIso);
                ps.executeUpdate();
            }
        }

        public Optional<Integer> findValidUserIdByTokenHash(String tokenHash) throws SQLException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "SELECT user_id, expires_at, revoked FROM auth_tokens WHERE token_hash = ?")) {
                ps.setString(1, tokenHash);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || rs.getInt("revoked") == 1 || TokenService.isExpired(rs.getString("expires_at"))) {
                        return Optional.empty();
                    }
                    return Optional.of(rs.getInt("user_id"));
                }
            }
        }

        public void revokeTokenHash(String tokenHash) throws SQLException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE auth_tokens SET revoked = 1 WHERE token_hash = ?")) {
                ps.setString(1, tokenHash);
                ps.executeUpdate();
            }
        }
    }

    public static class SkillDao {
        public List<Skill> findAll(String categoryFilter, String searchQuery) throws SQLException {
            StringBuilder sql = new StringBuilder("SELECT id, name, category, description FROM skills WHERE 1=1");
            List<String> params = new ArrayList<>();
            if (categoryFilter != null && !categoryFilter.isBlank() && !categoryFilter.equalsIgnoreCase("All")) {
                sql.append(" AND lower(category) = lower(?)");
                params.add(categoryFilter.trim());
            }
            if (searchQuery != null && !searchQuery.isBlank()) {
                sql.append(" AND (lower(name) LIKE lower(?) OR lower(description) LIKE lower(?))");
                String p = "%" + searchQuery.trim() + "%";
                params.add(p);
                params.add(p);
            }
            sql.append(" ORDER BY category ASC, name ASC");
            List<Skill> result = new ArrayList<>();
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) ps.setString(i + 1, params.get(i));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        result.add(new Skill(rs.getInt("id"), rs.getString("name"),
                                rs.getString("category"), rs.getString("description")));
                    }
                }
            }
            return result;
        }

        public Optional<Skill> findById(int skillId) throws SQLException {
            return findSingle("SELECT id, name, category, description FROM skills WHERE id = ?", ps -> ps.setInt(1, skillId));
        }

        public Optional<Skill> findByName(String name) throws SQLException {
            return findSingle("SELECT id, name, category, description FROM skills WHERE lower(name) = lower(?)",
                    ps -> ps.setString(1, name.trim()));
        }

        public Skill create(String name, String category, String description) throws SQLException, ConflictException {
            if (findByName(name).isPresent()) {
                throw new ConflictException("Skill '" + name + "' already exists in the catalog.");
            }
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "INSERT INTO skills (name, category, description) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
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

        @FunctionalInterface
        private interface Binder { void bind(PreparedStatement ps) throws SQLException; }

        private Optional<Skill> findSingle(String sql, Binder binder) throws SQLException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                binder.bind(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(new Skill(rs.getInt("id"), rs.getString("name"),
                            rs.getString("category"), rs.getString("description"))) : Optional.empty();
                }
            }
        }
    }

    public static class UserSkillDao {
        private static final String SELECT_BASE =
                "SELECT us.id, us.user_id, us.skill_id, s.name AS skill_name, s.category AS skill_category, "
                + "us.direction, us.proficiency, us.experience_notes, us.created_at "
                + "FROM user_skills us JOIN skills s ON s.id = us.skill_id ";

        public List<UserSkill> findByUserId(int userId) throws SQLException {
            return queryList(SELECT_BASE + "WHERE us.user_id = ? ORDER BY us.direction ASC, s.name ASC",
                    ps -> ps.setInt(1, userId));
        }

        public List<UserSkill> findAllTeachListings() throws SQLException {
            return queryList(SELECT_BASE + "WHERE us.direction = 'TEACH' ORDER BY us.user_id ASC, s.name ASC", ps -> { });
        }

        public Optional<UserSkill> findById(int id) throws SQLException {
            List<UserSkill> list = queryList(SELECT_BASE + "WHERE us.id = ?", ps -> ps.setInt(1, id));
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        }

        public boolean existsForUser(int userId, int skillId, String direction) throws SQLException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "SELECT 1 FROM user_skills WHERE user_id = ? AND skill_id = ? AND direction = ?")) {
                ps.setInt(1, userId);
                ps.setInt(2, skillId);
                ps.setString(3, direction);
                try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
            }
        }

        public UserSkill create(int userId, int skillId, String direction, String proficiency, String experienceNotes)
                throws SQLException, InvalidSkillException {
            if (existsForUser(userId, skillId, direction)) {
                throw new InvalidSkillException("Duplicate skill listing: you already listed this skill under " + direction + ".", 409);
            }
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "INSERT INTO user_skills (user_id, skill_id, direction, proficiency, experience_notes) VALUES (?, ?, ?, ?, ?)",
                         Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, userId);
                ps.setInt(2, skillId);
                ps.setString(3, direction);
                ps.setString(4, proficiency);
                ps.setString(5, experienceNotes != null ? experienceNotes.trim() : "");
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) return findById(keys.getInt(1)).orElseThrow();
                    throw new SQLException("Failed to retrieve user_skill id.");
                }
            }
        }

        public UserSkill update(int id, String proficiency, String experienceNotes) throws SQLException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE user_skills SET proficiency = ?, experience_notes = ? WHERE id = ?")) {
                ps.setString(1, proficiency);
                ps.setString(2, experienceNotes != null ? experienceNotes.trim() : "");
                ps.setInt(3, id);
                ps.executeUpdate();
            }
            return findById(id).orElseThrow();
        }

        public boolean delete(int id) throws SQLException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM user_skills WHERE id = ?")) {
                ps.setInt(1, id);
                return ps.executeUpdate() > 0;
            }
        }

        @FunctionalInterface
        private interface Binder { void bind(PreparedStatement ps) throws SQLException; }

        private List<UserSkill> queryList(String sql, Binder binder) throws SQLException {
            List<UserSkill> items = new ArrayList<>();
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                binder.bind(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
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
                        items.add(item);
                    }
                }
            }
            return items;
        }
    }

    public static class AvailabilityDao {
        public List<AvailabilitySlot> findByUserId(int userId) throws SQLException {
            String sql = "SELECT id, user_id, day_of_week, start_time, end_time, preferred_mode "
                    + "FROM availability WHERE user_id = ? ORDER BY CASE day_of_week "
                    + "WHEN 'MON' THEN 1 WHEN 'TUE' THEN 2 WHEN 'WED' THEN 3 "
                    + "WHEN 'THU' THEN 4 WHEN 'FRI' THEN 5 WHEN 'SAT' THEN 6 ELSE 7 END, start_time ASC";
            return querySlots(sql, ps -> ps.setInt(1, userId));
        }

        public List<AvailabilitySlot> findAll() throws SQLException {
            return querySlots("SELECT id, user_id, day_of_week, start_time, end_time, preferred_mode FROM availability", ps -> { });
        }

        public AvailabilitySlot create(int userId, String dayOfWeek, String startTime, String endTime, String preferredMode)
                throws SQLException, ConflictException {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "INSERT INTO availability (user_id, day_of_week, start_time, end_time, preferred_mode) VALUES (?, ?, ?, ?, ?)",
                         Statement.RETURN_GENERATED_KEYS)) {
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
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM availability WHERE id = ? AND user_id = ?")) {
                ps.setInt(1, slotId);
                ps.setInt(2, userId);
                return ps.executeUpdate() > 0;
            }
        }

        @FunctionalInterface
        private interface Binder { void bind(PreparedStatement ps) throws SQLException; }

        private List<AvailabilitySlot> querySlots(String sql, Binder binder) throws SQLException {
            List<AvailabilitySlot> slots = new ArrayList<>();
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                binder.bind(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        slots.add(new AvailabilitySlot(rs.getInt("id"), rs.getInt("user_id"),
                                rs.getString("day_of_week"), rs.getString("start_time"),
                                rs.getString("end_time"), rs.getString("preferred_mode")));
                    }
                }
            }
            return slots;
        }
    }
}
