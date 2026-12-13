package com.skillbridge.exception;

/**
 * Thrown when a learner lacks enough Skill Minutes to complete a session credit transfer (Lab 4).
 */
public class InsufficientCreditException extends SkillBridgeException {
    private final int requiredMinutes;
    private final int availableMinutes;

    public InsufficientCreditException(int requiredMinutes, int availableMinutes) {
        super(
            "Insufficient Skill Minutes: required " + requiredMinutes
                + " min, available " + availableMinutes + " min.",
            409,
            "INSUFFICIENT_CREDITS"
        );
        this.requiredMinutes = requiredMinutes;
        this.availableMinutes = availableMinutes;
    }

    public int getRequiredMinutes() {
        return requiredMinutes;
    }

    public int getAvailableMinutes() {
        return availableMinutes;
    }
}
