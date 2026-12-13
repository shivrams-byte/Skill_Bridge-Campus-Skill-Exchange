package com.skillbridge.service;

import com.skillbridge.model.AvailabilitySlot;
import com.skillbridge.model.MatchRecommendation;
import com.skillbridge.model.StudentUser;
import com.skillbridge.model.UserSkill;

import java.util.List;

/**
 * Strategy interface for explainable rule-based mentor matching (Java Lab 3 - Interfaces & Polymorphism).
 * Different implementations can adjust component weights or ranking emphasis dynamically at runtime.
 */
public interface MatchStrategy {

    /** Human-readable name of the rule-based matching strategy. */
    String getStrategyName();

    /**
     * Scores a candidate mentor's teaching skill for a specific learner.
     *
     * @return MatchRecommendation with 0-100 component scores, weighted total, and explanations
     */
    MatchRecommendation scoreMentor(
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
    );
}
