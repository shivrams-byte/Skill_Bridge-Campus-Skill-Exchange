package com.skillbridge.service;

import com.skillbridge.dao.UserAndSkillDaos.AvailabilityDao;
import com.skillbridge.dao.UserAndSkillDaos.UserDao;
import com.skillbridge.dao.UserAndSkillDaos.UserSkillDao;
import com.skillbridge.exception.SkillBridgeException.ResourceNotFoundException;
import com.skillbridge.model.DomainModels.AvailabilitySlot;
import com.skillbridge.model.DomainModels.MatchRecommendation;
import com.skillbridge.model.DomainModels.UserSkill;
import com.skillbridge.model.StudentUser;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
 * Smart Rule-Based Mentor Matching Service & polymorphic MatchStrategy implementations
 * (Module 3 & Java Labs 3, 5, 6, 7, 8).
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

        MatchStrategy strategy = selectStrategy(strategyKey);

        List<UserSkill> learnerWantedSkills = userSkillDao.findByUserId(learnerUserId).stream()
                .filter(us -> "LEARN".equalsIgnoreCase(us.getDirection()))
                .collect(Collectors.toList());
        List<AvailabilitySlot> learnerSlots = availabilityDao.findByUserId(learnerUserId);

        Map<Integer, StudentUser> usersById = new HashMap<>();
        for (StudentUser u : userDao.findAll()) {
            usersById.put(u.getId(), u);
        }

        List<UserSkill> allTeachListings = userSkillDao.findAllTeachListings();
        Map<Integer, List<UserSkill>> teachByUser = new HashMap<>();
        for (UserSkill us : allTeachListings) {
            teachByUser.computeIfAbsent(us.getUserId(), k -> new ArrayList<>()).add(us);
        }

        Map<Integer, List<AvailabilitySlot>> slotsByUser = new HashMap<>();
        for (AvailabilitySlot slot : availabilityDao.findAll()) {
            slotsByUser.computeIfAbsent(slot.getUserId(), k -> new ArrayList<>()).add(slot);
        }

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

        List<UserSkill> candidateListings = allTeachListings.stream()
                .filter(notSameUser.and(matchesSkillId).and(matchesCategory).and(matchesProficiency))
                .collect(Collectors.toList());

        List<Callable<MatchRecommendation>> tasks = new ArrayList<>();
        for (UserSkill mentorSkill : candidateListings) {
            StudentUser candidateMentor = usersById.get(mentorSkill.getUserId());
            if (candidateMentor == null) continue;
            tasks.add(() -> strategy.scoreMentor(
                    learner, learnerWantedSkills, learnerSlots, candidateMentor, mentorSkill,
                    teachByUser.getOrDefault(candidateMentor.getId(), List.of()),
                    slotsByUser.getOrDefault(candidateMentor.getId(), List.of()),
                    requestedSkillId, searchQuery, categoryFilter
            ));
        }

        List<MatchRecommendation> rawScored = new ArrayList<>();
        try {
            for (Future<MatchRecommendation> f : scoringExecutor.invokeAll(tasks)) {
                rawScored.add(f.get());
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Matching computation was interrupted", ex);
        } catch (ExecutionException ex) {
            throw new IllegalStateException("Error while scoring mentor recommendations", ex.getCause());
        }

        Predicate<MatchRecommendation> relevantMatch = rec -> rec.getSkillRelevanceScore() > 0.0;
        Function<MatchRecommendation, String> scoreSummaryFormatter = rec ->
                String.format("Formula score %.1f%% (Skill %.0f, Level %.0f, Schedule %.0f, Rating %.0f)",
                        rec.getMatchScore(), rec.getSkillRelevanceScore(), rec.getLevelCompatibilityScore(),
                        rec.getAvailabilityOverlapScore(), rec.getMentorRatingScore());
        Consumer<MatchRecommendation> attachFormulaNote = rec ->
                rec.getReasons().add(scoreSummaryFormatter.apply(rec));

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

    /** Default rule-based strategy: 0.50*Skill + 0.20*Level + 0.20*Availability + 0.10*Rating. */
    public static class WeightedRuleMatchStrategy implements MatchStrategy {
        private final double skillWeight;
        private final double levelWeight;
        private final double availabilityWeight;
        private final double ratingWeight;
        private final String strategyName;

        public WeightedRuleMatchStrategy() {
            this("Rule-Based Weighted Match (50/20/20/10)", 0.50, 0.20, 0.20, 0.10);
        }

        protected WeightedRuleMatchStrategy(String strategyName, double skillWeight, double levelWeight,
                                            double availabilityWeight, double ratingWeight) {
            this.strategyName = strategyName;
            this.skillWeight = skillWeight;
            this.levelWeight = levelWeight;
            this.availabilityWeight = availabilityWeight;
            this.ratingWeight = ratingWeight;
        }

        @Override
        public String getStrategyName() { return strategyName; }

        @Override
        public MatchRecommendation scoreMentor(
                StudentUser learner, List<UserSkill> learnerWantedSkills, List<AvailabilitySlot> learnerSlots,
                StudentUser candidateMentor, UserSkill mentorTeachSkill, List<UserSkill> mentorAllTeachSkills,
                List<AvailabilitySlot> mentorSlots, Integer requestedSkillId, String searchQuery, String categoryFilter
        ) {
            List<String> reasons = new ArrayList<>();
            double skillRel = computeSkillRelevance(learnerWantedSkills, mentorTeachSkill, requestedSkillId, searchQuery, categoryFilter, reasons);
            double levelComp = computeLevelCompatibility(learnerWantedSkills, mentorTeachSkill, reasons);
            double availOverlap = computeAvailabilityOverlap(learnerSlots, mentorSlots, reasons);
            double ratingScore = computeRatingScore(candidateMentor, reasons);
            double total = (skillWeight * skillRel) + (levelWeight * levelComp)
                    + (availabilityWeight * availOverlap) + (ratingWeight * ratingScore);

            MatchRecommendation rec = new MatchRecommendation();
            rec.setMentor(sanitizePublicMentor(candidateMentor));
            rec.setMatchedSkill(mentorTeachSkill);
            rec.setTaughtSkills(mentorAllTeachSkills);
            rec.setAvailabilitySlots(mentorSlots);
            rec.setStrategyName(strategyName);
            rec.setSkillRelevanceScore(round1(skillRel));
            rec.setLevelCompatibilityScore(round1(levelComp));
            rec.setAvailabilityOverlapScore(round1(availOverlap));
            rec.setMentorRatingScore(round1(ratingScore));
            rec.setMatchScore(round1(total));
            rec.setAverageRating(candidateMentor.getAverageRating());
            rec.setReviewCount(candidateMentor.getReviewCount());
            rec.setCompletedTeachingSessions(candidateMentor.getCompletedSessionsCount());
            rec.setReasons(reasons);
            return rec;
        }

        private double computeSkillRelevance(List<UserSkill> wanted, UserSkill teach, Integer reqSkillId,
                                             String query, String catFilter, List<String> reasons) {
            if (reqSkillId != null && reqSkillId > 0) {
                if (teach.getSkillId() == reqSkillId) {
                    reasons.add("Teaches exact requested skill: " + teach.getSkillName());
                    return 100.0;
                }
                return 0.0;
            }
            if (query != null && !query.isBlank()) {
                String q = query.trim().toLowerCase();
                String skillLower = teach.getSkillName().toLowerCase();
                if (skillLower.equals(q)) {
                    reasons.add("Exact match for search '" + teach.getSkillName() + "'");
                    return 100.0;
                }
                if (skillLower.contains(q)) {
                    reasons.add("Teaches matching skill: " + teach.getSkillName());
                    return 88.0;
                }
                if (teach.getSkillCategory().toLowerCase().contains(q)) {
                    reasons.add("Teaches within matching category " + teach.getSkillCategory());
                    return 65.0;
                }
                return 0.0;
            }
            Optional<UserSkill> wantedMatch = wanted.stream().filter(w -> w.getSkillId() == teach.getSkillId()).findFirst();
            if (wantedMatch.isPresent()) {
                reasons.add("Matches your learning goal: " + teach.getSkillName());
                return 100.0;
            }
            if (wanted.stream().anyMatch(w -> w.getSkillCategory().equalsIgnoreCase(teach.getSkillCategory()))) {
                reasons.add("Related to your target category (" + teach.getSkillCategory() + ")");
                return 65.0;
            }
            if (catFilter != null && !catFilter.isBlank() && !catFilter.equalsIgnoreCase("All")) {
                if (teach.getSkillCategory().equalsIgnoreCase(catFilter.trim())) {
                    reasons.add("Verified mentor in " + teach.getSkillCategory());
                    return 80.0;
                }
                return 0.0;
            }
            reasons.add("Active campus mentor in " + teach.getSkillName());
            return 50.0;
        }

        private double computeLevelCompatibility(List<UserSkill> wanted, UserSkill teach, List<String> reasons) {
            int mentorLvl = rank(teach.getProficiency());
            int learnerLvl = wanted.stream().filter(w -> w.getSkillId() == teach.getSkillId())
                    .mapToInt(w -> rank(w.getProficiency())).findFirst().orElse(1);
            int diff = mentorLvl - learnerLvl;
            if (diff >= 2) { reasons.add("Proficiency fit: Mentor is " + teach.getProficiency() + " (strong guidance)"); return 100.0; }
            if (diff == 1) { reasons.add("Proficiency fit: Mentor is " + teach.getProficiency() + " (one tier above yours)"); return 90.0; }
            if (diff == 0) { reasons.add("Proficiency fit: Equal " + teach.getProficiency() + " peer level"); return 75.0; }
            reasons.add("Proficiency note: Mentor is " + teach.getProficiency() + " vs your higher target");
            return 35.0;
        }

        private double computeAvailabilityOverlap(List<AvailabilitySlot> learnerSlots, List<AvailabilitySlot> mentorSlots, List<String> reasons) {
            if (learnerSlots == null || learnerSlots.isEmpty() || mentorSlots == null || mentorSlots.isEmpty()) {
                reasons.add("Schedule baseline: add availability slots to unlock exact time overlap");
                return 50.0;
            }
            int overlapMins = 0;
            List<String> days = new ArrayList<>();
            for (AvailabilitySlot ls : learnerSlots) {
                for (AvailabilitySlot ms : mentorSlots) {
                    if (ls.getDayOfWeek().equalsIgnoreCase(ms.getDayOfWeek())) {
                        int overlap = Math.max(0, Math.min(toMins(ls.getEndTime()), toMins(ms.getEndTime()))
                                - Math.max(toMins(ls.getStartTime()), toMins(ms.getStartTime())));
                        if (overlap > 0) {
                            overlapMins += overlap;
                            if (!days.contains(ls.getDayOfWeek())) days.add(ls.getDayOfWeek());
                        }
                    }
                }
            }
            if (overlapMins <= 0) { reasons.add("No overlapping weekly slots found with your current schedule"); return 0.0; }
            String dayStr = String.join(", ", days);
            if (overlapMins >= 120) { reasons.add("Strong schedule overlap (" + overlapMins + " min/wk on " + dayStr + ")"); return 100.0; }
            if (overlapMins >= 60) { reasons.add("Good schedule overlap (" + overlapMins + " min/wk on " + dayStr + ")"); return 80.0; }
            reasons.add("Partial schedule overlap (" + overlapMins + " min/wk on " + dayStr + ")");
            return 60.0;
        }

        private double computeRatingScore(StudentUser mentor, List<String> reasons) {
            if (mentor.getReviewCount() <= 0 || mentor.getAverageRating() <= 0.0) {
                reasons.add("New campus mentor (starter rating score 70/100)");
                return 70.0;
            }
            double score = Math.min(100.0, Math.max(0.0, (mentor.getAverageRating() / 5.0) * 100.0));
            reasons.add(String.format("Rated %.1f/5.0 across %d peer review(s)", mentor.getAverageRating(), mentor.getReviewCount()));
            return score;
        }

        private int rank(String p) { return "ADVANCED".equalsIgnoreCase(p) ? 3 : "INTERMEDIATE".equalsIgnoreCase(p) ? 2 : 1; }
        private int toMins(String hhmm) { String[] parts = hhmm.split(":"); return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]); }
        private double round1(double value) { return Math.round(value * 10.0) / 10.0; }

        private StudentUser sanitizePublicMentor(StudentUser s) {
            StudentUser copy = new StudentUser(s.getId(), s.getFullName(), s.getEmail(), s.getUsn(),
                    s.getDepartment(), s.getSemester(), s.getBio(), null, s.getCreatedAt());
            copy.setAverageRating(s.getAverageRating());
            copy.setReviewCount(s.getReviewCount());
            copy.setCompletedSessionsCount(s.getCompletedSessionsCount());
            return copy;
        }
    }

    /** Alternative MatchStrategy prioritizing schedule overlap (Lab 3 polymorphism). */
    public static class AvailabilityFirstMatchStrategy extends WeightedRuleMatchStrategy {
        public AvailabilityFirstMatchStrategy() {
            super("Availability-First Rule Match (40/15/35/10)", 0.40, 0.15, 0.35, 0.10);
        }
    }
}
