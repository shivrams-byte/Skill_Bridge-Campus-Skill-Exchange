package com.skillbridge.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Consolidated domain models and generic API wrapper for SkillBridge (Java Labs 1 & 5).
 * Person.java and StudentUser.java remain separate files to showcase inheritance clearly.
 */
public final class DomainModels {

    private DomainModels() {
    }

    public static class Skill {
        private int id;
        private String name;
        private String category;
        private String description;

        public Skill() {
            this(0, "", "Others", "");
        }

        public Skill(String name, String category, String description) {
            this(0, name, category, description);
        }

        public Skill(int id, String name, String category, String description) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.description = description != null ? description : "";
        }

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class UserSkill {
        private int id;
        private int userId;
        private int skillId;
        private String skillName;
        private String skillCategory;
        private String direction;
        private String proficiency;
        private String experienceNotes;
        private String createdAt;

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public int getUserId() { return userId; }
        public void setUserId(int userId) { this.userId = userId; }
        public int getSkillId() { return skillId; }
        public void setSkillId(int skillId) { this.skillId = skillId; }
        public String getSkillName() { return skillName; }
        public void setSkillName(String skillName) { this.skillName = skillName; }
        public String getSkillCategory() { return skillCategory; }
        public void setSkillCategory(String skillCategory) { this.skillCategory = skillCategory; }
        public String getDirection() { return direction; }
        public void setDirection(String direction) { this.direction = direction; }
        public String getProficiency() { return proficiency; }
        public void setProficiency(String proficiency) { this.proficiency = proficiency; }
        public String getExperienceNotes() { return experienceNotes; }
        public void setExperienceNotes(String experienceNotes) { this.experienceNotes = experienceNotes; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class AvailabilitySlot {
        private int id;
        private int userId;
        private String dayOfWeek;
        private String startTime;
        private String endTime;
        private String preferredMode;

        public AvailabilitySlot() { }

        public AvailabilitySlot(int id, int userId, String dayOfWeek, String startTime, String endTime, String preferredMode) {
            this.id = id;
            this.userId = userId;
            this.dayOfWeek = dayOfWeek;
            this.startTime = startTime;
            this.endTime = endTime;
            this.preferredMode = preferredMode;
        }

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public int getUserId() { return userId; }
        public void setUserId(int userId) { this.userId = userId; }
        public String getDayOfWeek() { return dayOfWeek; }
        public void setDayOfWeek(String dayOfWeek) { this.dayOfWeek = dayOfWeek; }
        public String getStartTime() { return startTime; }
        public void setStartTime(String startTime) { this.startTime = startTime; }
        public String getEndTime() { return endTime; }
        public void setEndTime(String endTime) { this.endTime = endTime; }
        public String getPreferredMode() { return preferredMode; }
        public void setPreferredMode(String preferredMode) { this.preferredMode = preferredMode; }
    }

    public static class MatchRequest {
        private int id;
        private int requesterId;
        private String requesterName;
        private String requesterUsn;
        private int mentorId;
        private String mentorName;
        private String mentorUsn;
        private int skillId;
        private String skillName;
        private String skillCategory;
        private String proposedTime;
        private int durationMinutes;
        private String mode;
        private String note;
        private String status;
        private String createdAt;
        private String updatedAt;

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public int getRequesterId() { return requesterId; }
        public void setRequesterId(int requesterId) { this.requesterId = requesterId; }
        public String getRequesterName() { return requesterName; }
        public void setRequesterName(String requesterName) { this.requesterName = requesterName; }
        public String getRequesterUsn() { return requesterUsn; }
        public void setRequesterUsn(String requesterUsn) { this.requesterUsn = requesterUsn; }
        public int getMentorId() { return mentorId; }
        public void setMentorId(int mentorId) { this.mentorId = mentorId; }
        public String getMentorName() { return mentorName; }
        public void setMentorName(String mentorName) { this.mentorName = mentorName; }
        public String getMentorUsn() { return mentorUsn; }
        public void setMentorUsn(String mentorUsn) { this.mentorUsn = mentorUsn; }
        public int getSkillId() { return skillId; }
        public void setSkillId(int skillId) { this.skillId = skillId; }
        public String getSkillName() { return skillName; }
        public void setSkillName(String skillName) { this.skillName = skillName; }
        public String getSkillCategory() { return skillCategory; }
        public void setSkillCategory(String skillCategory) { this.skillCategory = skillCategory; }
        public String getProposedTime() { return proposedTime; }
        public void setProposedTime(String proposedTime) { this.proposedTime = proposedTime; }
        public int getDurationMinutes() { return durationMinutes; }
        public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
        public String getNote() { return note; }
        public void setNote(String note) { this.note = note; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
        public String getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class LearningSession {
        private int id;
        private Integer requestId;
        private int learnerId;
        private String learnerName;
        private int mentorId;
        private String mentorName;
        private int skillId;
        private String skillName;
        private String skillCategory;
        private String scheduledAt;
        private int durationMinutes;
        private String mode;
        private String locationOrLink;
        private String status;
        private boolean learnerConfirmed;
        private boolean mentorConfirmed;
        private boolean creditSettled;
        private boolean userReviewed;
        private String createdAt;
        private String completedAt;

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public Integer getRequestId() { return requestId; }
        public void setRequestId(Integer requestId) { this.requestId = requestId; }
        public int getLearnerId() { return learnerId; }
        public void setLearnerId(int learnerId) { this.learnerId = learnerId; }
        public String getLearnerName() { return learnerName; }
        public void setLearnerName(String learnerName) { this.learnerName = learnerName; }
        public int getMentorId() { return mentorId; }
        public void setMentorId(int mentorId) { this.mentorId = mentorId; }
        public String getMentorName() { return mentorName; }
        public void setMentorName(String mentorName) { this.mentorName = mentorName; }
        public int getSkillId() { return skillId; }
        public void setSkillId(int skillId) { this.skillId = skillId; }
        public String getSkillName() { return skillName; }
        public void setSkillName(String skillName) { this.skillName = skillName; }
        public String getSkillCategory() { return skillCategory; }
        public void setSkillCategory(String skillCategory) { this.skillCategory = skillCategory; }
        public String getScheduledAt() { return scheduledAt; }
        public void setScheduledAt(String scheduledAt) { this.scheduledAt = scheduledAt; }
        public int getDurationMinutes() { return durationMinutes; }
        public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
        public String getLocationOrLink() { return locationOrLink; }
        public void setLocationOrLink(String locationOrLink) { this.locationOrLink = locationOrLink; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public boolean isLearnerConfirmed() { return learnerConfirmed; }
        public void setLearnerConfirmed(boolean learnerConfirmed) { this.learnerConfirmed = learnerConfirmed; }
        public boolean isMentorConfirmed() { return mentorConfirmed; }
        public void setMentorConfirmed(boolean mentorConfirmed) { this.mentorConfirmed = mentorConfirmed; }
        public boolean isCreditSettled() { return creditSettled; }
        public void setCreditSettled(boolean creditSettled) { this.creditSettled = creditSettled; }
        public boolean isUserReviewed() { return userReviewed; }
        public void setUserReviewed(boolean userReviewed) { this.userReviewed = userReviewed; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
        public String getCompletedAt() { return completedAt; }
        public void setCompletedAt(String completedAt) { this.completedAt = completedAt; }
    }

    public static class CreditTransaction {
        private int id;
        private int userId;
        private Integer sessionId;
        private String eventKey;
        private String txType;
        private int amount;
        private int balanceAfter;
        private String description;
        private String createdAt;

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public int getUserId() { return userId; }
        public void setUserId(int userId) { this.userId = userId; }
        public Integer getSessionId() { return sessionId; }
        public void setSessionId(Integer sessionId) { this.sessionId = sessionId; }
        public String getEventKey() { return eventKey; }
        public void setEventKey(String eventKey) { this.eventKey = eventKey; }
        public String getTxType() { return txType; }
        public void setTxType(String txType) { this.txType = txType; }
        public int getAmount() { return amount; }
        public void setAmount(int amount) { this.amount = amount; }
        public int getBalanceAfter() { return balanceAfter; }
        public void setBalanceAfter(int balanceAfter) { this.balanceAfter = balanceAfter; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class CreditWallet {
        private int userId;
        private int balance;
        private int totalEarned;
        private int totalSpent;
        private String updatedAt;
        private List<CreditTransaction> transactions = new ArrayList<>();

        public CreditWallet() { }

        public CreditWallet(int userId, int balance, int totalEarned, int totalSpent, String updatedAt) {
            this.userId = userId;
            this.balance = balance;
            this.totalEarned = totalEarned;
            this.totalSpent = totalSpent;
            this.updatedAt = updatedAt;
        }

        public int getUserId() { return userId; }
        public void setUserId(int userId) { this.userId = userId; }
        public int getBalance() { return balance; }
        public void setBalance(int balance) { this.balance = balance; }
        public int getTotalEarned() { return totalEarned; }
        public void setTotalEarned(int totalEarned) { this.totalEarned = totalEarned; }
        public int getTotalSpent() { return totalSpent; }
        public void setTotalSpent(int totalSpent) { this.totalSpent = totalSpent; }
        public String getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
        public List<CreditTransaction> getTransactions() { return transactions; }
        public void setTransactions(List<CreditTransaction> transactions) {
            this.transactions = transactions != null ? transactions : new ArrayList<>();
        }
    }

    public static class Review {
        private int id;
        private int sessionId;
        private int reviewerId;
        private String reviewerName;
        private int revieweeId;
        private int rating;
        private String comment;
        private String createdAt;

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public int getSessionId() { return sessionId; }
        public void setSessionId(int sessionId) { this.sessionId = sessionId; }
        public int getReviewerId() { return reviewerId; }
        public void setReviewerId(int reviewerId) { this.reviewerId = reviewerId; }
        public String getReviewerName() { return reviewerName; }
        public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }
        public int getRevieweeId() { return revieweeId; }
        public void setRevieweeId(int revieweeId) { this.revieweeId = revieweeId; }
        public int getRating() { return rating; }
        public void setRating(int rating) { this.rating = rating; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class MatchRecommendation {
        private StudentUser mentor;
        private UserSkill matchedSkill;
        private List<UserSkill> taughtSkills = new ArrayList<>();
        private List<AvailabilitySlot> availabilitySlots = new ArrayList<>();
        private String strategyName;
        private double matchScore;
        private double skillRelevanceScore;
        private double levelCompatibilityScore;
        private double availabilityOverlapScore;
        private double mentorRatingScore;
        private double averageRating;
        private int reviewCount;
        private int completedTeachingSessions;
        private List<String> reasons = new ArrayList<>();

        public StudentUser getMentor() { return mentor; }
        public void setMentor(StudentUser mentor) { this.mentor = mentor; }
        public UserSkill getMatchedSkill() { return matchedSkill; }
        public void setMatchedSkill(UserSkill matchedSkill) { this.matchedSkill = matchedSkill; }
        public List<UserSkill> getTaughtSkills() { return taughtSkills; }
        public void setTaughtSkills(List<UserSkill> taughtSkills) { this.taughtSkills = taughtSkills != null ? taughtSkills : new ArrayList<>(); }
        public List<AvailabilitySlot> getAvailabilitySlots() { return availabilitySlots; }
        public void setAvailabilitySlots(List<AvailabilitySlot> availabilitySlots) { this.availabilitySlots = availabilitySlots != null ? availabilitySlots : new ArrayList<>(); }
        public String getStrategyName() { return strategyName; }
        public void setStrategyName(String strategyName) { this.strategyName = strategyName; }
        public double getMatchScore() { return matchScore; }
        public void setMatchScore(double matchScore) { this.matchScore = matchScore; }
        public double getSkillRelevanceScore() { return skillRelevanceScore; }
        public void setSkillRelevanceScore(double skillRelevanceScore) { this.skillRelevanceScore = skillRelevanceScore; }
        public double getLevelCompatibilityScore() { return levelCompatibilityScore; }
        public void setLevelCompatibilityScore(double levelCompatibilityScore) { this.levelCompatibilityScore = levelCompatibilityScore; }
        public double getAvailabilityOverlapScore() { return availabilityOverlapScore; }
        public void setAvailabilityOverlapScore(double availabilityOverlapScore) { this.availabilityOverlapScore = availabilityOverlapScore; }
        public double getMentorRatingScore() { return mentorRatingScore; }
        public void setMentorRatingScore(double mentorRatingScore) { this.mentorRatingScore = mentorRatingScore; }
        public double getAverageRating() { return averageRating; }
        public void setAverageRating(double averageRating) { this.averageRating = averageRating; }
        public int getReviewCount() { return reviewCount; }
        public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }
        public int getCompletedTeachingSessions() { return completedTeachingSessions; }
        public void setCompletedTeachingSessions(int completedTeachingSessions) { this.completedTeachingSessions = completedTeachingSessions; }
        public List<String> getReasons() { return reasons; }
        public void setReasons(List<String> reasons) { this.reasons = reasons != null ? reasons : new ArrayList<>(); }
    }

    public static class SkillPassport {
        private StudentUser user;
        private int skillsTaughtCount;
        private int skillsLearnedCount;
        private List<String> taughtSkillNames = new ArrayList<>();
        private List<String> learnedSkillNames = new ArrayList<>();
        private int completedTeachingSessions;
        private int completedLearningSessions;
        private int totalTeachingMinutes;
        private int totalLearningMinutes;
        private double averageMentorRating;
        private int totalReviewsReceived;
        private int walletBalance;
        private List<Badge> badges = new ArrayList<>();
        private Map<String, Integer> categoryMinutes = new LinkedHashMap<>();
        private List<MentorStat> topCampusMentors = new ArrayList<>();
        private List<SkillStat> popularCampusSkills = new ArrayList<>();

        public static class Badge {
            private String code;
            private String title;
            private String description;
            private boolean earned;

            public Badge() { }
            public Badge(String code, String title, String description, boolean earned) {
                this.code = code;
                this.title = title;
                this.description = description;
                this.earned = earned;
            }

            public String getCode() { return code; }
            public String getTitle() { return title; }
            public String getDescription() { return description; }
            public boolean isEarned() { return earned; }
        }

        public static class MentorStat {
            private int userId;
            private String fullName;
            private String department;
            private double averageRating;
            private int completedSessions;

            public MentorStat() { }
            public MentorStat(int userId, String fullName, String department, double averageRating, int completedSessions) {
                this.userId = userId;
                this.fullName = fullName;
                this.department = department;
                this.averageRating = averageRating;
                this.completedSessions = completedSessions;
            }

            public int getUserId() { return userId; }
            public String getFullName() { return fullName; }
            public String getDepartment() { return department; }
            public double getAverageRating() { return averageRating; }
            public int getCompletedSessions() { return completedSessions; }
        }

        public static class SkillStat {
            private String skillName;
            private String category;
            private long mentorCount;
            private long sessionCount;

            public SkillStat() { }
            public SkillStat(String skillName, String category, long mentorCount, long sessionCount) {
                this.skillName = skillName;
                this.category = category;
                this.mentorCount = mentorCount;
                this.sessionCount = sessionCount;
            }

            public String getSkillName() { return skillName; }
            public String getCategory() { return category; }
            public long getMentorCount() { return mentorCount; }
            public long getSessionCount() { return sessionCount; }
        }

        public StudentUser getUser() { return user; }
        public void setUser(StudentUser user) { this.user = user; }
        public int getSkillsTaughtCount() { return skillsTaughtCount; }
        public void setSkillsTaughtCount(int skillsTaughtCount) { this.skillsTaughtCount = skillsTaughtCount; }
        public int getSkillsLearnedCount() { return skillsLearnedCount; }
        public void setSkillsLearnedCount(int skillsLearnedCount) { this.skillsLearnedCount = skillsLearnedCount; }
        public List<String> getTaughtSkillNames() { return taughtSkillNames; }
        public void setTaughtSkillNames(List<String> taughtSkillNames) { this.taughtSkillNames = taughtSkillNames; }
        public List<String> getLearnedSkillNames() { return learnedSkillNames; }
        public void setLearnedSkillNames(List<String> learnedSkillNames) { this.learnedSkillNames = learnedSkillNames; }
        public int getCompletedTeachingSessions() { return completedTeachingSessions; }
        public void setCompletedTeachingSessions(int completedTeachingSessions) { this.completedTeachingSessions = completedTeachingSessions; }
        public int getCompletedLearningSessions() { return completedLearningSessions; }
        public void setCompletedLearningSessions(int completedLearningSessions) { this.completedLearningSessions = completedLearningSessions; }
        public int getTotalTeachingMinutes() { return totalTeachingMinutes; }
        public void setTotalTeachingMinutes(int totalTeachingMinutes) { this.totalTeachingMinutes = totalTeachingMinutes; }
        public int getTotalLearningMinutes() { return totalLearningMinutes; }
        public void setTotalLearningMinutes(int totalLearningMinutes) { this.totalLearningMinutes = totalLearningMinutes; }
        public double getAverageMentorRating() { return averageMentorRating; }
        public void setAverageMentorRating(double averageMentorRating) { this.averageMentorRating = averageMentorRating; }
        public int getTotalReviewsReceived() { return totalReviewsReceived; }
        public void setTotalReviewsReceived(int totalReviewsReceived) { this.totalReviewsReceived = totalReviewsReceived; }
        public int getWalletBalance() { return walletBalance; }
        public void setWalletBalance(int walletBalance) { this.walletBalance = walletBalance; }
        public List<Badge> getBadges() { return badges; }
        public void setBadges(List<Badge> badges) { this.badges = badges; }
        public Map<String, Integer> getCategoryMinutes() { return categoryMinutes; }
        public void setCategoryMinutes(Map<String, Integer> categoryMinutes) { this.categoryMinutes = categoryMinutes; }
        public List<MentorStat> getTopCampusMentors() { return topCampusMentors; }
        public void setTopCampusMentors(List<MentorStat> topCampusMentors) { this.topCampusMentors = topCampusMentors; }
        public List<SkillStat> getPopularCampusSkills() { return popularCampusSkills; }
        public void setPopularCampusSkills(List<SkillStat> popularCampusSkills) { this.popularCampusSkills = popularCampusSkills; }
    }

    /** Generic API response wrapper (Lab 5 - Generics). */
    public static class ApiResponse<T> {
        private boolean success;
        private String message;
        private T data;
        private String errorCode;
        private String timestamp;

        public ApiResponse() {
            this.timestamp = Instant.now().toString();
        }

        public ApiResponse(boolean success, String message, T data, String errorCode) {
            this.success = success;
            this.message = message;
            this.data = data;
            this.errorCode = errorCode;
            this.timestamp = Instant.now().toString();
        }

        public static <T> ApiResponse<T> ok(T data, String message) {
            return new ApiResponse<>(true, message, data, null);
        }

        public static <T> ApiResponse<T> ok(T data) {
            return ok(data, "Success");
        }

        public static <T> ApiResponse<T> error(String message, String errorCode) {
            return new ApiResponse<>(false, message, null, errorCode);
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public T getData() { return data; }
        public String getErrorCode() { return errorCode; }
        public String getTimestamp() { return timestamp; }
    }
}
