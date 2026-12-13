package com.skillbridge.service;

import com.skillbridge.model.DomainModels.AvailabilitySlot;
import com.skillbridge.model.DomainModels.MatchRecommendation;
import com.skillbridge.model.DomainModels.UserSkill;
import com.skillbridge.model.StudentUser;

import java.util.List;

/**
 * Strategy interface for explainable rule-based mentor matching (Java Lab 3 - Interfaces & Polymorphism).
 */
public interface MatchStrategy {
    String getStrategyName();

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
