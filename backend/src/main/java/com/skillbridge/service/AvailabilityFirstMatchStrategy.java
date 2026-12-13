package com.skillbridge.service;

/**
 * Alternative MatchStrategy implementation prioritizing immediate schedule overlap (Lab 3).
 * Demonstrates dynamic polymorphism by substituting weights through the shared MatchStrategy interface.
 */
public class AvailabilityFirstMatchStrategy extends WeightedRuleMatchStrategy {

    public AvailabilityFirstMatchStrategy() {
        super("Availability-First Rule Match (40/15/35/10)", 0.40, 0.15, 0.35, 0.10);
    }
}
