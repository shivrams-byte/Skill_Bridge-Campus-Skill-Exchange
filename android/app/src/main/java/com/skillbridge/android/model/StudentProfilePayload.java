package com.skillbridge.android.model;

import java.util.List;

public class StudentProfilePayload {
    public StudentUser user;
    public List<UserSkill> skills;
    public List<AvailabilitySlot> availability;
    public List<Review> reviews;
    public List<String> reminders;
}
