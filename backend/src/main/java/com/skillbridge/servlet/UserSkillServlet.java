package com.skillbridge.servlet;

import com.google.gson.JsonObject;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.model.UserSkill;
import com.skillbridge.service.SkillService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Student Teach/Learn Skills Servlet handling /api/user-skills and /api/user-skills/{id} (Lab 12).
 */
public class UserSkillServlet extends BaseJsonServlet {
    private final SkillService skillService = new SkillService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] segments = getPathSegments(req);
            int targetUserId = segments.length == 0
                    ? authUserId
                    : parsePositiveId(segments[0], "user");
            List<UserSkill> list = skillService.listUserSkills(targetUserId);
            writeOk(resp, HttpServletResponse.SC_OK, list, "Student skills loaded.");
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            JsonObject body = readJsonBody(req);
            UserSkill created = skillService.addUserSkill(
                    authUserId,
                    getIntOrNull(body, "skillId"),
                    getString(body, "skillName"),
                    getString(body, "category"),
                    getString(body, "direction"),
                    getString(body, "proficiency"),
                    getString(body, "experienceNotes")
            );
            writeOk(resp, HttpServletResponse.SC_CREATED, created, "Skill listing saved.");
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] segments = getPathSegments(req);
            if (segments.length != 1) {
                throw new ResourceNotFoundException("User skill id is required.");
            }
            int id = parsePositiveId(segments[0], "user skill");
            JsonObject body = readJsonBody(req);
            UserSkill updated = skillService.updateUserSkill(
                    id,
                    authUserId,
                    getString(body, "proficiency"),
                    getString(body, "experienceNotes")
            );
            writeOk(resp, HttpServletResponse.SC_OK, updated, "Skill listing updated.");
        });
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] segments = getPathSegments(req);
            if (segments.length != 1) {
                throw new ResourceNotFoundException("User skill id is required.");
            }
            int id = parsePositiveId(segments[0], "user skill");
            skillService.deleteUserSkill(id, authUserId);
            writeOk(resp, HttpServletResponse.SC_OK, Map.of("deleted", true), "Skill listing deleted.");
        });
    }
}
