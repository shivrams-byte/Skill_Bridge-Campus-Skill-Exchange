package com.skillbridge.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Generates cryptographically unpredictable bearer tokens and SHA-256 digests.
 * Only SHA-256 hashes are persisted in auth_tokens; raw tokens are returned once to the client.
 */
public final class TokenService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 32;
    private static final long DEFAULT_TTL_DAYS = 7;

    private TokenService() {
    }

    public static String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String hashToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return "";
        }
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
        if (expiresAtIso == null || expiresAtIso.isBlank()) {
            return true;
        }
        try {
            return Instant.parse(expiresAtIso).isBefore(Instant.now());
        } catch (Exception ex) {
            return true;
        }
    }
}
