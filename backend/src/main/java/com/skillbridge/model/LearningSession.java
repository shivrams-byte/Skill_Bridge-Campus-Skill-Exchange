package com.skillbridge.model;

/**
 * Scheduled or completed peer learning session with dual completion confirmation.
 */
public class LearningSession {
    private int id;
    private Integer requestId;
    private int learnerId;
    private String learnerName;
    private int mentorId;
    private String mentorName;
    private int skillId;
    private String skillName;
    private String skillCategory;
    private String scheduledAt;
    private int durationMinutes;
    private String mode;
    private String locationOrLink;
    private String status;            // SCHEDULED, COMPLETED, CANCELLED
    private boolean learnerConfirmed;
    private boolean mentorConfirmed;
    private boolean creditSettled;
    private boolean userReviewed;
    private String createdAt;
    private String completedAt;

    public LearningSession() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getRequestId() {
        return requestId;
    }

    public void setRequestId(Integer requestId) {
        this.requestId = requestId;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public void setLearnerId(int learnerId) {
        this.learnerId = learnerId;
    }

    public String getLearnerName() {
        return learnerName;
    }

    public void setLearnerName(String learnerName) {
        this.learnerName = learnerName;
    }

    public int getMentorId() {
        return mentorId;
    }

    public void setMentorId(int mentorId) {
        this.mentorId = mentorId;
    }

    public String getMentorName() {
        return mentorName;
    }

    public void setMentorName(String mentorName) {
        this.mentorName = mentorName;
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

    public String getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(String scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getLocationOrLink() {
        return locationOrLink;
    }

    public void setLocationOrLink(String locationOrLink) {
        this.locationOrLink = locationOrLink;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isLearnerConfirmed() {
        return learnerConfirmed;
    }

    public void setLearnerConfirmed(boolean learnerConfirmed) {
        this.learnerConfirmed = learnerConfirmed;
    }

    public boolean isMentorConfirmed() {
        return mentorConfirmed;
    }

    public void setMentorConfirmed(boolean mentorConfirmed) {
        this.mentorConfirmed = mentorConfirmed;
    }

    public boolean isCreditSettled() {
        return creditSettled;
    }

    public void setCreditSettled(boolean creditSettled) {
        this.creditSettled = creditSettled;
    }

    public boolean isUserReviewed() {
        return userReviewed;
    }

    public void setUserReviewed(boolean userReviewed) {
        this.userReviewed = userReviewed;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(String completedAt) {
        this.completedAt = completedAt;
    }
}
