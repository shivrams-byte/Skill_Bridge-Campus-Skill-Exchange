package com.skillbridge.android.model;

import java.io.Serializable;
import java.util.List;

public class MatchRecommendation implements Serializable {
    public StudentUser mentor;
    public UserSkill matchedSkill;
    public List<UserSkill> taughtSkills;
    public List<AvailabilitySlot> availabilitySlots;
    public String strategyName;
    public double matchScore;
    public double skillRelevanceScore;
    public double levelCompatibilityScore;
    public double availabilityOverlapScore;
    public double mentorRatingScore;
    public double averageRating;
    public int reviewCount;
    public int completedTeachingSessions;
    public List<String> reasons;
}
