package com.skillbridge.servlet;

import com.google.gson.JsonObject;
import com.skillbridge.dao.UserAndSkillDaos.UserDao;
import com.skillbridge.exception.SkillBridgeException.ResourceNotFoundException;
import com.skillbridge.exception.SkillBridgeException.ValidationException;
import com.skillbridge.security.AuthFilter;
import com.skillbridge.service.CoreServices.AuthService;
import com.skillbridge.service.CoreServices.UserService;
import com.skillbridge.service.SessionAndAnalyticsServices.BackgroundWorkerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Handles /api/health, /api/auth/*, and /api/users/* Jakarta Servlet routes (Lab 12).
 */
public class AuthAndUserServlet extends BaseJsonServlet {
    private final UserDao userDao = new UserDao();
    private final AuthService authService = new AuthService();
    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            String[] seg = getApiSegments(req);
            if (seg.length == 1 && "health".equals(seg[0])) {
                Map<String, Object> status = new LinkedHashMap<>();
                status.put("service", "SkillBridge Campus API");
                status.put("status", "UP");
                status.put("registeredStudents", userDao.countUsers());
                status.put("scheduledSessionsTracked", BackgroundWorkerService.getInstance().getScheduledSessionCount());
                status.put("lastBackgroundSync", BackgroundWorkerService.getInstance().getLastSyncTimestamp());
                writeOk(resp, HttpServletResponse.SC_OK, status, "SkillBridge backend is running.");
                return;
            }
            if (seg.length >= 2 && "users".equals(seg[0])) {
                requireAuthenticatedUserId(req);
                int userId = parsePositiveId(seg[1], "user");
                if (seg.length == 2) {
                    Map<String, Object> profile = userService.getFullStudentProfile(userId);
                    profile.put("reminders", BackgroundWorkerService.getInstance().getRemindersForUser(userId));
                    writeOk(resp, HttpServletResponse.SC_OK, profile, "Profile loaded.");
                    return;
                }
                if (seg.length == 3 && "availability".equalsIgnoreCase(seg[2])) {
                    writeOk(resp, HttpServletResponse.SC_OK, userService.getAvailability(userId), "Availability loaded.");
                    return;
                }
            }
            throw new ResourceNotFoundException("Unknown GET endpoint.");
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            String[] seg = getApiSegments(req);
            if (seg.length == 2 && "auth".equals(seg[0])) {
                switch (seg[1].toLowerCase()) {
                    case "register": {
                        JsonObject body = readJsonBody(req);
                        Integer sem = getIntOrNull(body, "semester");
                        if (sem == null) throw new ValidationException("Semester (1-8) is required.");
                        Map<String, Object> result = authService.register(
                                getString(body, "fullName"), getString(body, "email"), getString(body, "usn"),
                                getString(body, "department"), sem, getString(body, "password"), getString(body, "bio"));
                        writeOk(resp, HttpServletResponse.SC_CREATED, result,
                                "Registration successful. You received 60 starter Skill Minutes.");
                        return;
                    }
                    case "login": {
                        JsonObject body = readJsonBody(req);
                        writeOk(resp, HttpServletResponse.SC_OK,
                                authService.login(getString(body, "email"), getString(body, "password")), "Login successful.");
                        return;
                    }
                    case "logout": {
                        requireAuthenticatedUserId(req);
                        authService.logout((String) req.getAttribute(AuthFilter.ATTR_RAW_TOKEN));
                        writeOk(resp, HttpServletResponse.SC_OK, Map.of("loggedOut", true), "Logged out successfully.");
                        return;
                    }
                    default:
                        throw new ResourceNotFoundException("Unknown auth action.");
                }
            }
            if (seg.length == 3 && "users".equals(seg[0]) && "availability".equalsIgnoreCase(seg[2])) {
                int authUserId = requireAuthenticatedUserId(req);
                int userId = parsePositiveId(seg[1], "user");
                JsonObject body = readJsonBody(req);
                writeOk(resp, HttpServletResponse.SC_CREATED,
                        userService.addAvailability(userId, authUserId, getString(body, "dayOfWeek"),
                                getString(body, "startTime"), getString(body, "endTime"), getString(body, "preferredMode")),
                        "Availability slot added.");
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
            if (seg.length == 2 && "users".equals(seg[0])) {
                int userId = parsePositiveId(seg[1], "user");
                JsonObject body = readJsonBody(req);
                Integer sem = getIntOrNull(body, "semester");
                if (sem == null) throw new ValidationException("Semester (1-8) is required.");
                writeOk(resp, HttpServletResponse.SC_OK,
                        userService.updateProfile(userId, authUserId, getString(body, "fullName"), getString(body, "usn"),
                                getString(body, "department"), sem, getString(body, "bio")),
                        "Profile updated successfully.");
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
            if (seg.length == 4 && "users".equals(seg[0]) && "availability".equalsIgnoreCase(seg[2])) {
                userService.deleteAvailability(parsePositiveId(seg[1], "user"), authUserId,
                        parsePositiveId(seg[3], "availability slot"));
                writeOk(resp, HttpServletResponse.SC_OK, Map.of("deleted", true), "Availability slot removed.");
                return;
            }
            throw new ResourceNotFoundException("Unknown DELETE endpoint.");
        });
    }
}
