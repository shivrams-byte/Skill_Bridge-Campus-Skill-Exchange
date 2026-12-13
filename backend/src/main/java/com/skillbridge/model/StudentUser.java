package com.skillbridge.model;

/**
 * Represents a registered college student who can act as both learner and mentor (Java Labs 1 & 2).
 * Extends Person, demonstrates super() + this() constructor chaining, method overriding, and overloading.
 * passwordHash is marked transient so Gson never serializes password hashes in API JSON responses.
 */
public class StudentUser extends Person {
    private String usn;
    private String department;
    private int semester;
    private String bio;
    private transient String passwordHash;
    private double averageRating;
    private int reviewCount;
    private int completedSessionsCount;

    /** Default constructor chaining to the registration constructor (Lab 1). */
    public StudentUser() {
        this("", "", null, "CSE", 1);
    }

    /** Registration constructor chaining to the full constructor (Lab 1). */
    public StudentUser(String fullName, String email, String usn, String department, int semester) {
        this(0, fullName, email, usn, department, semester, "", "", "");
    }

    /** Full canonical constructor chaining to Person super(...) constructor. */
    public StudentUser(
            int id,
            String fullName,
            String email,
            String usn,
            String department,
            int semester,
            String bio,
            String passwordHash,
            String createdAt
    ) {
        super(id, fullName, email, createdAt);
        this.usn = usn;
        this.department = department != null ? department : "";
        this.semester = semester;
        this.bio = bio != null ? bio : "";
        this.passwordHash = passwordHash;
    }

    /** Overridden summary formatting student academic details and rating (Lab 2). */
    @Override
    public String getDisplaySummary() {
        String usnLabel = (usn != null && !usn.isBlank()) ? usn : "No USN";
        return getFullName() + " [" + usnLabel + " | " + department + " Sem " + semester + "]";
    }

    /** Overloaded matcher filtering by keyword and optional department filter (Lab 2). */
    public boolean matchesQuery(String keyword, String departmentFilter) {
        boolean matchesKeyword = super.matchesQuery(keyword, true)
                || (usn != null && keyword != null && usn.toLowerCase().contains(keyword.trim().toLowerCase()))
                || (department != null && keyword != null && department.toLowerCase().contains(keyword.trim().toLowerCase()));
        if (!matchesKeyword) {
            return false;
        }
        if (departmentFilter == null || departmentFilter.isBlank()) {
            return true;
        }
        return department != null && department.equalsIgnoreCase(departmentFilter.trim());
    }

    public String getUsn() {
        return usn;
    }

    public void setUsn(String usn) {
        this.usn = usn;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public int getSemester() {
        return semester;
    }

    public void setSemester(int semester) {
        this.semester = semester;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public void setAverageRating(double averageRating) {
        this.averageRating = averageRating;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(int reviewCount) {
        this.reviewCount = reviewCount;
    }

    public int getCompletedSessionsCount() {
        return completedSessionsCount;
    }

    public void setCompletedSessionsCount(int completedSessionsCount) {
        this.completedSessionsCount = completedSessionsCount;
    }
}
