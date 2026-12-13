package com.skillbridge.servlet;

import com.google.gson.JsonObject;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.exception.ValidationException;
import com.skillbridge.model.LearningSession;
import com.skillbridge.model.Review;
import com.skillbridge.service.BackgroundWorkerService;
import com.skillbridge.service.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Learning Sessions Servlet handling /api/sessions, /confirm, /cancel, and /review (Modules 4, 5 & Lab 12).
 */
public class SessionServlet extends BaseJsonServlet {
    private final SessionService sessionService = new SessionService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String status = req.getParameter("status");
            List<LearningSession> sessions = sessionService.listForUser(authUserId, status);
            writeOk(resp, HttpServletResponse.SC_OK, sessions, "Sessions loaded.");
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] segments = getPathSegments(req);

            if (segments.length == 0) {
                JsonObject body = readJsonBody(req);
                Integer learnerId = getIntOrNull(body, "learnerId");
                Integer mentorId = getIntOrNull(body, "mentorId");
                Integer skillId = getIntOrNull(body, "skillId");
                Integer duration = getIntOrNull(body, "durationMinutes");
                if (learnerId == null || mentorId == null || skillId == null || duration == null) {
                    throw new ValidationException("learnerId, mentorId, skillId, and durationMinutes are required.");
                }
                LearningSession created = sessionService.scheduleDirectSession(
                        authUserId,
                        learnerId,
                        mentorId,
                        skillId,
                        getString(body, "scheduledAt"),
                        duration,
                        getString(body, "mode"),
                        getString(body, "locationOrLink")
                );
                BackgroundWorkerService.getInstance().dispatchReminderRefresh();
                writeOk(resp, HttpServletResponse.SC_CREATED, created, "Learning session scheduled.");
                return;
            }

            if (segments.length == 2) {
                int sessionId = parsePositiveId(segments[0], "session");
                String action = segments[1].toLowerCase();
                switch (action) {
                    case "confirm": {
                        LearningSession updated = sessionService.confirmCompletion(sessionId, authUserId);
                        BackgroundWorkerService.getInstance().dispatchReminderRefresh();
                        String msg = updated.isCreditSettled()
                                ? "Session completed! Skill Minutes transferred atomically."
                                : "Confirmation recorded. Waiting for the other student to confirm.";
                        writeOk(resp, HttpServletResponse.SC_OK, updated, msg);
                        return;
                    }
                    case "cancel": {
                        LearningSession cancelled = sessionService.cancelSession(sessionId, authUserId);
                        BackgroundWorkerService.getInstance().dispatchReminderRefresh();
                        writeOk(resp, HttpServletResponse.SC_OK, cancelled,
                                "Session cancelled. No Skill Minutes were transferred.");
                        return;
                    }
                    case "review": {
                        JsonObject body = readJsonBody(req);
                        Integer rating = getIntOrNull(body, "rating");
                        if (rating == null) {
                            throw new ValidationException("Rating (1-5) is required.");
                        }
                        Review review = sessionService.submitReview(
                                sessionId, authUserId, rating, getString(body, "comment"));
                        writeOk(resp, HttpServletResponse.SC_CREATED, review, "Review submitted. Thank you!");
                        return;
                    }
                    default:
                        throw new ResourceNotFoundException("Unknown session action: " + action);
                }
            }

            throw new ResourceNotFoundException("Unknown session endpoint.");
        });
    }
}
