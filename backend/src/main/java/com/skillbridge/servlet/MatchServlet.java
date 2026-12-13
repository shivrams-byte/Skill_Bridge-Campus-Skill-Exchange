package com.skillbridge.servlet;

import com.skillbridge.model.MatchRecommendation;
import com.skillbridge.service.MatchingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Smart Rule-Based Mentor Matching Servlet handling GET /api/matches (Module 3 & Lab 12).
 */
public class MatchServlet extends BaseJsonServlet {
    private final MatchingService matchingService = new MatchingService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String skillIdParam = req.getParameter("skillId");
            Integer skillId = null;
            if (skillIdParam != null && !skillIdParam.isBlank()) {
                skillId = parsePositiveId(skillIdParam, "skill");
            }
            String query = req.getParameter("q");
            String category = req.getParameter("category");
            String proficiency = req.getParameter("proficiency");
            String strategy = req.getParameter("strategy");

            List<MatchRecommendation> matches = matchingService.findRecommendations(
                    authUserId, skillId, query, category, proficiency, strategy);
            writeOk(resp, HttpServletResponse.SC_OK, matches,
                    "Found " + matches.size() + " mentor recommendation(s).");
        });
    }

    @Override
    public void destroy() {
        matchingService.shutdown();
    }
}
