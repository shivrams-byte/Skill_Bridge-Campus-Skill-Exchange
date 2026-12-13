package com.skillbridge.exception;

/**
 * Thrown on duplicate email, duplicate USN, duplicate review, or conflicting state transitions.
 */
public class ConflictException extends SkillBridgeException {
    public ConflictException(String message) {
        super(message, 409, "CONFLICT");
    }
}
