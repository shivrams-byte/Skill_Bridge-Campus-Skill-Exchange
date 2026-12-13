package com.skillbridge.android.model;

import java.io.Serializable;

public class MatchRequest implements Serializable {
    public int id;
    public int requesterId;
    public String requesterName;
    public String requesterUsn;
    public int mentorId;
    public String mentorName;
    public String mentorUsn;
    public int skillId;
    public String skillName;
    public String skillCategory;
    public String proposedTime;
    public int durationMinutes;
    public String mode;
    public String note;
    public String status;
    public String createdAt;
    public String updatedAt;
}
