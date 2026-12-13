package com.skillbridge;

import com.skillbridge.dao.AvailabilityDao;
import com.skillbridge.dao.DatabaseManager;
import com.skillbridge.exception.InvalidSkillException;
import com.skillbridge.model.MatchRecommendation;
import com.skillbridge.model.Skill;
import com.skillbridge.model.SkillPassport;
import com.skillbridge.model.StudentUser;
import com.skillbridge.service.AnalyticsService;
import com.skillbridge.service.AuthService;
import com.skillbridge.service.MatchStrategy;
import com.skillbridge.service.MatchingService;
import com.skillbridge.service.SkillService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SkillAndMatchingTest {

    @TempDir
    Path tempDir;

    private AuthService authService;
    private SkillService skillService;
    private MatchingService matchingService;
    private AvailabilityDao availabilityDao;
    private AnalyticsService analyticsService;

    @BeforeEach
    void setUp() throws Exception {
        DatabaseManager.configureDatabasePath(tempDir.resolve("test_match.db").toString());
        DatabaseManager.initializeSchema();
        authService = new AuthService();
        skillService = new SkillService();
        matchingService = new MatchingService();
        availabilityDao = new AvailabilityDao();
        analyticsService = new AnalyticsService();
    }

    @Test
    void skillCreationAndDuplicatePreventionWork() throws Exception {
        StudentUser student = (StudentUser) authService.register(
                "Priya", "priya@campus.edu", "1DS24CS301", "CSE", 3, "Pass@123", "").get("user");

        assertThrows(InvalidSkillException.class, () ->
                skillService.createCatalogSkill("Invalid", "UnknownCategory", ""));

        Skill javaSkill = skillService.createCatalogSkill("Java", "Programming", "Core Java");
        skillService.addUserSkill(student.getId(), javaSkill.getId(), null, null, "TEACH", "ADVANCED", "Lab mentor");

        // Duplicate same user + skill + direction must throw InvalidSkillException
        assertThrows(InvalidSkillException.class, () ->
                skillService.addUserSkill(student.getId(), javaSkill.getId(), null, null, "TEACH", "INTERMEDIATE", ""));

        // Different direction (LEARN) is allowed if desired, or let's verify TEACH listing exists
        assertEquals(1, skillService.listUserSkills(student.getId()).size());
    }

    @Test
    void weightedRuleMatchScoringNormalizesAndRanksAccurately() throws Exception {
        StudentUser learner = (StudentUser) authService.register(
                "Student A", "a@campus.edu", "1DS24CS401", "CSE", 3, "Pass@123", "").get("user");
        StudentUser strongMentor = (StudentUser) authService.register(
                "Student B", "b@campus.edu", "1DS24CS402", "AIML", 4, "Pass@123", "").get("user");
        StudentUser weakMentor = (StudentUser) authService.register(
                "Student C", "c@campus.edu", "1DS24CS403", "ECE", 4, "Pass@123", "").get("user");

        Skill python = skillService.createCatalogSkill("Python", "Programming", "Python scripting");

        skillService.addUserSkill(learner.getId(), python.getId(), null, null, "LEARN", "BEGINNER", "");
        // Also let learner teach Python? No, verify learner never matches self even if teaching
        Skill java = skillService.createCatalogSkill("Java", "Programming", "Core Java");
        skillService.addUserSkill(learner.getId(), java.getId(), null, null, "TEACH", "ADVANCED", "");

        skillService.addUserSkill(strongMentor.getId(), python.getId(), null, null, "TEACH", "ADVANCED", "");
        skillService.addUserSkill(weakMentor.getId(), python.getId(), null, null, "TEACH", "BEGINNER", "");

        // Strong mentor has 120 min overlap; weak mentor has 0 overlap
        availabilityDao.create(learner.getId(), "MON", "16:00", "18:00", "BOTH");
        availabilityDao.create(strongMentor.getId(), "MON", "16:00", "18:00", "BOTH");
        availabilityDao.create(weakMentor.getId(), "SUN", "09:00", "10:00", "ONLINE");

        List<MatchRecommendation> recs = matchingService.findRecommendations(
                learner.getId(), python.getId(), null, null, null, "weighted");

        assertEquals(2, recs.size());
        // Verify learner never matched self
        assertTrue(recs.stream().noneMatch(r -> r.getMentor().getId() == learner.getId()));

        MatchRecommendation top = recs.get(0);
        MatchRecommendation second = recs.get(1);

        assertEquals(strongMentor.getId(), top.getMentor().getId());
        // Formula check for strongMentor:
        // Skill=100*0.50 + Level=100*0.20 + Overlap=100*0.20 + Rating=70*0.10 = 50 + 20 + 20 + 7 = 97.0
        assertEquals(100.0, top.getSkillRelevanceScore());
        assertEquals(100.0, top.getLevelCompatibilityScore());
        assertEquals(100.0, top.getAvailabilityOverlapScore());
        assertEquals(70.0, top.getMentorRatingScore());
        assertEquals(97.0, top.getMatchScore(), 0.01);
        assertFalse(top.getReasons().isEmpty());

        // Weak mentor: Skill=100*0.50 + Level=75*0.20 + Overlap=0*0.20 + Rating=70*0.10 = 50 + 15 + 0 + 7 = 72.0
        assertEquals(72.0, second.getMatchScore(), 0.01);

        // Polymorphism check: switching strategy dynamically via MatchStrategy
        MatchStrategy availStrategy = matchingService.selectStrategy("availability");
        assertTrue(availStrategy.getStrategyName().contains("Availability-First"));
    }

    @Test
    void skillPassportComputesBadgesAndStatistics() throws Exception {
        StudentUser student = (StudentUser) authService.register(
                "Meera", "meera@campus.edu", "1DS24CS501", "CSE", 5, "Pass@123", "").get("user");
        Skill s1 = skillService.createCatalogSkill("DSA", "Programming", "");
        Skill s2 = skillService.createCatalogSkill("SQL", "Web Development", "");
        skillService.addUserSkill(student.getId(), s1.getId(), null, null, "TEACH", "ADVANCED", "");
        skillService.addUserSkill(student.getId(), s2.getId(), null, null, "TEACH", "INTERMEDIATE", "");

        SkillPassport passport = analyticsService.buildPassport(student.getId());
        assertEquals(2, passport.getSkillsTaughtCount());
        assertEquals(60, passport.getWalletBalance());
        assertTrue(passport.getBadges().stream()
                .anyMatch(b -> "SKILL_SHARER".equals(b.getCode()) && b.isEarned()));
    }
}
