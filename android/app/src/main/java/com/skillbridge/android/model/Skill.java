package com.skillbridge.android.model;

import java.io.Serializable;

public class Skill implements Serializable {
    public int id;
    public String name;
    public String category;
    public String description;

    @Override
    public String toString() {
        return name + " (" + category + ")";
    }
}
