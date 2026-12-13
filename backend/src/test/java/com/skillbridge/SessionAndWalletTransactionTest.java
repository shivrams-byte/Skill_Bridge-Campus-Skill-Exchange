package com.skillbridge;

import com.skillbridge.dao.DatabaseManager;
import com.skillbridge.dao.WalletDao;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.InsufficientCreditException;
import com.skillbridge.exception.InvalidSessionException;
import com.skillbridge.exception.ValidationException;
import com.skillbridge.model.CreditWallet;
import com.skillbridge.model.LearningSession;
import com.skillbridge.model.MatchRequest;
import com.skillbridge.model.Skill;
import com.skillbridge.model.StudentUser;
import com.skillbridge.service.AuthService;
import com.skillbridge.service.RequestService;
import com.skillbridge.service.SessionService;
import com.skillbridge.service.SkillService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SessionAndWalletTransactionTest {

    @TempDir
    Path tempDir;

    private AuthService authService;
    private SkillService skillService;
    private RequestService requestService;
    private SessionService sessionService;
    private WalletDao walletDao;

    private StudentUser learner;
    private StudentUser mentor;
    private Skill javaSkill;

    @BeforeEach
    void setUp() throws Exception {
        DatabaseManager.configureDatabasePath(tempDir.resolve("test_wallet.db").toString());
        DatabaseManager.initializeSchema();
        authService = new AuthService();
        skillService = new SkillService();
        requestService = new RequestService();
        sessionService = new SessionService();
        walletDao = new WalletDao();

        learner = (StudentUser) authService.register(
                "Learner", "learner@campus.edu", "1DS24CS601", "CSE", 3, "Pass@123", "").get("user");
        mentor = (StudentUser) authService.register(
                "Mentor", "mentor@campus.edu", "1DS24CS602", "CSE", 5, "Pass@123", "").get("user");
        javaSkill = skillService.createCatalogSkill("Core Java", "Programming", "");
        skillService.addUserSkill(mentor.getId(), javaSkill.getId(), null, null, "TEACH", "ADVANCED", "");
    }

    @Test
    void selfRequestAndRejectionWorkProperly() throws Exception {
        assertThrows(ValidationException.class, () ->
                requestService.createRequest(
                        mentor.getId(), mentor.getId(), javaSkill.getId(), "2026-12-20 16:00", 30, "ONLINE", ""));

        MatchRequest req = requestService.createRequest(
                learner.getId(), mentor.getId(), javaSkill.getId(), "2026-12-20 16:00", 30, "ONLINE", "Help");
        Map<String, Object> rejected = requestService.respondToRequest(req.getId(), mentor.getId(), "REJECT", null, null);
        MatchRequest updated = (MatchRequest) rejected.get("request");
        assertEquals("REJECTED", updated.getStatus());
    }

    @Test
    void dualConfirmationTransfersCreditsOnceAndRejectsDuplicateConfirmation() throws Exception {
        MatchRequest req = requestService.createRequest(
                learner.getId(), mentor.getId(), javaSkill.getId(), "2026-12-20 17:00", 45, "IN_PERSON", "Lab");
        Map<String, Object> accepted = requestService.respondToRequest(
                req.getId(), mentor.getId(), "ACCEPT", null, "Room 201");
        LearningSession session = (LearningSession) accepted.get("session");
        assertEquals("SCHEDULED", session.getStatus());

        // First confirmation (learner) does NOT settle credits yet
        LearningSession afterLearner = sessionService.confirmCompletion(session.getId(), learner.getId());
        assertTrue(afterLearner.isLearnerConfirmed());
        assertFalse(afterLearner.isCreditSettled());
        assertEquals(60, walletDao.getWalletWithHistory(learner.getId()).getBalance());

        // Duplicate confirmation from learner before mentor confirms must fail
        assertThrows(InvalidSessionException.class, () ->
                sessionService.confirmCompletion(session.getId(), learner.getId()));

        // Second confirmation (mentor) completes session and transfers 45 Skill Minutes atomically
        LearningSession afterMentor = sessionService.confirmCompletion(session.getId(), mentor.getId());
        assertEquals("COMPLETED", afterMentor.getStatus());
        assertTrue(afterMentor.isCreditSettled());

        CreditWallet learnerWallet = walletDao.getWalletWithHistory(learner.getId());
        CreditWallet mentorWallet = walletDao.getWalletWithHistory(mentor.getId());
        assertEquals(15, learnerWallet.getBalance());
        assertEquals(45, learnerWallet.getTotalSpent());
        assertEquals(105, mentorWallet.getBalance());
        assertEquals(45, mentorWallet.getTotalEarned());

        // Duplicate confirmation after completion must fail and never transfer twice
        assertThrows(InvalidSessionException.class, () ->
                sessionService.confirmCompletion(session.getId(), mentor.getId()));
        assertEquals(15, walletDao.getWalletWithHistory(learner.getId()).getBalance());
        assertEquals(105, walletDao.getWalletWithHistory(mentor.getId()).getBalance());
    }

    @Test
    void insufficientBalanceRollsBackConfirmationAndCredits() throws Exception {
        // Complete a 45-min session first so learner has only 15 Skill Minutes left
        LearningSession s1 = sessionService.scheduleDirectSession(
                learner.getId(), learner.getId(), mentor.getId(), javaSkill.getId(),
                "2026-12-18 16:00", 45, "ONLINE", "Meet");
        sessionService.confirmCompletion(s1.getId(), learner.getId());
        sessionService.confirmCompletion(s1.getId(), mentor.getId());
        assertEquals(15, walletDao.getWalletWithHistory(learner.getId()).getBalance());

        // Now schedule a 30-min session; mentor confirms first, then learner confirms -> must rollback completely
        LearningSession s2 = sessionService.scheduleDirectSession(
                learner.getId(), learner.getId(), mentor.getId(), javaSkill.getId(),
                "2026-12-19 16:00", 30, "ONLINE", "Meet");
        sessionService.confirmCompletion(s2.getId(), mentor.getId());

        assertThrows(InsufficientCreditException.class, () ->
                sessionService.confirmCompletion(s2.getId(), learner.getId()));

        // Confirm learner balance untouched & session remains SCHEDULED & learner_confirmed stayed false
        assertEquals(15, walletDao.getWalletWithHistory(learner.getId()).getBalance());
        assertEquals(105, walletDao.getWalletWithHistory(mentor.getId()).getBalance());
        LearningSession reloaded = new com.skillbridge.dao.SessionDao().findById(s2.getId(), learner.getId()).orElseThrow();
        assertEquals("SCHEDULED", reloaded.getStatus());
        assertFalse(reloaded.isCreditSettled());
        assertFalse(reloaded.isLearnerConfirmed());
    }

    @Test
    void cancelledSessionNeverTransfersCreditsAndReviewsEnforceRules() throws Exception {
        LearningSession cancelled = sessionService.scheduleDirectSession(
                learner.getId(), learner.getId(), mentor.getId(), javaSkill.getId(),
                "2026-12-21 16:00", 30, "ONLINE", "Meet");
        sessionService.cancelSession(cancelled.getId(), learner.getId());

        assertThrows(InvalidSessionException.class, () ->
                sessionService.confirmCompletion(cancelled.getId(), mentor.getId()));
        assertThrows(InvalidSessionException.class, () ->
                sessionService.submitReview(cancelled.getId(), learner.getId(), 5, "Cannot review cancelled"));

        // Verify DB-level trigger blocks direct credit insertion on cancelled session
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO credit_transactions (user_id, session_id, event_key, tx_type, amount, balance_after, description) "
                     + "VALUES (?, ?, 'FORCE_CANCELLED', 'EARN', 30, 90, 'Should fail')")) {
            ps.setInt(1, mentor.getId());
            ps.setInt(2, cancelled.getId());
            assertThrows(SQLException.class, ps::executeUpdate);
        }

        // Complete a valid session and verify review rules
        LearningSession done = sessionService.scheduleDirectSession(
                learner.getId(), learner.getId(), mentor.getId(), javaSkill.getId(),
                "2026-12-22 16:00", 30, "ONLINE", "Meet");
        sessionService.confirmCompletion(done.getId(), learner.getId());
        sessionService.confirmCompletion(done.getId(), mentor.getId());

        assertThrows(ValidationException.class, () ->
                sessionService.submitReview(done.getId(), learner.getId(), 6, "Out of range"));

        sessionService.submitReview(done.getId(), learner.getId(), 5, "Great session");
        assertThrows(ConflictException.class, () ->
                sessionService.submitReview(done.getId(), learner.getId(), 4, "Duplicate review"));
    }

    @Test
    void databaseRejectsNegativeWalletBalance() throws Exception {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE credit_wallets SET balance = -5 WHERE user_id = ?")) {
            ps.setInt(1, learner.getId());
            assertThrows(SQLException.class, ps::executeUpdate);
        }
    }
}
