package com.skillbridge.exception;

/**
 * Thrown when a session transition is invalid (e.g. confirming a cancelled or already completed session) (Lab 4).
 */
public class InvalidSessionException extends SkillBridgeException {
    public InvalidSessionException(String message) {
        super(message, 409, "INVALID_SESSION");
    }
}
