package com.skillbridge.servlet;

import com.google.gson.JsonObject;
import com.skillbridge.exception.SkillBridgeException.ResourceNotFoundException;
import com.skillbridge.model.DomainModels.MatchRecommendation;
import com.skillbridge.service.CoreServices.SkillService;
import com.skillbridge.service.MatchingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Handles /api/skills*, /api/user-skills*, and /api/matches Jakarta Servlet routes (Lab 12).
 */
public class SkillAndMatchServlet extends BaseJsonServlet {
    private final SkillService skillService = new SkillService();
    private final MatchingService matchingService = new MatchingService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            String[] seg = getApiSegments(req);
            if (seg.length == 1 && "skills".equals(seg[0])) {
                writeOk(resp, HttpServletResponse.SC_OK,
                        skillService.listCatalog(req.getParameter("category"), req.getParameter("q")),
                        "Skills catalog loaded.");
                return;
            }
            if (seg.length >= 1 && "user-skills".equals(seg[0])) {
                int authUserId = requireAuthenticatedUserId(req);
                int targetUserId = seg.length == 1 ? authUserId : parsePositiveId(seg[1], "user");
                writeOk(resp, HttpServletResponse.SC_OK, skillService.listUserSkills(targetUserId), "Student skills loaded.");
                return;
            }
            if (seg.length == 1 && "matches".equals(seg[0])) {
                int authUserId = requireAuthenticatedUserId(req);
                String skillIdParam = req.getParameter("skillId");
                Integer skillId = (skillIdParam != null && !skillIdParam.isBlank())
                        ? parsePositiveId(skillIdParam, "skill") : null;
                List<MatchRecommendation> matches = matchingService.findRecommendations(
                        authUserId, skillId, req.getParameter("q"), req.getParameter("category"),
                        req.getParameter("proficiency"), req.getParameter("strategy"));
                writeOk(resp, HttpServletResponse.SC_OK, matches, "Found " + matches.size() + " mentor recommendation(s).");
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
            JsonObject body = readJsonBody(req);
            if (seg.length == 1 && "skills".equals(seg[0])) {
                writeOk(resp, HttpServletResponse.SC_CREATED,
                        skillService.createCatalogSkill(getString(body, "name"), getString(body, "category"),
                                getString(body, "description")),
                        "Skill added to catalog.");
                return;
            }
            if (seg.length == 1 && "user-skills".equals(seg[0])) {
                writeOk(resp, HttpServletResponse.SC_CREATED,
                        skillService.addUserSkill(authUserId, getIntOrNull(body, "skillId"), getString(body, "skillName"),
                                getString(body, "category"), getString(body, "direction"),
                                getString(body, "proficiency"), getString(body, "experienceNotes")),
                        "Skill listing saved.");
                return;
            }
            throw new ResourceNotFoundException("Unknown POST endpoint.");
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] seg = getApiSegments(req);
            if (seg.length == 2 && "user-skills".equals(seg[0])) {
                JsonObject body = readJsonBody(req);
                writeOk(resp, HttpServletResponse.SC_OK,
                        skillService.updateUserSkill(parsePositiveId(seg[1], "user skill"), authUserId,
                                getString(body, "proficiency"), getString(body, "experienceNotes")),
                        "Skill listing updated.");
                return;
            }
            throw new ResourceNotFoundException("Unknown PUT endpoint.");
        });
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] seg = getApiSegments(req);
            if (seg.length == 2 && "user-skills".equals(seg[0])) {
                skillService.deleteUserSkill(parsePositiveId(seg[1], "user skill"), authUserId);
                writeOk(resp, HttpServletResponse.SC_OK, Map.of("deleted", true), "Skill listing deleted.");
                return;
            }
            throw new ResourceNotFoundException("Unknown DELETE endpoint.");
        });
    }

    @Override
    public void destroy() {
        matchingService.shutdown();
    }
}
