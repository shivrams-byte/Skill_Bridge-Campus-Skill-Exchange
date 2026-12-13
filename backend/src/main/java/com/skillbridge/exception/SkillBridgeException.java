package com.skillbridge.exception;

/**
 * Custom exception hierarchy for SkillBridge domain and HTTP errors (Java Lab 4).
 */
public class SkillBridgeException extends Exception {
    private final int httpStatus;
    private final String errorCode;

    public SkillBridgeException(String message) {
        this(message, 400, "SKILLBRIDGE_ERROR");
    }

    public SkillBridgeException(String message, int httpStatus, String errorCode) {
        super(message);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public static class InvalidSkillException extends SkillBridgeException {
        public InvalidSkillException(String message) {
            super(message, 400, "INVALID_SKILL");
        }

        public InvalidSkillException(String message, int httpStatus) {
            super(message, httpStatus, "INVALID_SKILL");
        }
    }

    public static class InsufficientCreditException extends SkillBridgeException {
        private final int requiredMinutes;
        private final int availableMinutes;

        public InsufficientCreditException(int requiredMinutes, int availableMinutes) {
            super("Insufficient Skill Minutes: required " + requiredMinutes
                    + " min, available " + availableMinutes + " min.", 409, "INSUFFICIENT_CREDITS");
            this.requiredMinutes = requiredMinutes;
            this.availableMinutes = availableMinutes;
        }

        public int getRequiredMinutes() { return requiredMinutes; }
        public int getAvailableMinutes() { return availableMinutes; }
    }

    public static class InvalidSessionException extends SkillBridgeException {
        public InvalidSessionException(String message) {
            super(message, 409, "INVALID_SESSION");
        }
    }

    public static class AuthenticationException extends SkillBridgeException {
        public AuthenticationException(String message) {
            super(message, 401, "UNAUTHORIZED");
        }
    }

    public static class AuthorizationException extends SkillBridgeException {
        public AuthorizationException(String message) {
            super(message, 403, "FORBIDDEN");
        }
    }

    public static class ValidationException extends SkillBridgeException {
        public ValidationException(String message) {
            super(message, 400, "VALIDATION_ERROR");
        }
    }

    public static class ConflictException extends SkillBridgeException {
        public ConflictException(String message) {
            super(message, 409, "CONFLICT");
        }
    }

    public static class ResourceNotFoundException extends SkillBridgeException {
        public ResourceNotFoundException(String message) {
            super(message, 404, "NOT_FOUND");
        }
    }
}
