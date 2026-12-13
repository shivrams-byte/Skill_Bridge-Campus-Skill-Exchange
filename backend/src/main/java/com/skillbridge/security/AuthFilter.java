package com.skillbridge.security;

import com.skillbridge.dao.AuthTokenDao;
import com.skillbridge.model.ApiResponse;
import com.skillbridge.util.JsonUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Jakarta Servlet Filter enforcing bearer-token authentication across protected /api/* routes.
 * Tokens are hashed with SHA-256 before checking auth_tokens; raw tokens are never logged.
 */
public class AuthFilter implements Filter {
    public static final String ATTR_USER_ID = "authenticatedUserId";
    public static final String ATTR_RAW_TOKEN = "authenticatedRawToken";

    private final AuthTokenDao authTokenDao = new AuthTokenDao();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        res.setCharacterEncoding("UTF-8");
        res.setHeader("Cache-Control", "no-store");

        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            res.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        String path = extractAppPath(req);
        if (isPublicEndpoint(req.getMethod(), path)) {
            chain.doFilter(request, response);
            return;
        }

        String authHeader = req.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ") || authHeader.length() <= 7) {
            writeUnauthorized(res, "Missing or invalid Authorization Bearer token.");
            return;
        }

        String rawToken = authHeader.substring(7).trim();
        String tokenHash = TokenService.hashToken(rawToken);
        try {
            Optional<Integer> userIdOpt = authTokenDao.findValidUserIdByTokenHash(tokenHash);
            if (userIdOpt.isEmpty()) {
                writeUnauthorized(res, "Session expired or revoked. Please log in again.");
                return;
            }
            req.setAttribute(ATTR_USER_ID, userIdOpt.get());
            req.setAttribute(ATTR_RAW_TOKEN, rawToken);
            chain.doFilter(request, response);
        } catch (SQLException ex) {
            res.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            res.setContentType("application/json");
            res.getWriter().write(JsonUtil.toJson(
                    ApiResponse.error("Authentication check failed due to database error.", "DB_ERROR")));
        }
    }

    private boolean isPublicEndpoint(String method, String path) {
        if ("/api/health".equals(path)
                || "/api/auth/register".equals(path)
                || "/api/auth/login".equals(path)) {
            return true;
        }
        return "GET".equalsIgnoreCase(method) && "/api/skills".equals(path);
    }

    private String extractAppPath(HttpServletRequest req) {
        String contextPath = req.getContextPath() != null ? req.getContextPath() : "";
        String uri = req.getRequestURI();
        if (uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }

    private void writeUnauthorized(HttpServletResponse res, String message) throws IOException {
        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        res.setContentType("application/json");
        res.getWriter().write(JsonUtil.toJson(ApiResponse.error(message, "UNAUTHORIZED")));
    }
}
