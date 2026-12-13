package com.skillbridge.android.model;

import java.io.Serializable;

public class LearningSession implements Serializable {
    public int id;
    public Integer requestId;
    public int learnerId;
    public String learnerName;
    public int mentorId;
    public String mentorName;
    public int skillId;
    public String skillName;
    public String skillCategory;
    public String scheduledAt;
    public int durationMinutes;
    public String mode;
    public String locationOrLink;
    public String status;
    public boolean learnerConfirmed;
    public boolean mentorConfirmed;
    public boolean creditSettled;
    public boolean userReviewed;
    public String createdAt;
    public String completedAt;
}
