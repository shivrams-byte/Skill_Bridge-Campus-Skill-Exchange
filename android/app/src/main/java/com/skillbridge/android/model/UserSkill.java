package com.skillbridge.android.model;

import java.io.Serializable;

public class UserSkill implements Serializable {
    public int id;
    public int userId;
    public int skillId;
    public String skillName;
    public String skillCategory;
    public String direction;
    public String proficiency;
    public String experienceNotes;
    public String createdAt;
}
