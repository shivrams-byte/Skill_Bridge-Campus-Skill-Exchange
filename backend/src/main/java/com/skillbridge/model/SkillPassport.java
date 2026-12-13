package com.skillbridge.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Digital Skill Passport & Campus Learning Analytics summary (Module 6 & Lab 7 Streams API).
 */
public class SkillPassport {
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

        public Badge() {
        }

        public Badge(String code, String title, String description, boolean earned) {
            this.code = code;
            this.title = title;
            this.description = description;
            this.earned = earned;
        }

        public String getCode() {
            return code;
        }

        public String getTitle() {
            return title;
        }

        public String getDescription() {
            return description;
        }

        public boolean isEarned() {
            return earned;
        }
    }

    public static class MentorStat {
        private int userId;
        private String fullName;
        private String department;
        private double averageRating;
        private int completedSessions;

        public MentorStat() {
        }

        public MentorStat(int userId, String fullName, String department, double averageRating, int completedSessions) {
            this.userId = userId;
            this.fullName = fullName;
            this.department = department;
            this.averageRating = averageRating;
            this.completedSessions = completedSessions;
        }

        public int getUserId() {
            return userId;
        }

        public String getFullName() {
            return fullName;
        }

        public String getDepartment() {
            return department;
        }

        public double getAverageRating() {
            return averageRating;
        }

        public int getCompletedSessions() {
            return completedSessions;
        }
    }

    public static class SkillStat {
        private String skillName;
        private String category;
        private long mentorCount;
        private long sessionCount;

        public SkillStat() {
        }

        public SkillStat(String skillName, String category, long mentorCount, long sessionCount) {
            this.skillName = skillName;
            this.category = category;
            this.mentorCount = mentorCount;
            this.sessionCount = sessionCount;
        }

        public String getSkillName() {
            return skillName;
        }

        public String getCategory() {
            return category;
        }

        public long getMentorCount() {
            return mentorCount;
        }

        public long getSessionCount() {
            return sessionCount;
        }
    }

    public StudentUser getUser() {
        return user;
    }

    public void setUser(StudentUser user) {
        this.user = user;
    }

    public int getSkillsTaughtCount() {
        return skillsTaughtCount;
    }

    public void setSkillsTaughtCount(int skillsTaughtCount) {
        this.skillsTaughtCount = skillsTaughtCount;
    }

    public int getSkillsLearnedCount() {
        return skillsLearnedCount;
    }

    public void setSkillsLearnedCount(int skillsLearnedCount) {
        this.skillsLearnedCount = skillsLearnedCount;
    }

    public List<String> getTaughtSkillNames() {
        return taughtSkillNames;
    }

    public void setTaughtSkillNames(List<String> taughtSkillNames) {
        this.taughtSkillNames = taughtSkillNames;
    }

    public List<String> getLearnedSkillNames() {
        return learnedSkillNames;
    }

    public void setLearnedSkillNames(List<String> learnedSkillNames) {
        this.learnedSkillNames = learnedSkillNames;
    }

    public int getCompletedTeachingSessions() {
        return completedTeachingSessions;
    }

    public void setCompletedTeachingSessions(int completedTeachingSessions) {
        this.completedTeachingSessions = completedTeachingSessions;
    }

    public int getCompletedLearningSessions() {
        return completedLearningSessions;
    }

    public void setCompletedLearningSessions(int completedLearningSessions) {
        this.completedLearningSessions = completedLearningSessions;
    }

    public int getTotalTeachingMinutes() {
        return totalTeachingMinutes;
    }

    public void setTotalTeachingMinutes(int totalTeachingMinutes) {
        this.totalTeachingMinutes = totalTeachingMinutes;
    }

    public int getTotalLearningMinutes() {
        return totalLearningMinutes;
    }

    public void setTotalLearningMinutes(int totalLearningMinutes) {
        this.totalLearningMinutes = totalLearningMinutes;
    }

    public double getAverageMentorRating() {
        return averageMentorRating;
    }

    public void setAverageMentorRating(double averageMentorRating) {
        this.averageMentorRating = averageMentorRating;
    }

    public int getTotalReviewsReceived() {
        return totalReviewsReceived;
    }

    public void setTotalReviewsReceived(int totalReviewsReceived) {
        this.totalReviewsReceived = totalReviewsReceived;
    }

    public int getWalletBalance() {
        return walletBalance;
    }

    public void setWalletBalance(int walletBalance) {
        this.walletBalance = walletBalance;
    }

    public List<Badge> getBadges() {
        return badges;
    }

    public void setBadges(List<Badge> badges) {
        this.badges = badges;
    }

    public Map<String, Integer> getCategoryMinutes() {
        return categoryMinutes;
    }

    public void setCategoryMinutes(Map<String, Integer> categoryMinutes) {
        this.categoryMinutes = categoryMinutes;
    }

    public List<MentorStat> getTopCampusMentors() {
        return topCampusMentors;
    }

    public void setTopCampusMentors(List<MentorStat> topCampusMentors) {
        this.topCampusMentors = topCampusMentors;
    }

    public List<SkillStat> getPopularCampusSkills() {
        return popularCampusSkills;
    }

    public void setPopularCampusSkills(List<SkillStat> popularCampusSkills) {
        this.popularCampusSkills = popularCampusSkills;
    }
}
