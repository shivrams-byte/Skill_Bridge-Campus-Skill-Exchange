package com.skillbridge.servlet;

import com.google.gson.JsonObject;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.exception.ValidationException;
import com.skillbridge.model.MatchRequest;
import com.skillbridge.service.BackgroundWorkerService;
import com.skillbridge.service.RequestService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Peer Learning Requests Servlet handling /api/requests and /api/requests/{id} (Module 4 & Lab 12).
 */
public class RequestServlet extends BaseJsonServlet {
    private final RequestService requestService = new RequestService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String typeFilter = req.getParameter("type"); // incoming, outgoing, or all
            List<MatchRequest> list = requestService.listRequestsForUser(authUserId, typeFilter);
            writeOk(resp, HttpServletResponse.SC_OK, list, "Learning requests loaded.");
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            JsonObject body = readJsonBody(req);
            Integer mentorId = getIntOrNull(body, "mentorId");
            Integer skillId = getIntOrNull(body, "skillId");
            Integer duration = getIntOrNull(body, "durationMinutes");
            if (mentorId == null || skillId == null || duration == null) {
                throw new ValidationException("mentorId, skillId, and durationMinutes are required.");
            }
            MatchRequest created = requestService.createRequest(
                    authUserId,
                    mentorId,
                    skillId,
                    getString(body, "proposedTime"),
                    duration,
                    getString(body, "mode"),
                    getString(body, "note")
            );
            writeOk(resp, HttpServletResponse.SC_CREATED, created, "Learning request sent to mentor.");
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] segments = getPathSegments(req);
            if (segments.length != 1) {
                throw new ResourceNotFoundException("Request id is required.");
            }
            int requestId = parsePositiveId(segments[0], "request");
            JsonObject body = readJsonBody(req);
            Map<String, Object> result = requestService.respondToRequest(
                    requestId,
                    authUserId,
                    getString(body, "action"),
                    getString(body, "scheduledAt"),
                    getString(body, "locationOrLink")
            );
            BackgroundWorkerService.getInstance().dispatchReminderRefresh();
            writeOk(resp, HttpServletResponse.SC_OK, result, "Request updated.");
        });
    }
}
