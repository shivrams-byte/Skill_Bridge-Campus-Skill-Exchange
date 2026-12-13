package com.skillbridge.service;

import com.skillbridge.dao.MatchRequestDao;
import com.skillbridge.dao.SkillDao;
import com.skillbridge.dao.UserDao;
import com.skillbridge.dao.UserSkillDao;
import com.skillbridge.exception.AuthorizationException;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.InvalidSkillException;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.exception.ValidationException;
import com.skillbridge.model.LearningSession;
import com.skillbridge.model.MatchRequest;
import com.skillbridge.model.UserSkill;
import com.skillbridge.util.ValidationUtil;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles sending, listing, accepting, rejecting, and cancelling peer learning requests (Module 4).
 */
public class RequestService {
    private final MatchRequestDao requestDao = new MatchRequestDao();
    private final UserDao userDao = new UserDao();
    private final SkillDao skillDao = new SkillDao();
    private final UserSkillDao userSkillDao = new UserSkillDao();

    public MatchRequest createRequest(
            int requesterId,
            int mentorId,
            int skillId,
            String proposedTime,
            int durationMinutes,
            String mode,
            String note
    ) throws ValidationException, ResourceNotFoundException, InvalidSkillException, SQLException {
        if (requesterId == mentorId) {
            throw new ValidationException("You cannot send a learning request to yourself.");
        }
        userDao.findById(mentorId).orElseThrow(() -> new ResourceNotFoundException("Selected mentor not found."));
        skillDao.findById(skillId).orElseThrow(() -> new ResourceNotFoundException("Requested skill not found."));

        // Verify the selected mentor actually lists this skill under TEACH
        List<UserSkill> mentorSkills = userSkillDao.findByUserId(mentorId);
        boolean teachesSkill = mentorSkills.stream()
                .anyMatch(us -> us.getSkillId() == skillId && "TEACH".equalsIgnoreCase(us.getDirection()));
        if (!teachesSkill) {
            throw new InvalidSkillException("The selected mentor does not currently teach this skill.");
        }

        String cleanTime = ValidationUtil.requireNonBlank(proposedTime, "Proposed session time");
        int cleanDuration = ValidationUtil.requireValidDuration(durationMinutes);
        String cleanMode = ValidationUtil.requireValidMode(mode);

        return requestDao.create(requesterId, mentorId, skillId, cleanTime, cleanDuration, cleanMode, note);
    }

    public List<MatchRequest> listRequestsForUser(int userId, String typeFilter) throws SQLException {
        return requestDao.findForUser(userId, typeFilter);
    }

    public Map<String, Object> respondToRequest(
            int requestId,
            int actorUserId,
            String action,
            String scheduledAtOverride,
            String locationOrLink
    ) throws ValidationException, ResourceNotFoundException, AuthorizationException, ConflictException, SQLException {
        String normalizedAction = ValidationUtil.requireNonBlank(action, "Action").toUpperCase();
        MatchRequest req = requestDao.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Learning request not found."));

        Map<String, Object> result = new LinkedHashMap<>();
        switch (normalizedAction) {
            case "ACCEPT":
                if (req.getMentorId() != actorUserId) {
                    throw new AuthorizationException("Only the mentor can accept an incoming learning request.");
                }
                LearningSession createdSession = requestDao.acceptRequestAndCreateSession(
                        requestId, scheduledAtOverride, locationOrLink);
                MatchRequest accepted = requestDao.findById(requestId).orElse(req);
                result.put("request", accepted);
                result.put("session", createdSession);
                return result;

            case "REJECT":
                if (req.getMentorId() != actorUserId) {
                    throw new AuthorizationException("Only the mentor can reject an incoming learning request.");
                }
                MatchRequest rejected = requestDao.updateStatus(requestId, "PENDING", "REJECTED");
                result.put("request", rejected);
                return result;

            case "CANCEL":
                if (req.getRequesterId() != actorUserId) {
                    throw new AuthorizationException("Only the student who sent the request can cancel it.");
                }
                MatchRequest cancelled = requestDao.updateStatus(requestId, "PENDING", "CANCELLED");
                result.put("request", cancelled);
                return result;

            default:
                throw new ValidationException("Action must be ACCEPT, REJECT, or CANCEL.");
        }
    }
}
