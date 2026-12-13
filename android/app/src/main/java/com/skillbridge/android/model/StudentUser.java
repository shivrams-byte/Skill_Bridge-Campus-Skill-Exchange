package com.skillbridge.android.model;

import java.io.Serializable;

public class StudentUser implements Serializable {
    public int id;
    public String fullName;
    public String email;
    public String usn;
    public String department;
    public int semester;
    public String bio;
    public double averageRating;
    public int reviewCount;
    public int completedSessionsCount;
    public String createdAt;
}
