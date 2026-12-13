package com.skillbridge.service;

import com.skillbridge.model.AvailabilitySlot;
import com.skillbridge.model.MatchRecommendation;
import com.skillbridge.model.StudentUser;
import com.skillbridge.model.UserSkill;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Default explainable rule-based matching strategy (Module 3 & Lab 3):
 *
 * MATCH SCORE = (0.50 * Skill Relevance)
 *             + (0.20 * Level Compatibility)
 *             + (0.20 * Availability Overlap)
 *             + (0.10 * Mentor Rating)
 *
 * All components are normalized to [0, 100]. This is purely deterministic rule-based scoring.
 */
public class WeightedRuleMatchStrategy implements MatchStrategy {

    private final double skillWeight;
    private final double levelWeight;
    private final double availabilityWeight;
    private final double ratingWeight;
    private final String strategyName;

    public WeightedRuleMatchStrategy() {
        this("Rule-Based Weighted Match (50/20/20/10)", 0.50, 0.20, 0.20, 0.10);
    }

    protected WeightedRuleMatchStrategy(
            String strategyName,
            double skillWeight,
            double levelWeight,
            double availabilityWeight,
            double ratingWeight
    ) {
        this.strategyName = strategyName;
        this.skillWeight = skillWeight;
        this.levelWeight = levelWeight;
        this.availabilityWeight = availabilityWeight;
        this.ratingWeight = ratingWeight;
    }

    @Override
    public String getStrategyName() {
        return strategyName;
    }

    @Override
    public MatchRecommendation scoreMentor(
            StudentUser learner,
            List<UserSkill> learnerWantedSkills,
            List<AvailabilitySlot> learnerSlots,
            StudentUser candidateMentor,
            UserSkill mentorTeachSkill,
            List<UserSkill> mentorAllTeachSkills,
            List<AvailabilitySlot> mentorSlots,
            Integer requestedSkillId,
            String searchQuery,
            String categoryFilter
    ) {
        List<String> reasons = new ArrayList<>();

        double skillRelevance = computeSkillRelevance(
                learnerWantedSkills, mentorTeachSkill, requestedSkillId, searchQuery, categoryFilter, reasons);

        double levelCompatibility = computeLevelCompatibility(
                learnerWantedSkills, mentorTeachSkill, reasons);

        double availabilityOverlap = computeAvailabilityOverlap(
                learnerSlots, mentorSlots, reasons);

        double mentorRatingScore = computeRatingScore(candidateMentor, reasons);

        double total = (skillWeight * skillRelevance)
                + (levelWeight * levelCompatibility)
                + (availabilityWeight * availabilityOverlap)
                + (ratingWeight * mentorRatingScore);

        MatchRecommendation rec = new MatchRecommendation();
        rec.setMentor(sanitizePublicMentor(candidateMentor));
        rec.setMatchedSkill(mentorTeachSkill);
        rec.setTaughtSkills(mentorAllTeachSkills);
        rec.setAvailabilitySlots(mentorSlots);
        rec.setStrategyName(strategyName);
        rec.setSkillRelevanceScore(round1(skillRelevance));
        rec.setLevelCompatibilityScore(round1(levelCompatibility));
        rec.setAvailabilityOverlapScore(round1(availabilityOverlap));
        rec.setMentorRatingScore(round1(mentorRatingScore));
        rec.setMatchScore(round1(total));
        rec.setAverageRating(candidateMentor.getAverageRating());
        rec.setReviewCount(candidateMentor.getReviewCount());
        rec.setCompletedTeachingSessions(candidateMentor.getCompletedSessionsCount());
        rec.setReasons(reasons);
        return rec;
    }

    private double computeSkillRelevance(
            List<UserSkill> learnerWantedSkills,
            UserSkill mentorTeachSkill,
            Integer requestedSkillId,
            String searchQuery,
            String categoryFilter,
            List<String> reasons
    ) {
        if (requestedSkillId != null && requestedSkillId > 0) {
            if (mentorTeachSkill.getSkillId() == requestedSkillId) {
                reasons.add("Teaches exact requested skill: " + mentorTeachSkill.getSkillName());
                return 100.0;
            }
            return 0.0;
        }

        if (searchQuery != null && !searchQuery.isBlank()) {
            String q = searchQuery.trim().toLowerCase();
            String skillLower = mentorTeachSkill.getSkillName().toLowerCase();
            if (skillLower.equals(q)) {
                reasons.add("Exact match for search '" + mentorTeachSkill.getSkillName() + "'");
                return 100.0;
            }
            if (skillLower.contains(q)) {
                reasons.add("Teaches matching skill: " + mentorTeachSkill.getSkillName());
                return 88.0;
            }
            if (mentorTeachSkill.getSkillCategory().toLowerCase().contains(q)) {
                reasons.add("Teaches within matching category " + mentorTeachSkill.getSkillCategory());
                return 65.0;
            }
            return 0.0;
        }

        Optional<UserSkill> wantedMatch = learnerWantedSkills.stream()
                .filter(w -> w.getSkillId() == mentorTeachSkill.getSkillId())
                .findFirst();
        if (wantedMatch.isPresent()) {
            reasons.add("Matches your learning goal: " + mentorTeachSkill.getSkillName());
            return 100.0;
        }

        boolean sameWantedCategory = learnerWantedSkills.stream()
                .anyMatch(w -> w.getSkillCategory().equalsIgnoreCase(mentorTeachSkill.getSkillCategory()));
        if (sameWantedCategory) {
            reasons.add("Related to your target category (" + mentorTeachSkill.getSkillCategory() + ")");
            return 65.0;
        }

        if (categoryFilter != null && !categoryFilter.isBlank() && !categoryFilter.equalsIgnoreCase("All")) {
            if (mentorTeachSkill.getSkillCategory().equalsIgnoreCase(categoryFilter.trim())) {
                reasons.add("Verified mentor in " + mentorTeachSkill.getSkillCategory());
                return 80.0;
            }
            return 0.0;
        }

        reasons.add("Active campus mentor in " + mentorTeachSkill.getSkillName());
        return 50.0;
    }

    private double computeLevelCompatibility(
            List<UserSkill> learnerWantedSkills,
            UserSkill mentorTeachSkill,
            List<String> reasons
    ) {
        int mentorLevel = proficiencyRank(mentorTeachSkill.getProficiency());
        int learnerLevel = learnerWantedSkills.stream()
                .filter(w -> w.getSkillId() == mentorTeachSkill.getSkillId())
                .mapToInt(w -> proficiencyRank(w.getProficiency()))
                .findFirst()
                .orElse(1); // Default learner target baseline: BEGINNER

        int diff = mentorLevel - learnerLevel;
        if (diff >= 2) {
            reasons.add("Proficiency fit: Mentor is " + mentorTeachSkill.getProficiency() + " (strong guidance)");
            return 100.0;
        }
        if (diff == 1) {
            reasons.add("Proficiency fit: Mentor is " + mentorTeachSkill.getProficiency() + " (one tier above yours)");
            return 90.0;
        }
        if (diff == 0) {
            reasons.add("Proficiency fit: Equal " + mentorTeachSkill.getProficiency() + " peer level");
            return 75.0;
        }
        reasons.add("Proficiency note: Mentor is " + mentorTeachSkill.getProficiency() + " vs your higher target");
        return 35.0;
    }

    private double computeAvailabilityOverlap(
            List<AvailabilitySlot> learnerSlots,
            List<AvailabilitySlot> mentorSlots,
            List<String> reasons
    ) {
        if (learnerSlots == null || learnerSlots.isEmpty() || mentorSlots == null || mentorSlots.isEmpty()) {
            reasons.add("Schedule baseline: add availability slots to unlock exact time overlap");
            return 50.0;
        }

        int totalOverlapMinutes = 0;
        List<String> overlapDays = new ArrayList<>();

        for (AvailabilitySlot ls : learnerSlots) {
            for (AvailabilitySlot ms : mentorSlots) {
                if (ls.getDayOfWeek().equalsIgnoreCase(ms.getDayOfWeek())) {
                    int overlap = calculateMinuteOverlap(
                            ls.getStartTime(), ls.getEndTime(),
                            ms.getStartTime(), ms.getEndTime()
                    );
                    if (overlap > 0) {
                        totalOverlapMinutes += overlap;
                        if (!overlapDays.contains(ls.getDayOfWeek())) {
                            overlapDays.add(ls.getDayOfWeek());
                        }
                    }
                }
            }
        }

        if (totalOverlapMinutes <= 0) {
            reasons.add("No overlapping weekly slots found with your current schedule");
            return 0.0;
        }

        String daysSummary = String.join(", ", overlapDays);
        if (totalOverlapMinutes >= 120) {
            reasons.add("Strong schedule overlap (" + totalOverlapMinutes + " min/wk on " + daysSummary + ")");
            return 100.0;
        }
        if (totalOverlapMinutes >= 60) {
            reasons.add("Good schedule overlap (" + totalOverlapMinutes + " min/wk on " + daysSummary + ")");
            return 80.0;
        }
        reasons.add("Partial schedule overlap (" + totalOverlapMinutes + " min/wk on " + daysSummary + ")");
        return 60.0;
    }

    private double computeRatingScore(StudentUser mentor, List<String> reasons) {
        if (mentor.getReviewCount() <= 0 || mentor.getAverageRating() <= 0.0) {
            reasons.add("New campus mentor (starter rating score 70/100)");
            return 70.0;
        }
        double score = Math.min(100.0, Math.max(0.0, (mentor.getAverageRating() / 5.0) * 100.0));
        reasons.add(String.format("Rated %.1f/5.0 across %d peer review(s)",
                mentor.getAverageRating(), mentor.getReviewCount()));
        return score;
    }

    private int proficiencyRank(String proficiency) {
        if ("ADVANCED".equalsIgnoreCase(proficiency)) {
            return 3;
        }
        if ("INTERMEDIATE".equalsIgnoreCase(proficiency)) {
            return 2;
        }
        return 1;
    }

    private int calculateMinuteOverlap(String startA, String endA, String startB, String endB) {
        int sA = toMinutes(startA);
        int eA = toMinutes(endA);
        int sB = toMinutes(startB);
        int eB = toMinutes(endB);
        int overlapStart = Math.max(sA, sB);
        int overlapEnd = Math.min(eA, eB);
        return Math.max(0, overlapEnd - overlapStart);
    }

    private int toMinutes(String hhmm) {
        String[] parts = hhmm.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    private StudentUser sanitizePublicMentor(StudentUser source) {
        StudentUser copy = new StudentUser(
                source.getId(),
                source.getFullName(),
                source.getEmail(),
                source.getUsn(),
                source.getDepartment(),
                source.getSemester(),
                source.getBio(),
                null,
                source.getCreatedAt()
        );
        copy.setAverageRating(source.getAverageRating());
        copy.setReviewCount(source.getReviewCount());
        copy.setCompletedSessionsCount(source.getCompletedSessionsCount());
        return copy;
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
