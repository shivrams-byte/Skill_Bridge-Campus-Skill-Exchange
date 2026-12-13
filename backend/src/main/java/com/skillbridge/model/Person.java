package com.skillbridge.model;

/**
 * Base domain entity representing a campus person (Java Labs 1 & 2).
 * Demonstrates constructor chaining with this(...) and methods overridden/overloaded in StudentUser.
 */
public class Person {
    private int id;
    private String fullName;
    private String email;
    private String createdAt;

    /** Default constructor chaining to the 2-argument constructor (Lab 1). */
    public Person() {
        this("", "");
    }

    /** Two-argument constructor chaining to the canonical constructor (Lab 1). */
    public Person(String fullName, String email) {
        this(0, fullName, email, "");
    }

    /** Canonical constructor storing all base Person fields. */
    public Person(int id, String fullName, String email, String createdAt) {
        this.id = id;
        this.fullName = fullName != null ? fullName : "";
        this.email = email != null ? email : "";
        this.createdAt = createdAt != null ? createdAt : "";
    }

    /** Base display summary overridden by subclasses (Lab 2). */
    public String getDisplaySummary() {
        return fullName + " (" + email + ")";
    }

    /** Base keyword matcher overloaded in StudentUser (Lab 2). */
    public boolean matchesQuery(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return true;
        }
        String lower = keyword.trim().toLowerCase();
        return fullName.toLowerCase().contains(lower);
    }

    /** Overloaded keyword matcher with optional email matching (Lab 2). */
    public boolean matchesQuery(String keyword, boolean includeEmail) {
        if (matchesQuery(keyword)) {
            return true;
        }
        if (includeEmail && keyword != null) {
            return email.toLowerCase().contains(keyword.trim().toLowerCase());
        }
        return false;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
