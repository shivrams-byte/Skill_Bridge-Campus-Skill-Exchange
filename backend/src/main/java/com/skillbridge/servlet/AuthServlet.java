package com.skillbridge.servlet;

import com.google.gson.JsonObject;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.exception.ValidationException;
import com.skillbridge.security.AuthFilter;
import com.skillbridge.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * Authentication Servlet handling /api/auth/register, /api/auth/login, and /api/auth/logout (Lab 12).
 */
public class AuthServlet extends BaseJsonServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            String[] segments = getPathSegments(req);
            if (segments.length != 1) {
                throw new ResourceNotFoundException("Unknown auth endpoint.");
            }
            String action = segments[0].toLowerCase();

            switch (action) {
                case "register": {
                    JsonObject body = readJsonBody(req);
                    Integer semesterObj = getIntOrNull(body, "semester");
                    if (semesterObj == null) {
                        throw new ValidationException("Semester (1-8) is required.");
                    }
                    Map<String, Object> result = authService.register(
                            getString(body, "fullName"),
                            getString(body, "email"),
                            getString(body, "usn"),
                            getString(body, "department"),
                            semesterObj,
                            getString(body, "password"),
                            getString(body, "bio")
                    );
                    writeOk(resp, HttpServletResponse.SC_CREATED, result,
                            "Registration successful. You received 60 starter Skill Minutes.");
                    break;
                }
                case "login": {
                    JsonObject body = readJsonBody(req);
                    Map<String, Object> result = authService.login(
                            getString(body, "email"),
                            getString(body, "password")
                    );
                    writeOk(resp, HttpServletResponse.SC_OK, result, "Login successful.");
                    break;
                }
                case "logout": {
                    requireAuthenticatedUserId(req);
                    String rawToken = (String) req.getAttribute(AuthFilter.ATTR_RAW_TOKEN);
                    authService.logout(rawToken);
                    writeOk(resp, HttpServletResponse.SC_OK, Map.of("loggedOut", true), "Logged out successfully.");
                    break;
                }
                default:
                    throw new ResourceNotFoundException("Unknown auth action: " + action);
            }
        });
    }
}
