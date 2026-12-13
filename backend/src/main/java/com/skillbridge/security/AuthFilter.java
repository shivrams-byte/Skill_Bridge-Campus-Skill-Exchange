package com.skillbridge.security;

import com.skillbridge.dao.UserAndSkillDaos.AuthTokenDao;
import com.skillbridge.model.DomainModels.ApiResponse;
import com.skillbridge.util.AppBootstrap.JsonUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Security Filter, PBKDF2 PasswordHasher, and SHA-256 TokenService.
 * Only hashed tokens and salted PBKDF2 password digests are stored in SQLite.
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
        return uri.startsWith(contextPath) ? uri.substring(contextPath.length()) : uri;
    }

    private void writeUnauthorized(HttpServletResponse res, String message) throws IOException {
        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        res.setContentType("application/json");
        res.getWriter().write(JsonUtil.toJson(ApiResponse.error(message, "UNAUTHORIZED")));
    }

    /** Salted PBKDF2WithHmacSHA256 password hashing utility. */
    public static final class PasswordHasher {
        private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
        private static final String PREFIX = "pbkdf2_sha256";
        private static final int ITERATIONS = 120_000;
        private static final int SALT_BYTES = 16;
        private static final int KEY_BITS = 256;
        private static final SecureRandom SECURE_RANDOM = new SecureRandom();

        private PasswordHasher() { }

        public static String hashPassword(String plainPassword) {
            if (plainPassword == null || plainPassword.isEmpty()) {
                throw new IllegalArgumentException("Password must not be empty");
            }
            byte[] salt = new byte[SALT_BYTES];
            SECURE_RANDOM.nextBytes(salt);
            byte[] derived = pbkdf2(plainPassword.toCharArray(), salt, ITERATIONS);
            return PREFIX + "$" + ITERATIONS + "$"
                    + Base64.getEncoder().encodeToString(salt) + "$"
                    + Base64.getEncoder().encodeToString(derived);
        }

        public static boolean verifyPassword(String plainPassword, String storedHash) {
            if (plainPassword == null || storedHash == null) return false;
            String[] parts = storedHash.split("\\$");
            if (parts.length != 4 || !PREFIX.equals(parts[0])) return false;
            try {
                int iterations = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getDecoder().decode(parts[2]);
                byte[] expected = Base64.getDecoder().decode(parts[3]);
                byte[] actual = pbkdf2(plainPassword.toCharArray(), salt, iterations);
                return MessageDigest.isEqual(expected, actual);
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }

        private static byte[] pbkdf2(char[] password, byte[] salt, int iterations) {
            try {
                PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
                return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
            } catch (GeneralSecurityException ex) {
                throw new IllegalStateException("PBKDF2 hashing unavailable", ex);
            }
        }
    }

    /** Generates unpredictable bearer tokens and SHA-256 hex digests. */
    public static final class TokenService {
        private static final SecureRandom SECURE_RANDOM = new SecureRandom();
        private static final int TOKEN_BYTES = 32;
        private static final long DEFAULT_TTL_DAYS = 7;

        private TokenService() { }

        public static String generateRawToken() {
            byte[] bytes = new byte[TOKEN_BYTES];
            SECURE_RANDOM.nextBytes(bytes);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        }

        public static String hashToken(String rawToken) {
            if (rawToken == null || rawToken.isBlank()) return "";
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] hashed = digest.digest(rawToken.trim().getBytes(StandardCharsets.UTF_8));
                return HexFormat.of().formatHex(hashed);
            } catch (NoSuchAlgorithmException ex) {
                throw new IllegalStateException("SHA-256 unavailable", ex);
            }
        }

        public static String computeDefaultExpiryIso() {
            return Instant.now().plus(DEFAULT_TTL_DAYS, ChronoUnit.DAYS).toString();
        }

        public static boolean isExpired(String expiresAtIso) {
            if (expiresAtIso == null || expiresAtIso.isBlank()) return true;
            try {
                return Instant.parse(expiresAtIso).isBefore(Instant.now());
            } catch (Exception ex) {
                return true;
            }
        }
    }
}
