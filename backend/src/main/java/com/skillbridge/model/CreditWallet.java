package com.skillbridge.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Student's Skill Minutes wallet summary and recent transaction ledger.
 */
public class CreditWallet {
    private int userId;
    private int balance;
    private int totalEarned;
    private int totalSpent;
    private String updatedAt;
    private List<CreditTransaction> transactions = new ArrayList<>();

    public CreditWallet() {
    }

    public CreditWallet(int userId, int balance, int totalEarned, int totalSpent, String updatedAt) {
        this.userId = userId;
        this.balance = balance;
        this.totalEarned = totalEarned;
        this.totalSpent = totalSpent;
        this.updatedAt = updatedAt;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getBalance() {
        return balance;
    }

    public void setBalance(int balance) {
        this.balance = balance;
    }

    public int getTotalEarned() {
        return totalEarned;
    }

    public void setTotalEarned(int totalEarned) {
        this.totalEarned = totalEarned;
    }

    public int getTotalSpent() {
        return totalSpent;
    }

    public void setTotalSpent(int totalSpent) {
        this.totalSpent = totalSpent;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<CreditTransaction> getTransactions() {
        return transactions;
    }

    public void setTransactions(List<CreditTransaction> transactions) {
        this.transactions = transactions != null ? transactions : new ArrayList<>();
    }
}
