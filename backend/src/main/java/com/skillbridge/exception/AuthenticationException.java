package com.skillbridge.exception;

/**
 * Thrown on invalid credentials, missing bearer tokens, or expired/revoked sessions.
 */
public class AuthenticationException extends SkillBridgeException {
    public AuthenticationException(String message) {
        super(message, 401, "UNAUTHORIZED");
    }
}
