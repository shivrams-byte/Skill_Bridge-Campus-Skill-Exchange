package com.skillbridge.service;

import com.skillbridge.dao.ReviewDao;
import com.skillbridge.dao.SessionDao;
import com.skillbridge.dao.UserDao;
import com.skillbridge.dao.UserSkillDao;
import com.skillbridge.dao.WalletDao;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.model.CreditWallet;
import com.skillbridge.model.LearningSession;
import com.skillbridge.model.Review;
import com.skillbridge.model.SkillPassport;
import com.skillbridge.model.StudentUser;
import com.skillbridge.model.UserSkill;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Digital Skill Passport & Campus Analytics powered by Java Streams API (Module 6 & Lab 7).
 */
public class AnalyticsService {
    private final UserDao userDao = new UserDao();
    private final UserSkillDao userSkillDao = new UserSkillDao();
    private final SessionDao sessionDao = new SessionDao();
    private final ReviewDao reviewDao = new ReviewDao();
    private final WalletDao walletDao = new WalletDao();

    public SkillPassport buildPassport(int userId) throws SQLException, ResourceNotFoundException {
        StudentUser user = userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));

        List<UserSkill> mySkills = userSkillDao.findByUserId(userId);
        List<LearningSession> mySessions = sessionDao.findForUser(userId, "COMPLETED");
        List<Review> myReviews = reviewDao.findByRevieweeId(userId);
        CreditWallet wallet = walletDao.getWalletWithHistory(userId);

        // Streams API: Extract taught & learned skills
        List<String> taughtNames = mySkills.stream()
                .filter(s -> "TEACH".equalsIgnoreCase(s.getDirection()))
                .map(UserSkill::getSkillName)
                .distinct()
                .collect(Collectors.toList());

        List<String> learnedNames = mySkills.stream()
                .filter(s -> "LEARN".equalsIgnoreCase(s.getDirection()))
                .map(UserSkill::getSkillName)
                .distinct()
                .collect(Collectors.toList());

        // Streams API: Teaching & learning session stats
        List<LearningSession> taughtSessions = mySessions.stream()
                .filter(s -> s.getMentorId() == userId)
                .collect(Collectors.toList());
        List<LearningSession> learnedSessions = mySessions.stream()
                .filter(s -> s.getLearnerId() == userId)
                .collect(Collectors.toList());

        int teachingMinutes = taughtSessions.stream()
                .mapToInt(LearningSession::getDurationMinutes)
                .sum();
        int learningMinutes = learnedSessions.stream()
                .mapToInt(LearningSession::getDurationMinutes)
                .sum();

        double avgRating = myReviews.stream()
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);
        avgRating = Math.round(avgRating * 100.0) / 100.0;

        // Streams API: Group activity minutes by skill category for passport chart
        Map<String, Integer> categoryMinutes = mySessions.stream()
                .collect(Collectors.groupingBy(
                        s -> s.getSkillCategory() != null ? s.getSkillCategory() : "Others",
                        LinkedHashMap::new,
                        Collectors.summingInt(LearningSession::getDurationMinutes)
                ));

        // Streams API: Campus-wide Top Mentors
        List<StudentUser> allUsers = userDao.findAll();
        List<SkillPassport.MentorStat> topMentors = allUsers.stream()
                .filter(u -> u.getCompletedSessionsCount() > 0 || u.getReviewCount() > 0)
                .sorted(Comparator
                        .comparingDouble(StudentUser::getAverageRating).reversed()
                        .thenComparing(Comparator.comparingInt(StudentUser::getCompletedSessionsCount).reversed()))
                .limit(5)
                .map(u -> new SkillPassport.MentorStat(
                        u.getId(), u.getFullName(), u.getDepartment(),
                        u.getAverageRating(), u.getCompletedSessionsCount()))
                .collect(Collectors.toList());

        // Streams API: Campus-wide Popular Skills
        List<UserSkill> allTeach = userSkillDao.findAllTeachListings();
        List<LearningSession> allCompleted = sessionDao.findAllCompleted();
        Map<String, Long> mentorCounts = allTeach.stream()
                .collect(Collectors.groupingBy(UserSkill::getSkillName, Collectors.counting()));
        Map<String, String> skillCategories = allTeach.stream()
                .collect(Collectors.toMap(
                        UserSkill::getSkillName, UserSkill::getSkillCategory, (a, b) -> a));
        Map<String, Long> sessionCounts = allCompleted.stream()
                .collect(Collectors.groupingBy(LearningSession::getSkillName, Collectors.counting()));

        List<SkillPassport.SkillStat> popularSkills = mentorCounts.entrySet().stream()
                .map(entry -> new SkillPassport.SkillStat(
                        entry.getKey(),
                        skillCategories.getOrDefault(entry.getKey(), "Others"),
                        entry.getValue(),
                        sessionCounts.getOrDefault(entry.getKey(), 0L)
                ))
                .sorted(Comparator
                        .comparingLong(SkillPassport.SkillStat::getSessionCount).reversed()
                        .thenComparing(Comparator.comparingLong(SkillPassport.SkillStat::getMentorCount).reversed()))
                .limit(6)
                .collect(Collectors.toList());

        SkillPassport passport = new SkillPassport();
        passport.setUser(user);
        passport.setSkillsTaughtCount(taughtNames.size());
        passport.setSkillsLearnedCount(learnedNames.size());
        passport.setTaughtSkillNames(taughtNames);
        passport.setLearnedSkillNames(learnedNames);
        passport.setCompletedTeachingSessions(taughtSessions.size());
        passport.setCompletedLearningSessions(learnedSessions.size());
        passport.setTotalTeachingMinutes(teachingMinutes);
        passport.setTotalLearningMinutes(learningMinutes);
        passport.setAverageMentorRating(avgRating);
        passport.setTotalReviewsReceived(myReviews.size());
        passport.setWalletBalance(wallet.getBalance());
        passport.setCategoryMinutes(categoryMinutes);
        passport.setTopCampusMentors(topMentors);
        passport.setPopularCampusSkills(popularSkills);
        passport.setBadges(evaluateBadges(
                taughtNames.size(),
                learnedNames.size(),
                taughtSessions.size(),
                learnedSessions.size(),
                teachingMinutes,
                avgRating,
                myReviews.size()
        ));
        return passport;
    }

    private List<SkillPassport.Badge> evaluateBadges(
            int taughtSkills,
            int learnedSkills,
            int taughtSessions,
            int learnedSessions,
            int teachingMinutes,
            double avgRating,
            int reviewCount
    ) {
        List<SkillPassport.Badge> badges = new ArrayList<>();
        badges.add(new SkillPassport.Badge(
                "FIRST_SESSION",
                "Campus Icebreaker",
                "Complete your first peer learning or teaching session",
                (taughtSessions + learnedSessions) >= 1
        ));
        badges.add(new SkillPassport.Badge(
                "SKILL_SHARER",
                "Knowledge Contributor",
                "List at least 2 skills you can teach on campus",
                taughtSkills >= 2
        ));
        badges.add(new SkillPassport.Badge(
                "CURIOUS_LEARNER",
                "Lifelong Learner",
                "Add 2+ skills you want to learn and complete a learning session",
                learnedSkills >= 2 && learnedSessions >= 1
        ));
        badges.add(new SkillPassport.Badge(
                "CENTURY_MENTOR",
                "60+ Min Mentor",
                "Teach 60 or more verified Skill Minutes",
                teachingMinutes >= 60
        ));
        badges.add(new SkillPassport.Badge(
                "TOP_RATED",
                "Five-Star Peer Mentor",
                "Maintain 4.5+ average rating with peer reviews",
                reviewCount >= 1 && avgRating >= 4.5
        ));
        return badges;
    }
}
