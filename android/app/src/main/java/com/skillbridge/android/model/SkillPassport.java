package com.skillbridge.android.model;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

public class SkillPassport implements Serializable {
    public StudentUser user;
    public int skillsTaughtCount;
    public int skillsLearnedCount;
    public List<String> taughtSkillNames;
    public List<String> learnedSkillNames;
    public int completedTeachingSessions;
    public int completedLearningSessions;
    public int totalTeachingMinutes;
    public int totalLearningMinutes;
    public double averageMentorRating;
    public int totalReviewsReceived;
    public int walletBalance;
    public List<Badge> badges;
    public Map<String, Integer> categoryMinutes;
    public List<MentorStat> topCampusMentors;
    public List<SkillStat> popularCampusSkills;

    public static class Badge implements Serializable {
        public String code;
        public String title;
        public String description;
        public boolean earned;
    }

    public static class MentorStat implements Serializable {
        public int userId;
        public String fullName;
        public String department;
        public double averageRating;
        public int completedSessions;
    }

    public static class SkillStat implements Serializable {
        public String skillName;
        public String category;
        public long mentorCount;
        public long sessionCount;
    }
}
