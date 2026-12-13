package com.skillbridge.model;

/**
 * Canonical skill entry in the SkillBridge catalog.
 */
public class Skill {
    private int id;
    private String name;
    private String category;
    private String description;

    public Skill() {
        this(0, "", "Others", "");
    }

    public Skill(String name, String category, String description) {
        this(0, name, category, description);
    }

    public Skill(int id, String name, String category, String description) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description != null ? description : "";
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
