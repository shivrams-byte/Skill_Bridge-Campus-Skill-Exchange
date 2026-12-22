package com.skillbridge;

import com.skillbridge.dao.DatabaseManager;
import com.skillbridge.dao.SessionAndWalletDaos.SessionDao;
import com.skillbridge.dao.SessionAndWalletDaos.WalletDao;
import com.skillbridge.dao.UserAndSkillDaos.AuthTokenDao;
import com.skillbridge.dao.UserAndSkillDaos.AvailabilityDao;
import com.skillbridge.dao.UserAndSkillDaos.UserDao;
import com.skillbridge.exception.SkillBridgeException.AuthenticationException;
import com.skillbridge.exception.SkillBridgeException.AuthorizationException;
import com.skillbridge.exception.SkillBridgeException.ConflictException;
import com.skillbridge.exception.SkillBridgeException.InsufficientCreditException;
import com.skillbridge.exception.SkillBridgeException.InvalidSessionException;
import com.skillbridge.exception.SkillBridgeException.InvalidSkillException;
import com.skillbridge.exception.SkillBridgeException.ValidationException;
import com.skillbridge.model.DomainModels.CreditWallet;
import com.skillbridge.model.DomainModels.LearningSession;
import com.skillbridge.model.DomainModels.MatchRecommendation;
import com.skillbridge.model.DomainModels.MatchRequest;
import com.skillbridge.model.DomainModels.Skill;
import com.skillbridge.model.DomainModels.SkillPassport;
import com.skillbridge.model.StudentUser;
import com.skillbridge.security.AuthFilter.TokenService;
import com.skillbridge.service.CoreServices.AuthService;
import com.skillbridge.service.CoreServices.SkillService;
import com.skillbridge.service.CoreServices.UserService;
import com.skillbridge.service.MatchStrategy;
import com.skillbridge.service.MatchingService;
import com.skillbridge.service.SessionAndAnalyticsServices.AnalyticsService;
import com.skillbridge.service.SessionAndAnalyticsServices.RequestService;
import com.skillbridge.service.SessionAndAnalyticsServices.SessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive JUnit 5 suite covering Authentication, Skills, Matching,
 * Atomic Skill Minutes Transactions, Reviews, and DB Constraints.
 */
class SkillBridgeUnitAndDaoTest {

    @TempDir
    Path tempDir;

    private AuthService authService;
    private UserService userService;
    private SkillService skillService;
    private MatchingService matchingService;
    private RequestService requestService;
    private SessionService sessionService;
    private AnalyticsService analyticsService;
    private UserDao userDao;
    private AvailabilityDao availabilityDao;
    private WalletDao walletDao;

    @BeforeEach
    void setUp() throws Exception {
        DatabaseManager.configureDatabasePath(tempDir.resolve("test_skillbridge.db").toString());
        DatabaseManager.initializeSchema();
        authService = new AuthService();
        userService = new UserService();
        skillService = new SkillService();
        matchingService = new MatchingService();
        requestService = new RequestService();
        sessionService = new SessionService();
        analyticsService = new AnalyticsService();
        userDao = new UserDao();
        availabilityDao = new AvailabilityDao();
        walletDao = new WalletDao();
    }

    @Test
    void registerCreatesHashedPasswordAndStarterWalletOf60Minutes() throws Exception {
        Map<String, Object> result = authService.register(
                "Asha Rao", "asha@campus.edu", "1DS24CS010", "CSE", 3, "Secret@123", "Java learner");

        assertNotNull(result.get("token"));
        assertTrue(result.get("user") instanceof StudentUser);
        CreditWallet wallet = (CreditWallet) result.get("wallet");
        assertEquals(60, wallet.getBalance());
        assertEquals(1, wallet.getTransactions().size());
        assertEquals("STARTER_BONUS", wallet.getTransactions().get(0).getTxType());

        StudentUser dbUser = userDao.findByEmail("asha@campus.edu").orElseThrow();
        assertNotEquals("Secret@123", dbUser.getPasswordHash());
        assertTrue(dbUser.getPasswordHash().startsWith("pbkdf2_sha256$"));
    }

    @Test
    void duplicateEmailAndDuplicateUsnAreRejected() throws Exception {
        authService.register("Student One", "dup@campus.edu", "1DS24CS100", "CSE", 3, "Secret@123", "");
        assertThrows(ConflictException.class, () ->
                authService.register("Student Two", "DUP@campus.edu", "1DS24CS101", "CSE", 3, "Secret@123", ""));
        assertThrows(ConflictException.class, () ->
                authService.register("Student Three", "other@campus.edu", "1ds24cs100", "ISE", 4, "Secret@123", ""));
    }

    @Test
    void loginRejectsInvalidPasswordAndLogoutRevokesToken() throws Exception {
        authService.register("Ravi Kumar", "ravi@campus.edu", "1DS24AI012", "AIML", 3, "Pass@2026", "");
        assertThrows(AuthenticationException.class, () -> authService.login("ravi@campus.edu", "WrongPass"));

        String rawToken = (String) authService.login("ravi@campus.edu", "Pass@2026").get("token");
        AuthTokenDao tokenDao = new AuthTokenDao();
        assertTrue(tokenDao.findValidUserIdByTokenHash(TokenService.hashToken(rawToken)).isPresent());

        authService.logout(rawToken);
        assertTrue(tokenDao.findValidUserIdByTokenHash(TokenService.hashToken(rawToken)).isEmpty());
    }

    @Test
    void studentCanEditOwnProfileButNotAnotherStudentsProfile() throws Exception {
        StudentUser s1 = (StudentUser) authService.register("User One", "u1@campus.edu", "1DS24CS201", "CSE", 3, "Pass@123", "").get("user");
        StudentUser s2 = (StudentUser) authService.register("User Two", "u2@campus.edu", "1DS24CS202", "ECE", 3, "Pass@123", "").get("user");

        StudentUser updated = userService.updateProfile(s1.getId(), s1.getId(), "User One Updated", "1DS24CS201", "AIML", 4, "Updated bio");
        assertEquals("User One Updated", updated.getFullName());
        assertEquals(4, updated.getSemester());
        assertTrue(updated.getDisplaySummary().contains("AIML Sem 4"));

        assertThrows(AuthorizationException.class, () ->
                userService.updateProfile(s2.getId(), s1.getId(), "Hacked", "1DS24CS202", "CSE", 3, ""));
    }

    @Test
    void skillCreationAndDuplicatePreventionWork() throws Exception {
        StudentUser student = (StudentUser) authService.register("Priya", "priya@campus.edu", "1DS24CS301", "CSE", 3, "Pass@123", "").get("user");
        assertThrows(InvalidSkillException.class, () -> skillService.createCatalogSkill("Invalid", "UnknownCategory", ""));

        Skill javaSkill = skillService.createCatalogSkill("Java", "Programming", "Core Java");
        skillService.addUserSkill(student.getId(), javaSkill.getId(), null, null, "TEACH", "ADVANCED", "Lab mentor");
        assertThrows(InvalidSkillException.class, () ->
                skillService.addUserSkill(student.getId(), javaSkill.getId(), null, null, "TEACH", "INTERMEDIATE", ""));
        assertEquals(1, skillService.listUserSkills(student.getId()).size());
    }

    @Test
    void weightedRuleMatchScoringNormalizesAndRanksAccurately() throws Exception {
        StudentUser learner = (StudentUser) authService.register("Student A", "a@campus.edu", "1DS24CS401", "CSE", 3, "Pass@123", "").get("user");
        StudentUser strongMentor = (StudentUser) authService.register("Student B", "b@campus.edu", "1DS24CS402", "AIML", 4, "Pass@123", "").get("user");
        StudentUser weakMentor = (StudentUser) authService.register("Student C", "c@campus.edu", "1DS24CS403", "ECE", 4, "Pass@123", "").get("user");

        Skill python = skillService.createCatalogSkill("Python", "Programming", "Python scripting");
        skillService.addUserSkill(learner.getId(), python.getId(), null, null, "LEARN", "BEGINNER", "");
        skillService.addUserSkill(strongMentor.getId(), python.getId(), null, null, "TEACH", "ADVANCED", "");
        skillService.addUserSkill(weakMentor.getId(), python.getId(), null, null, "TEACH", "BEGINNER", "");

        availabilityDao.create(learner.getId(), "MON", "16:00", "18:00", "BOTH");
        availabilityDao.create(strongMentor.getId(), "MON", "16:00", "18:00", "BOTH");
        availabilityDao.create(weakMentor.getId(), "SUN", "09:00", "10:00", "ONLINE");

        List<MatchRecommendation> recs = matchingService.findRecommendations(learner.getId(), python.getId(), null, null, null, "weighted");
        assertEquals(2, recs.size());
        assertTrue(recs.stream().noneMatch(r -> r.getMentor().getId() == learner.getId()));
        assertEquals(strongMentor.getId(), recs.get(0).getMentor().getId());
        assertEquals(97.0, recs.get(0).getMatchScore(), 0.01);
        assertEquals(72.0, recs.get(1).getMatchScore(), 0.01);

        MatchStrategy availStrategy = matchingService.selectStrategy("availability");
        assertTrue(availStrategy.getStrategyName().contains("Availability-First"));
    }

    @Test
    void skillPassportComputesBadgesAndStatistics() throws Exception {
        StudentUser student = (StudentUser) authService.register("Meera", "meera@campus.edu", "1DS24CS501", "CSE", 5, "Pass@123", "").get("user");
        Skill s1 = skillService.createCatalogSkill("DSA", "Programming", "");
        Skill s2 = skillService.createCatalogSkill("SQL", "Web Development", "");
        skillService.addUserSkill(student.getId(), s1.getId(), null, null, "TEACH", "ADVANCED", "");
        skillService.addUserSkill(student.getId(), s2.getId(), null, null, "TEACH", "INTERMEDIATE", "");

        SkillPassport passport = analyticsService.buildPassport(student.getId());
        assertEquals(2, passport.getSkillsTaughtCount());
        assertEquals(60, passport.getWalletBalance());
        assertTrue(passport.getBadges().stream().anyMatch(b -> "SKILL_SHARER".equals(b.getCode()) && b.isEarned()));
    }

    @Test
    void sessionLifecycleCreditTransferRollbackAndReviewsWork() throws Exception {
        StudentUser learner = (StudentUser) authService.register("Learner", "learner@campus.edu", "1DS24CS601", "CSE", 3, "Pass@123", "").get("user");
        StudentUser mentor = (StudentUser) authService.register("Mentor", "mentor@campus.edu", "1DS24CS602", "CSE", 5, "Pass@123", "").get("user");
        Skill javaSkill = skillService.createCatalogSkill("Core Java", "Programming", "");
        skillService.addUserSkill(mentor.getId(), javaSkill.getId(), null, null, "TEACH", "ADVANCED", "");

        assertThrows(ValidationException.class, () ->
                requestService.createRequest(mentor.getId(), mentor.getId(), javaSkill.getId(), "2026-12-20 16:00", 30, "ONLINE", ""));

        MatchRequest rejectReq = requestService.createRequest(learner.getId(), mentor.getId(), javaSkill.getId(), "2026-12-20 16:00", 30, "ONLINE", "");
        assertEquals("REJECTED", ((MatchRequest) requestService.respondToRequest(rejectReq.getId(), mentor.getId(), "REJECT", null, null).get("request")).getStatus());

        MatchRequest acceptReq = requestService.createRequest(learner.getId(), mentor.getId(), javaSkill.getId(), "2026-12-20 17:00", 45, "IN_PERSON", "");
        LearningSession session = (LearningSession) requestService.respondToRequest(acceptReq.getId(), mentor.getId(), "ACCEPT", null, "Room 201").get("session");

        LearningSession afterLearner = sessionService.confirmCompletion(session.getId(), learner.getId());
        assertTrue(afterLearner.isLearnerConfirmed());
        assertFalse(afterLearner.isCreditSettled());
        assertThrows(InvalidSessionException.class, () -> sessionService.confirmCompletion(session.getId(), learner.getId()));

        LearningSession afterMentor = sessionService.confirmCompletion(session.getId(), mentor.getId());
        assertEquals("COMPLETED", afterMentor.getStatus());
        assertTrue(afterMentor.isCreditSettled());
        assertEquals(15, walletDao.getWalletWithHistory(learner.getId()).getBalance());
        assertEquals(105, walletDao.getWalletWithHistory(mentor.getId()).getBalance());
        assertThrows(InvalidSessionException.class, () -> sessionService.confirmCompletion(session.getId(), mentor.getId()));

        // Insufficient balance rollback
        LearningSession lowBal = sessionService.scheduleDirectSession(learner.getId(), learner.getId(), mentor.getId(), javaSkill.getId(),
                "2026-12-19 16:00", 30, "ONLINE", "Meet");
        sessionService.confirmCompletion(lowBal.getId(), mentor.getId());
        assertThrows(InsufficientCreditException.class, () -> sessionService.confirmCompletion(lowBal.getId(), learner.getId()));
        assertEquals(15, walletDao.getWalletWithHistory(learner.getId()).getBalance());
        assertFalse(new SessionDao().findById(lowBal.getId(), learner.getId()).orElseThrow().isLearnerConfirmed());

        // Cancelled session + trigger guard
        LearningSession cancelled = sessionService.scheduleDirectSession(learner.getId(), learner.getId(), mentor.getId(), javaSkill.getId(),
                "2026-12-21 16:00", 30, "ONLINE", "Meet");
        sessionService.cancelSession(cancelled.getId(), learner.getId());
        assertThrows(InvalidSessionException.class, () -> sessionService.confirmCompletion(cancelled.getId(), mentor.getId()));

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO credit_transactions (user_id, session_id, event_key, tx_type, amount, balance_after, description) "
                     + "VALUES (?, ?, 'FORCE_CANCELLED', 'EARN', 30, 90, 'Should fail')")) {
            ps.setInt(1, mentor.getId());
            ps.setInt(2, cancelled.getId());
            assertThrows(SQLException.class, ps::executeUpdate);
        }

        // Review constraints + negative balance DB check
        assertThrows(ValidationException.class, () -> sessionService.submitReview(session.getId(), learner.getId(), 6, "Invalid"));
        sessionService.submitReview(session.getId(), learner.getId(), 5, "Great");
        assertThrows(ConflictException.class, () -> sessionService.submitReview(session.getId(), learner.getId(), 4, "Dup"));

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE credit_wallets SET balance = -5 WHERE user_id = ?")) {
            ps.setInt(1, learner.getId());
            assertThrows(SQLException.class, ps::executeUpdate);
        }
    }
}
