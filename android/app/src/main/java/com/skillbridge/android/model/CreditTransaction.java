package com.skillbridge.android.model;

import java.io.Serializable;

public class CreditTransaction implements Serializable {
    public int id;
    public int userId;
    public Integer sessionId;
    public String eventKey;
    public String txType;
    public int amount;
    public int balanceAfter;
    public String description;
    public String createdAt;
}
