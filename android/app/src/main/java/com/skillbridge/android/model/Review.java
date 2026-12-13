package com.skillbridge.android.model;

import java.io.Serializable;

public class Review implements Serializable {
    public int id;
    public int sessionId;
    public int reviewerId;
    public String reviewerName;
    public int revieweeId;
    public int rating;
    public String comment;
    public String createdAt;
}
