package com.skillbridge.servlet;

import com.google.gson.JsonObject;
import com.skillbridge.exception.SkillBridgeException.ResourceNotFoundException;
import com.skillbridge.exception.SkillBridgeException.ValidationException;
import com.skillbridge.model.DomainModels.LearningSession;
import com.skillbridge.service.CoreServices.WalletService;
import com.skillbridge.service.SessionAndAnalyticsServices.AnalyticsService;
import com.skillbridge.service.SessionAndAnalyticsServices.BackgroundWorkerService;
import com.skillbridge.service.SessionAndAnalyticsServices.RequestService;
import com.skillbridge.service.SessionAndAnalyticsServices.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * Handles /api/requests*, /api/sessions*, /api/wallet/*, and /api/analytics/* Jakarta Servlets (Lab 12).
 */
public class SessionAndWalletServlet extends BaseJsonServlet {
    private final RequestService requestService = new RequestService();
    private final SessionService sessionService = new SessionService();
    private final WalletService walletService = new WalletService();
    private final AnalyticsService analyticsService = new AnalyticsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] seg = getApiSegments(req);
            if (seg.length == 1 && "requests".equals(seg[0])) {
                writeOk(resp, HttpServletResponse.SC_OK,
                        requestService.listRequestsForUser(authUserId, req.getParameter("type")), "Learning requests loaded.");
                return;
            }
            if (seg.length == 1 && "sessions".equals(seg[0])) {
                writeOk(resp, HttpServletResponse.SC_OK,
                        sessionService.listForUser(authUserId, req.getParameter("status")), "Sessions loaded.");
                return;
            }
            if (seg.length >= 1 && "wallet".equals(seg[0])) {
                int targetUserId = seg.length == 1 ? authUserId : parsePositiveId(seg[1], "user");
                writeOk(resp, HttpServletResponse.SC_OK,
                        walletService.getWallet(targetUserId, authUserId), "Skill Minutes wallet loaded.");
                return;
            }
            if (seg.length >= 1 && "analytics".equals(seg[0])) {
                int targetUserId = seg.length == 1 ? authUserId : parsePositiveId(seg[1], "user");
                writeOk(resp, HttpServletResponse.SC_OK,
                        analyticsService.buildPassport(targetUserId), "Digital Skill Passport generated.");
                return;
            }
            throw new ResourceNotFoundException("Unknown GET endpoint.");
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] seg = getApiSegments(req);
            if (seg.length == 1 && "requests".equals(seg[0])) {
                JsonObject body = readJsonBody(req);
                Integer mentorId = getIntOrNull(body, "mentorId");
                Integer skillId = getIntOrNull(body, "skillId");
                Integer duration = getIntOrNull(body, "durationMinutes");
                if (mentorId == null || skillId == null || duration == null) {
                    throw new ValidationException("mentorId, skillId, and durationMinutes are required.");
                }
                writeOk(resp, HttpServletResponse.SC_CREATED,
                        requestService.createRequest(authUserId, mentorId, skillId, getString(body, "proposedTime"),
                                duration, getString(body, "mode"), getString(body, "note")),
                        "Learning request sent to mentor.");
                return;
            }
            if (seg.length == 1 && "sessions".equals(seg[0])) {
                JsonObject body = readJsonBody(req);
                Integer learnerId = getIntOrNull(body, "learnerId");
                Integer mentorId = getIntOrNull(body, "mentorId");
                Integer skillId = getIntOrNull(body, "skillId");
                Integer duration = getIntOrNull(body, "durationMinutes");
                if (learnerId == null || mentorId == null || skillId == null || duration == null) {
                    throw new ValidationException("learnerId, mentorId, skillId, and durationMinutes are required.");
                }
                LearningSession created = sessionService.scheduleDirectSession(authUserId, learnerId, mentorId, skillId,
                        getString(body, "scheduledAt"), duration, getString(body, "mode"), getString(body, "locationOrLink"));
                BackgroundWorkerService.getInstance().dispatchReminderRefresh();
                writeOk(resp, HttpServletResponse.SC_CREATED, created, "Learning session scheduled.");
                return;
            }
            if (seg.length == 3 && "sessions".equals(seg[0])) {
                int sessionId = parsePositiveId(seg[1], "session");
                switch (seg[2].toLowerCase()) {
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
                        if (rating == null) throw new ValidationException("Rating (1-5) is required.");
                        writeOk(resp, HttpServletResponse.SC_CREATED,
                                sessionService.submitReview(sessionId, authUserId, rating, getString(body, "comment")),
                                "Review submitted. Thank you!");
                        return;
                    }
                    default:
                        throw new ResourceNotFoundException("Unknown session action.");
                }
            }
            throw new ResourceNotFoundException("Unknown POST endpoint.");
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] seg = getApiSegments(req);
            if (seg.length == 2 && "requests".equals(seg[0])) {
                int requestId = parsePositiveId(seg[1], "request");
                JsonObject body = readJsonBody(req);
                Map<String, Object> result = requestService.respondToRequest(requestId, authUserId,
                        getString(body, "action"), getString(body, "scheduledAt"), getString(body, "locationOrLink"));
                BackgroundWorkerService.getInstance().dispatchReminderRefresh();
                writeOk(resp, HttpServletResponse.SC_OK, result, "Request updated.");
                return;
            }
            throw new ResourceNotFoundException("Unknown PUT endpoint.");
        });
    }
}
