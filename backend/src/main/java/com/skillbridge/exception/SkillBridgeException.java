package com.skillbridge.exception;

/**
 * Base custom checked exception for all SkillBridge domain and API errors (Java Lab 4).
 * Carries an HTTP status code and machine-readable errorCode so Servlets map exceptions uniformly.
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

    public SkillBridgeException(String message, Throwable cause, int httpStatus, String errorCode) {
        super(message, cause);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
