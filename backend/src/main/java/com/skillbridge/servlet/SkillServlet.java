package com.skillbridge.servlet;

import com.google.gson.JsonObject;
import com.skillbridge.model.Skill;
import com.skillbridge.service.SkillService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Skills Catalog Servlet handling GET/POST /api/skills (Lab 12).
 */
public class SkillServlet extends BaseJsonServlet {
    private final SkillService skillService = new SkillService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            String category = req.getParameter("category");
            String query = req.getParameter("q");
            List<Skill> skills = skillService.listCatalog(category, query);
            writeOk(resp, HttpServletResponse.SC_OK, skills, "Skills catalog loaded.");
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            requireAuthenticatedUserId(req);
            JsonObject body = readJsonBody(req);
            Skill created = skillService.createCatalogSkill(
                    getString(body, "name"),
                    getString(body, "category"),
                    getString(body, "description")
            );
            writeOk(resp, HttpServletResponse.SC_CREATED, created, "Skill added to catalog.");
        });
    }
}
