package com.skillbridge.exception;

/**
 * Thrown when a requested student, skill, request, session, or wallet resource does not exist.
 */
public class ResourceNotFoundException extends SkillBridgeException {
    public ResourceNotFoundException(String message) {
        super(message, 404, "NOT_FOUND");
    }
}
