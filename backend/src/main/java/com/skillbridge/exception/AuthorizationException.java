package com.skillbridge.exception;

/**
 * Thrown when an authenticated student attempts an action they do not own or lack permission for.
 */
public class AuthorizationException extends SkillBridgeException {
    public AuthorizationException(String message) {
        super(message, 403, "FORBIDDEN");
    }
}
