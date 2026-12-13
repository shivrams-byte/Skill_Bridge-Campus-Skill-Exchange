package com.skillbridge.service;

import com.skillbridge.dao.AvailabilityDao;
import com.skillbridge.dao.UserDao;
import com.skillbridge.dao.UserSkillDao;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.model.AvailabilitySlot;
import com.skillbridge.model.MatchRecommendation;
import com.skillbridge.model.StudentUser;
import com.skillbridge.model.UserSkill;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Smart Rule-Based Skill Matching Service (Module 3 & Java Labs 3, 5, 6, 7, 8).
 * Combines MatchStrategy polymorphism, Generics/Collections, Functional interfaces,
 * Streams API, and an ExecutorService worker pool for parallel scoring.
 */
public class MatchingService {
    private final UserDao userDao = new UserDao();
    private final UserSkillDao userSkillDao = new UserSkillDao();
    private final AvailabilityDao availabilityDao = new AvailabilityDao();
    private final ExecutorService scoringExecutor = Executors.newFixedThreadPool(4);

    public List<MatchRecommendation> findRecommendations(
            int learnerUserId,
            Integer requestedSkillId,
            String searchQuery,
            String categoryFilter,
            String proficiencyFilter,
            String strategyKey
    ) throws SQLException, ResourceNotFoundException {
        StudentUser learner = userDao.findById(learnerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));

        // Polymorphic strategy selection via MatchStrategy interface (Lab 3)
        MatchStrategy strategy = selectStrategy(strategyKey);

        List<UserSkill> learnerSkills = userSkillDao.findByUserId(learnerUserId);
        List<UserSkill> learnerWantedSkills = learnerSkills.stream()
                .filter(us -> "LEARN".equalsIgnoreCase(us.getDirection()))
                .collect(Collectors.toList());
        List<AvailabilitySlot> learnerSlots = availabilityDao.findByUserId(learnerUserId);

        // Lab 5: Generics and Collections (Map, List, Set)
        List<StudentUser> allUsers = userDao.findAll();
        Map<Integer, StudentUser> usersById = new HashMap<>();
        for (StudentUser u : allUsers) {
            usersById.put(u.getId(), u);
        }

        List<UserSkill> allTeachListings = userSkillDao.findAllTeachListings();
        Map<Integer, List<UserSkill>> teachByUser = new HashMap<>();
        for (UserSkill us : allTeachListings) {
            teachByUser.computeIfAbsent(us.getUserId(), k -> new ArrayList<>()).add(us);
        }

        List<AvailabilitySlot> allAvailability = availabilityDao.findAll();
        Map<Integer, List<AvailabilitySlot>> slotsByUser = new HashMap<>();
        for (AvailabilitySlot slot : allAvailability) {
            slotsByUser.computeIfAbsent(slot.getUserId(), k -> new ArrayList<>()).add(slot);
        }

        // Lab 6: Functional Programming (Predicate, Function, Consumer)
        Predicate<UserSkill> notSameUser = us -> us.getUserId() != learnerUserId;
        Predicate<UserSkill> matchesSkillId = us ->
                requestedSkillId == null || requestedSkillId <= 0 || us.getSkillId() == requestedSkillId;
        Predicate<UserSkill> matchesCategory = us ->
                categoryFilter == null || categoryFilter.isBlank()
                        || "All".equalsIgnoreCase(categoryFilter.trim())
                        || us.getSkillCategory().equalsIgnoreCase(categoryFilter.trim());
        Predicate<UserSkill> matchesProficiency = us ->
                proficiencyFilter == null || proficiencyFilter.isBlank()
                        || "All".equalsIgnoreCase(proficiencyFilter.trim())
                        || us.getProficiency().equalsIgnoreCase(proficiencyFilter.trim());

        Predicate<UserSkill> candidateFilter = notSameUser
                .and(matchesSkillId)
                .and(matchesCategory)
                .and(matchesProficiency);

        List<UserSkill> candidateListings = allTeachListings.stream()
                .filter(candidateFilter)
                .collect(Collectors.toList());

        // Lab 8: Parallel scoring across candidate teach listings via ExecutorService
        List<Callable<MatchRecommendation>> tasks = new ArrayList<>();
        for (UserSkill mentorSkill : candidateListings) {
            StudentUser candidateMentor = usersById.get(mentorSkill.getUserId());
            if (candidateMentor == null) {
                continue;
            }
            tasks.add(() -> strategy.scoreMentor(
                    learner,
                    learnerWantedSkills,
                    learnerSlots,
                    candidateMentor,
                    mentorSkill,
                    teachByUser.getOrDefault(candidateMentor.getId(), List.of()),
                    slotsByUser.getOrDefault(candidateMentor.getId(), List.of()),
                    requestedSkillId,
                    searchQuery,
                    categoryFilter
            ));
        }

        List<MatchRecommendation> rawScored = new ArrayList<>();
        try {
            List<Future<MatchRecommendation>> futures = scoringExecutor.invokeAll(tasks);
            for (Future<MatchRecommendation> future : futures) {
                rawScored.add(future.get());
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Matching computation was interrupted", ex);
        } catch (ExecutionException ex) {
            throw new IllegalStateException("Error while scoring mentor recommendations", ex.getCause());
        }

        // Predicate filtering out zero-relevance results when searching/filtering by skill
        Predicate<MatchRecommendation> relevantMatch = rec -> rec.getSkillRelevanceScore() > 0.0;
        Function<MatchRecommendation, String> scoreSummaryFormatter = rec ->
                String.format("Formula score %.1f%% (Skill %.0f, Level %.0f, Schedule %.0f, Rating %.0f)",
                        rec.getMatchScore(),
                        rec.getSkillRelevanceScore(),
                        rec.getLevelCompatibilityScore(),
                        rec.getAvailabilityOverlapScore(),
                        rec.getMentorRatingScore());
        Consumer<MatchRecommendation> attachFormulaNote = rec ->
                rec.getReasons().add(scoreSummaryFormatter.apply(rec));

        // Sort highest score first, keep best-matching skill card per mentor (Set tracks seen mentorIds)
        List<MatchRecommendation> sorted = rawScored.stream()
                .filter(relevantMatch)
                .sorted(Comparator
                        .comparingDouble(MatchRecommendation::getMatchScore).reversed()
                        .thenComparing(Comparator.comparingDouble(MatchRecommendation::getAverageRating).reversed())
                        .thenComparing(Comparator.comparingInt(MatchRecommendation::getCompletedTeachingSessions).reversed()))
                .collect(Collectors.toList());

        Set<Integer> seenMentorIds = new HashSet<>();
        List<MatchRecommendation> deduplicated = new ArrayList<>();
        for (MatchRecommendation rec : sorted) {
            if (seenMentorIds.add(rec.getMentor().getId())) {
                attachFormulaNote.accept(rec);
                deduplicated.add(rec);
            }
        }
        return deduplicated;
    }

    public MatchStrategy selectStrategy(String strategyKey) {
        if ("availability".equalsIgnoreCase(strategyKey)) {
            return new AvailabilityFirstMatchStrategy();
        }
        return new WeightedRuleMatchStrategy();
    }

    public void shutdown() {
        scoringExecutor.shutdownNow();
    }
}
