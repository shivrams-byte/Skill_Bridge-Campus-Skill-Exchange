package com.skillbridge.servlet;

import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.model.SkillPassport;
import com.skillbridge.service.AnalyticsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Digital Skill Passport & Campus Analytics Servlet handling GET /api/analytics/{userId} (Module 6 & Lab 12).
 */
public class AnalyticsServlet extends BaseJsonServlet {
    private final AnalyticsService analyticsService = new AnalyticsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] segments = getPathSegments(req);
            int targetUserId;
            if (segments.length == 0) {
                targetUserId = authUserId;
            } else if (segments.length == 1) {
                targetUserId = parsePositiveId(segments[0], "user");
            } else {
                throw new ResourceNotFoundException("Invalid analytics path.");
            }
            SkillPassport passport = analyticsService.buildPassport(targetUserId);
            writeOk(resp, HttpServletResponse.SC_OK, passport, "Digital Skill Passport generated.");
        });
    }
}
