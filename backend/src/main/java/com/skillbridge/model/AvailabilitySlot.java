package com.skillbridge.model;

/**
 * Represents a student's weekly recurring availability slot.
 */
public class AvailabilitySlot {
    private int id;
    private int userId;
    private String dayOfWeek;     // MON..SUN
    private String startTime;     // HH:mm
    private String endTime;       // HH:mm
    private String preferredMode; // ONLINE, IN_PERSON, BOTH

    public AvailabilitySlot() {
    }

    public AvailabilitySlot(int id, int userId, String dayOfWeek, String startTime, String endTime, String preferredMode) {
        this.id = id;
        this.userId = userId;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.preferredMode = preferredMode;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(String dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public String getPreferredMode() {
        return preferredMode;
    }

    public void setPreferredMode(String preferredMode) {
        this.preferredMode = preferredMode;
    }
}
