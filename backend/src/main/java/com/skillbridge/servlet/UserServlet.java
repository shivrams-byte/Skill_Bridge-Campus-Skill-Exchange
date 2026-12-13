package com.skillbridge.servlet;

import com.google.gson.JsonObject;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.exception.ValidationException;
import com.skillbridge.model.AvailabilitySlot;
import com.skillbridge.model.StudentUser;
import com.skillbridge.service.BackgroundWorkerService;
import com.skillbridge.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Student Profile & Availability Servlet handling /api/users/{id} and /api/users/{id}/availability (Lab 12).
 */
public class UserServlet extends BaseJsonServlet {
    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            requireAuthenticatedUserId(req);
            String[] segments = getPathSegments(req);
            if (segments.length == 1) {
                int userId = parsePositiveId(segments[0], "user");
                Map<String, Object> profile = userService.getFullStudentProfile(userId);
                profile.put("reminders", BackgroundWorkerService.getInstance().getRemindersForUser(userId));
                writeOk(resp, HttpServletResponse.SC_OK, profile, "Profile loaded.");
                return;
            }
            if (segments.length == 2 && "availability".equalsIgnoreCase(segments[1])) {
                int userId = parsePositiveId(segments[0], "user");
                List<AvailabilitySlot> slots = userService.getAvailability(userId);
                writeOk(resp, HttpServletResponse.SC_OK, slots, "Availability loaded.");
                return;
            }
            throw new ResourceNotFoundException("Unknown user endpoint.");
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] segments = getPathSegments(req);
            if (segments.length != 1) {
                throw new ResourceNotFoundException("Invalid user update path.");
            }
            int userId = parsePositiveId(segments[0], "user");
            JsonObject body = readJsonBody(req);
            Integer semesterObj = getIntOrNull(body, "semester");
            if (semesterObj == null) {
                throw new ValidationException("Semester (1-8) is required.");
            }
            StudentUser updated = userService.updateProfile(
                    userId,
                    authUserId,
                    getString(body, "fullName"),
                    getString(body, "usn"),
                    getString(body, "department"),
                    semesterObj,
                    getString(body, "bio")
            );
            writeOk(resp, HttpServletResponse.SC_OK, updated, "Profile updated successfully.");
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] segments = getPathSegments(req);
            if (segments.length == 2 && "availability".equalsIgnoreCase(segments[1])) {
                int userId = parsePositiveId(segments[0], "user");
                JsonObject body = readJsonBody(req);
                AvailabilitySlot slot = userService.addAvailability(
                        userId,
                        authUserId,
                        getString(body, "dayOfWeek"),
                        getString(body, "startTime"),
                        getString(body, "endTime"),
                        getString(body, "preferredMode")
                );
                writeOk(resp, HttpServletResponse.SC_CREATED, slot, "Availability slot added.");
                return;
            }
            throw new ResourceNotFoundException("Unknown user POST endpoint.");
        });
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] segments = getPathSegments(req);
            if (segments.length == 3 && "availability".equalsIgnoreCase(segments[1])) {
                int userId = parsePositiveId(segments[0], "user");
                int slotId = parsePositiveId(segments[2], "availability slot");
                userService.deleteAvailability(userId, authUserId, slotId);
                writeOk(resp, HttpServletResponse.SC_OK, Map.of("deleted", true), "Availability slot removed.");
                return;
            }
            throw new ResourceNotFoundException("Unknown user DELETE endpoint.");
        });
    }
}
