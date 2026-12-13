package com.skillbridge.service;

import com.skillbridge.dao.SessionAndWalletDaos.MatchRequestDao;
import com.skillbridge.dao.SessionAndWalletDaos.ReviewDao;
import com.skillbridge.dao.SessionAndWalletDaos.SessionDao;
import com.skillbridge.dao.SessionAndWalletDaos.WalletDao;
import com.skillbridge.dao.UserAndSkillDaos.SkillDao;
import com.skillbridge.dao.UserAndSkillDaos.UserDao;
import com.skillbridge.dao.UserAndSkillDaos.UserSkillDao;
import com.skillbridge.exception.SkillBridgeException.AuthorizationException;
import com.skillbridge.exception.SkillBridgeException.ConflictException;
import com.skillbridge.exception.SkillBridgeException.InsufficientCreditException;
import com.skillbridge.exception.SkillBridgeException.InvalidSessionException;
import com.skillbridge.exception.SkillBridgeException.InvalidSkillException;
import com.skillbridge.exception.SkillBridgeException.ResourceNotFoundException;
import com.skillbridge.exception.SkillBridgeException.ValidationException;
import com.skillbridge.model.DomainModels.CreditWallet;
import com.skillbridge.model.DomainModels.LearningSession;
import com.skillbridge.model.DomainModels.MatchRequest;
import com.skillbridge.model.DomainModels.Review;
import com.skillbridge.model.DomainModels.SkillPassport;
import com.skillbridge.model.DomainModels.UserSkill;
import com.skillbridge.model.StudentUser;
import com.skillbridge.util.AppBootstrap.ValidationUtil;

import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Services for Requests, Sessions, Streams-based Digital Skill Passport (Lab 7),
 * and Multithreaded Background Workers (Lab 8).
 */
public final class SessionAndAnalyticsServices {

    private SessionAndAnalyticsServices() { }

    public static class RequestService {
        private final MatchRequestDao requestDao = new MatchRequestDao();
        private final UserDao userDao = new UserDao();
        private final SkillDao skillDao = new SkillDao();
        private final UserSkillDao userSkillDao = new UserSkillDao();

        public MatchRequest createRequest(int requesterId, int mentorId, int skillId, String proposedTime,
                                          int durationMinutes, String mode, String note)
                throws ValidationException, ResourceNotFoundException, InvalidSkillException, SQLException {
            if (requesterId == mentorId) throw new ValidationException("You cannot send a learning request to yourself.");
            userDao.findById(mentorId).orElseThrow(() -> new ResourceNotFoundException("Selected mentor not found."));
            skillDao.findById(skillId).orElseThrow(() -> new ResourceNotFoundException("Requested skill not found."));
            boolean teachesSkill = userSkillDao.findByUserId(mentorId).stream()
                    .anyMatch(us -> us.getSkillId() == skillId && "TEACH".equalsIgnoreCase(us.getDirection()));
            if (!teachesSkill) throw new InvalidSkillException("The selected mentor does not currently teach this skill.");

            return requestDao.create(requesterId, mentorId, skillId,
                    ValidationUtil.requireNonBlank(proposedTime, "Proposed session time"),
                    ValidationUtil.requireValidDuration(durationMinutes),
                    ValidationUtil.requireValidMode(mode), note);
        }

        public List<MatchRequest> listRequestsForUser(int userId, String typeFilter) throws SQLException {
            return requestDao.findForUser(userId, typeFilter);
        }

        public Map<String, Object> respondToRequest(int requestId, int actorUserId, String action,
                                                    String scheduledAtOverride, String locationOrLink)
                throws ValidationException, ResourceNotFoundException, AuthorizationException, ConflictException, SQLException {
            String norm = ValidationUtil.requireNonBlank(action, "Action").toUpperCase();
            MatchRequest req = requestDao.findById(requestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Learning request not found."));
            Map<String, Object> result = new LinkedHashMap<>();
            switch (norm) {
                case "ACCEPT":
                    if (req.getMentorId() != actorUserId) throw new AuthorizationException("Only the mentor can accept an incoming learning request.");
                    LearningSession created = requestDao.acceptRequestAndCreateSession(requestId, scheduledAtOverride, locationOrLink);
                    result.put("request", requestDao.findById(requestId).orElse(req));
                    result.put("session", created);
                    return result;
                case "REJECT":
                    if (req.getMentorId() != actorUserId) throw new AuthorizationException("Only the mentor can reject an incoming learning request.");
                    result.put("request", requestDao.updateStatus(requestId, "PENDING", "REJECTED"));
                    return result;
                case "CANCEL":
                    if (req.getRequesterId() != actorUserId) throw new AuthorizationException("Only the student who sent the request can cancel it.");
                    result.put("request", requestDao.updateStatus(requestId, "PENDING", "CANCELLED"));
                    return result;
                default:
                    throw new ValidationException("Action must be ACCEPT, REJECT, or CANCEL.");
            }
        }
    }

    public static class SessionService {
        private final SessionDao sessionDao = new SessionDao();
        private final ReviewDao reviewDao = new ReviewDao();
        private final UserDao userDao = new UserDao();
        private final SkillDao skillDao = new SkillDao();

        public List<LearningSession> listForUser(int userId, String statusFilter) throws SQLException {
            return sessionDao.findForUser(userId, statusFilter);
        }

        public LearningSession scheduleDirectSession(int actorUserId, int learnerId, int mentorId, int skillId,
                                                     String scheduledAt, int durationMinutes, String mode, String locationOrLink)
                throws ValidationException, AuthorizationException, ResourceNotFoundException, SQLException {
            if (actorUserId != learnerId && actorUserId != mentorId) throw new AuthorizationException("You must be a participant in the session.");
            if (learnerId == mentorId) throw new ValidationException("Learner and mentor must be different students.");
            userDao.findById(learnerId).orElseThrow(() -> new ResourceNotFoundException("Learner not found."));
            userDao.findById(mentorId).orElseThrow(() -> new ResourceNotFoundException("Mentor not found."));
            skillDao.findById(skillId).orElseThrow(() -> new ResourceNotFoundException("Skill not found."));
            return sessionDao.createDirectSession(null, learnerId, mentorId, skillId,
                    ValidationUtil.requireNonBlank(scheduledAt, "Scheduled date/time"),
                    ValidationUtil.requireValidDuration(durationMinutes),
                    ValidationUtil.requireValidMode(mode), locationOrLink);
        }

        public LearningSession confirmCompletion(int sessionId, int actorUserId)
                throws SQLException, ResourceNotFoundException, AuthorizationException, InvalidSessionException, InsufficientCreditException {
            return sessionDao.confirmSessionAtomic(sessionId, actorUserId);
        }

        public LearningSession cancelSession(int sessionId, int actorUserId)
                throws SQLException, ResourceNotFoundException, AuthorizationException, InvalidSessionException {
            return sessionDao.cancelSession(sessionId, actorUserId);
        }

        public Review submitReview(int sessionId, int reviewerId, int rating, String comment)
                throws ValidationException, ResourceNotFoundException, AuthorizationException, InvalidSessionException, ConflictException, SQLException {
            if (rating < 1 || rating > 5) throw new ValidationException("Rating must be between 1 and 5 stars.");
            LearningSession session = sessionDao.findById(sessionId, reviewerId)
                    .orElseThrow(() -> new ResourceNotFoundException("Session not found."));
            boolean isLearner = session.getLearnerId() == reviewerId;
            boolean isMentor = session.getMentorId() == reviewerId;
            if (!isLearner && !isMentor) throw new AuthorizationException("Only session participants can submit a review.");
            if (!"COMPLETED".equals(session.getStatus())) throw new InvalidSessionException("Reviews can only be submitted after completion.");
            return reviewDao.create(sessionId, reviewerId, isLearner ? session.getMentorId() : session.getLearnerId(), rating, comment);
        }
    }

    /** Java Lab 7: Streams API analytics & Digital Skill Passport generation. */
    public static class AnalyticsService {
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

            List<String> taughtNames = mySkills.stream().filter(s -> "TEACH".equalsIgnoreCase(s.getDirection()))
                    .map(UserSkill::getSkillName).distinct().collect(Collectors.toList());
            List<String> learnedNames = mySkills.stream().filter(s -> "LEARN".equalsIgnoreCase(s.getDirection()))
                    .map(UserSkill::getSkillName).distinct().collect(Collectors.toList());

            List<LearningSession> taughtSessions = mySessions.stream().filter(s -> s.getMentorId() == userId).collect(Collectors.toList());
            List<LearningSession> learnedSessions = mySessions.stream().filter(s -> s.getLearnerId() == userId).collect(Collectors.toList());

            int teachingMins = taughtSessions.stream().mapToInt(LearningSession::getDurationMinutes).sum();
            int learningMins = learnedSessions.stream().mapToInt(LearningSession::getDurationMinutes).sum();
            double avgRating = Math.round(myReviews.stream().mapToInt(Review::getRating).average().orElse(0.0) * 100.0) / 100.0;

            Map<String, Integer> categoryMinutes = mySessions.stream().collect(Collectors.groupingBy(
                    s -> s.getSkillCategory() != null ? s.getSkillCategory() : "Others",
                    LinkedHashMap::new, Collectors.summingInt(LearningSession::getDurationMinutes)));

            List<SkillPassport.MentorStat> topMentors = userDao.findAll().stream()
                    .filter(u -> u.getCompletedSessionsCount() > 0 || u.getReviewCount() > 0)
                    .sorted(Comparator.comparingDouble(StudentUser::getAverageRating).reversed()
                            .thenComparing(Comparator.comparingInt(StudentUser::getCompletedSessionsCount).reversed()))
                    .limit(5)
                    .map(u -> new SkillPassport.MentorStat(u.getId(), u.getFullName(), u.getDepartment(),
                            u.getAverageRating(), u.getCompletedSessionsCount()))
                    .collect(Collectors.toList());

            List<UserSkill> allTeach = userSkillDao.findAllTeachListings();
            List<LearningSession> allCompleted = sessionDao.findByStatus("COMPLETED");
            Map<String, Long> mentorCounts = allTeach.stream().collect(Collectors.groupingBy(UserSkill::getSkillName, Collectors.counting()));
            Map<String, String> skillCats = allTeach.stream().collect(Collectors.toMap(UserSkill::getSkillName, UserSkill::getSkillCategory, (a, b) -> a));
            Map<String, Long> sessionCounts = allCompleted.stream().collect(Collectors.groupingBy(LearningSession::getSkillName, Collectors.counting()));

            List<SkillPassport.SkillStat> popularSkills = mentorCounts.entrySet().stream()
                    .map(e -> new SkillPassport.SkillStat(e.getKey(), skillCats.getOrDefault(e.getKey(), "Others"),
                            e.getValue(), sessionCounts.getOrDefault(e.getKey(), 0L)))
                    .sorted(Comparator.comparingLong(SkillPassport.SkillStat::getSessionCount).reversed()
                            .thenComparing(Comparator.comparingLong(SkillPassport.SkillStat::getMentorCount).reversed()))
                    .limit(6).collect(Collectors.toList());

            SkillPassport p = new SkillPassport();
            p.setUser(user);
            p.setSkillsTaughtCount(taughtNames.size());
            p.setSkillsLearnedCount(learnedNames.size());
            p.setTaughtSkillNames(taughtNames);
            p.setLearnedSkillNames(learnedNames);
            p.setCompletedTeachingSessions(taughtSessions.size());
            p.setCompletedLearningSessions(learnedSessions.size());
            p.setTotalTeachingMinutes(teachingMins);
            p.setTotalLearningMinutes(learningMins);
            p.setAverageMentorRating(avgRating);
            p.setTotalReviewsReceived(myReviews.size());
            p.setWalletBalance(wallet.getBalance());
            p.setCategoryMinutes(categoryMinutes);
            p.setTopCampusMentors(topMentors);
            p.setPopularCampusSkills(popularSkills);
            p.setBadges(List.of(
                    new SkillPassport.Badge("FIRST_SESSION", "Campus Icebreaker", "Complete your first peer session",
                            (taughtSessions.size() + learnedSessions.size()) >= 1),
                    new SkillPassport.Badge("SKILL_SHARER", "Knowledge Contributor", "List at least 2 skills you can teach",
                            taughtNames.size() >= 2),
                    new SkillPassport.Badge("CURIOUS_LEARNER", "Lifelong Learner", "Add 2+ learning goals and complete a session",
                            learnedNames.size() >= 2 && !learnedSessions.isEmpty()),
                    new SkillPassport.Badge("CENTURY_MENTOR", "60+ Min Mentor", "Teach 60 or more verified Skill Minutes",
                            teachingMins >= 60),
                    new SkillPassport.Badge("TOP_RATED", "Five-Star Peer Mentor", "Maintain 4.5+ average rating with peer reviews",
                            !myReviews.isEmpty() && avgRating >= 4.5)
            ));
            return p;
        }
    }

    /** Java Lab 8: Multithreaded daemon worker tracking upcoming session reminders safely. */
    public static class BackgroundWorkerService {
        private static final BackgroundWorkerService INSTANCE = new BackgroundWorkerService();
        private final SessionDao sessionDao = new SessionDao();
        private final Map<Integer, List<String>> remindersByUser = new ConcurrentHashMap<>();
        private ScheduledExecutorService scheduler;
        private ExecutorService syncExecutor;
        private volatile String lastSyncTimestamp = "Not run yet";
        private volatile int scheduledSessionCount = 0;

        private BackgroundWorkerService() { }
        public static BackgroundWorkerService getInstance() { return INSTANCE; }

        public synchronized void start() {
            if (scheduler != null && !scheduler.isShutdown()) return;
            scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "skillbridge-reminder-scheduler");
                t.setDaemon(true);
                return t;
            });
            syncExecutor = Executors.newFixedThreadPool(2, r -> {
                Thread t = new Thread(r, "skillbridge-sync-worker");
                t.setDaemon(true);
                return t;
            });
            scheduler.scheduleAtFixedRate(this::dispatchReminderRefresh, 2, 60, TimeUnit.SECONDS);
        }

        public void dispatchReminderRefresh() {
            if (syncExecutor != null && !syncExecutor.isShutdown()) syncExecutor.submit(this::refreshUpcomingReminders);
        }

        public synchronized void refreshUpcomingReminders() {
            try {
                List<LearningSession> upcoming = sessionDao.findByStatus("SCHEDULED");
                Map<Integer, List<String>> fresh = new ConcurrentHashMap<>();
                for (LearningSession s : upcoming) {
                    fresh.computeIfAbsent(s.getMentorId(), k -> new ArrayList<>()).add(
                            "Upcoming teaching session: " + s.getSkillName() + " with " + s.getLearnerName() + " at " + s.getScheduledAt());
                    fresh.computeIfAbsent(s.getLearnerId(), k -> new ArrayList<>()).add(
                            "Upcoming learning session: " + s.getSkillName() + " with " + s.getMentorName() + " at " + s.getScheduledAt());
                }
                remindersByUser.clear();
                remindersByUser.putAll(fresh);
                scheduledSessionCount = upcoming.size();
                lastSyncTimestamp = Instant.now().toString();
            } catch (SQLException ignored) { }
        }

        public List<String> getRemindersForUser(int userId) { return new ArrayList<>(remindersByUser.getOrDefault(userId, List.of())); }
        public String getLastSyncTimestamp() { return lastSyncTimestamp; }
        public int getScheduledSessionCount() { return scheduledSessionCount; }

        public synchronized void stop() {
            if (scheduler != null) { scheduler.shutdownNow(); scheduler = null; }
            if (syncExecutor != null) { syncExecutor.shutdownNow(); syncExecutor = null; }
        }
    }
}
