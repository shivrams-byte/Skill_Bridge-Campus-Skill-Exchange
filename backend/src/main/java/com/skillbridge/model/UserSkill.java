package com.skillbridge.model;

/**
 * Maps a student to a skill they can TEACH or want to LEARN, along with proficiency.
 */
public class UserSkill {
    private int id;
    private int userId;
    private int skillId;
    private String skillName;
    private String skillCategory;
    private String direction;       // TEACH or LEARN
    private String proficiency;     // BEGINNER, INTERMEDIATE, ADVANCED
    private String experienceNotes;
    private String createdAt;

    public UserSkill() {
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

    public int getSkillId() {
        return skillId;
    }

    public void setSkillId(int skillId) {
        this.skillId = skillId;
    }

    public String getSkillName() {
        return skillName;
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
    }

    public String getSkillCategory() {
        return skillCategory;
    }

    public void setSkillCategory(String skillCategory) {
        this.skillCategory = skillCategory;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public String getProficiency() {
        return proficiency;
    }

    public void setProficiency(String proficiency) {
        this.proficiency = proficiency;
    }

    public String getExperienceNotes() {
        return experienceNotes;
    }

    public void setExperienceNotes(String experienceNotes) {
        this.experienceNotes = experienceNotes;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
