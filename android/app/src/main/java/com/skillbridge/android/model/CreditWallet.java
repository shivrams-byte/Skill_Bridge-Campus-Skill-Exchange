package com.skillbridge.android.model;

import java.io.Serializable;
import java.util.List;

public class CreditWallet implements Serializable {
    public int userId;
    public int balance;
    public int totalEarned;
    public int totalSpent;
    public String updatedAt;
    public List<CreditTransaction> transactions;
}
