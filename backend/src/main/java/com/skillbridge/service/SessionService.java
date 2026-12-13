package com.skillbridge.service;

import com.skillbridge.dao.ReviewDao;
import com.skillbridge.dao.SessionDao;
import com.skillbridge.dao.SkillDao;
import com.skillbridge.dao.UserDao;
import com.skillbridge.exception.AuthorizationException;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.InsufficientCreditException;
import com.skillbridge.exception.InvalidSessionException;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.exception.ValidationException;
import com.skillbridge.model.LearningSession;
import com.skillbridge.model.Review;
import com.skillbridge.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

/**
 * Manages learning session scheduling, dual completion confirmation, cancellation, and reviews (Module 4 & 5).
 */
public class SessionService {
    private final SessionDao sessionDao = new SessionDao();
    private final ReviewDao reviewDao = new ReviewDao();
    private final UserDao userDao = new UserDao();
    private final SkillDao skillDao = new SkillDao();

    public List<LearningSession> listForUser(int userId, String statusFilter) throws SQLException {
        return sessionDao.findForUser(userId, statusFilter);
    }

    public LearningSession scheduleDirectSession(
            int actorUserId,
            int learnerId,
            int mentorId,
            int skillId,
            String scheduledAt,
            int durationMinutes,
            String mode,
            String locationOrLink
    ) throws ValidationException, AuthorizationException, ResourceNotFoundException, SQLException {
        if (actorUserId != learnerId && actorUserId != mentorId) {
            throw new AuthorizationException("You must be a participant in the session.");
        }
        if (learnerId == mentorId) {
            throw new ValidationException("Learner and mentor must be different students.");
        }
        userDao.findById(learnerId).orElseThrow(() -> new ResourceNotFoundException("Learner not found."));
        userDao.findById(mentorId).orElseThrow(() -> new ResourceNotFoundException("Mentor not found."));
        skillDao.findById(skillId).orElseThrow(() -> new ResourceNotFoundException("Skill not found."));

        String cleanTime = ValidationUtil.requireNonBlank(scheduledAt, "Scheduled date/time");
        int cleanDuration = ValidationUtil.requireValidDuration(durationMinutes);
        String cleanMode = ValidationUtil.requireValidMode(mode);
        return sessionDao.createDirectSession(
                null, learnerId, mentorId, skillId, cleanTime, cleanDuration, cleanMode, locationOrLink);
    }

    public LearningSession confirmCompletion(int sessionId, int actorUserId)
            throws SQLException, ResourceNotFoundException, AuthorizationException,
                   InvalidSessionException, InsufficientCreditException {
        return sessionDao.confirmSessionAtomic(sessionId, actorUserId);
    }

    public LearningSession cancelSession(int sessionId, int actorUserId)
            throws SQLException, ResourceNotFoundException, AuthorizationException, InvalidSessionException {
        return sessionDao.cancelSession(sessionId, actorUserId);
    }

    public Review submitReview(int sessionId, int reviewerId, int rating, String comment)
            throws ValidationException, ResourceNotFoundException, AuthorizationException,
                   InvalidSessionException, ConflictException, SQLException {
        if (rating < 1 || rating > 5) {
            throw new ValidationException("Rating must be between 1 and 5 stars.");
        }
        LearningSession session = sessionDao.findById(sessionId, reviewerId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found."));

        boolean isLearner = session.getLearnerId() == reviewerId;
        boolean isMentor = session.getMentorId() == reviewerId;
        if (!isLearner && !isMentor) {
            throw new AuthorizationException("Only session participants can submit a review.");
        }
        if (!"COMPLETED".equals(session.getStatus())) {
            throw new InvalidSessionException("Reviews can only be submitted after the session is completed.");
        }

        int revieweeId = isLearner ? session.getMentorId() : session.getLearnerId();
        return reviewDao.create(sessionId, reviewerId, revieweeId, rating, comment);
    }
}
