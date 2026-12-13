package com.skillbridge.exception;

/**
 * Thrown when request payload fields fail format or business validation rules.
 */
public class ValidationException extends SkillBridgeException {
    public ValidationException(String message) {
        super(message, 400, "VALIDATION_ERROR");
    }
}
