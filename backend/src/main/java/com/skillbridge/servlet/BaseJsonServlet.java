package com.skillbridge.servlet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.skillbridge.exception.SkillBridgeException;
import com.skillbridge.exception.SkillBridgeException.AuthenticationException;
import com.skillbridge.exception.SkillBridgeException.ValidationException;
import com.skillbridge.model.DomainModels.ApiResponse;
import com.skillbridge.security.AuthFilter;
import com.skillbridge.util.AppBootstrap.JsonUtil;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Shared base Jakarta Servlet providing JSON serialization, path parsing, and error handling (Lab 12).
 */
public abstract class BaseJsonServlet extends HttpServlet {

    @FunctionalInterface
    protected interface ServletAction {
        void execute() throws Exception;
    }

    protected void handleRequest(HttpServletResponse resp, ServletAction action) throws IOException {
        try {
            action.execute();
        } catch (SkillBridgeException ex) {
            writeError(resp, ex.getHttpStatus(), ex.getMessage(), ex.getErrorCode());
        } catch (IllegalArgumentException | JsonSyntaxException ex) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage(), "BAD_REQUEST");
        } catch (SQLException ex) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database operation failed.", "DATABASE_ERROR");
        } catch (Exception ex) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unexpected server error occurred.", "INTERNAL_ERROR");
        }
    }

    protected JsonObject readJsonBody(HttpServletRequest req) throws IOException, ValidationException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
        }
        String raw = sb.toString().trim();
        if (raw.isEmpty()) return new JsonObject();
        try {
            return JsonParser.parseString(raw).getAsJsonObject();
        } catch (Exception ex) {
            throw new ValidationException("Request body must be valid JSON object.");
        }
    }

    protected String getString(JsonObject obj, String key) {
        return (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) ? null : obj.get(key).getAsString();
    }

    protected Integer getIntOrNull(JsonObject obj, String key) {
        return (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) ? null : obj.get(key).getAsInt();
    }

    protected int requireAuthenticatedUserId(HttpServletRequest req) throws AuthenticationException {
        Object attr = req.getAttribute(AuthFilter.ATTR_USER_ID);
        if (attr instanceof Integer userId) return userId;
        throw new AuthenticationException("Authentication required.");
    }

    protected int parsePositiveId(String segment, String label) throws ValidationException {
        if (segment == null || segment.isBlank()) throw new ValidationException(label + " id is required.");
        try {
            int id = Integer.parseInt(segment.trim());
            if (id <= 0) throw new ValidationException(label + " id must be positive.");
            return id;
        } catch (NumberFormatException ex) {
            throw new ValidationException("Invalid " + label + " id: " + segment);
        }
    }

    /** Returns context-relative path segments after /api/ (e.g. ["auth", "login"] or ["users", "1", "availability"]). */
    protected String[] getApiSegments(HttpServletRequest req) {
        String ctx = req.getContextPath() != null ? req.getContextPath() : "";
        String uri = req.getRequestURI();
        String path = uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;
        if (path.startsWith("/api/")) path = path.substring(5);
        else if (path.equals("/api")) path = "";
        if (path.endsWith("/")) path = path.substring(0, path.length() - 1);
        return path.isEmpty() ? new String[0] : path.split("/");
    }

    protected <T> void writeOk(HttpServletResponse resp, int status, T data, String message) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(JsonUtil.toJson(ApiResponse.ok(data, message)));
    }

    protected void writeError(HttpServletResponse resp, int status, String message, String errorCode) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(JsonUtil.toJson(ApiResponse.error(message, errorCode)));
    }
}
