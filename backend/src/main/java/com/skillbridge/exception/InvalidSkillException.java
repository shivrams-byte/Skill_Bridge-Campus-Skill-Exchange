package com.skillbridge.exception;

/**
 * Thrown when a skill name, category, proficiency, or duplicate user-skill listing is invalid (Lab 4).
 */
public class InvalidSkillException extends SkillBridgeException {
    public InvalidSkillException(String message) {
        super(message, 400, "INVALID_SKILL");
    }

    public InvalidSkillException(String message, int httpStatus) {
        super(message, httpStatus, "INVALID_SKILL");
    }
}
