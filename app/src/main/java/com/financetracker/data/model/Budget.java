package com.financetracker.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "budgets")
public class Budget {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String category;      // "Food", "Transport", etc.
    private double limitAmount;   // monthly limit set by user
    private double spentAmount;   // auto-calculated from transactions
    private String month;         // "2025-01" format (year-month)

    // Constructor
    public Budget(String category, double limitAmount, double spentAmount, String month) {
        this.category = category;
        this.limitAmount = limitAmount;
        this.spentAmount = spentAmount;
        this.month = month;
    }

    // Helper — returns percentage of budget used (0–100+)
    public double getUsagePercent() {
        if (limitAmount == 0) return 0;
        return (spentAmount / limitAmount) * 100;
    }

    // Helper — returns remaining budget (can be negative if over budget)
    public double getRemainingAmount() {
        return limitAmount - spentAmount;
    }

    // ── Getters ──────────────────────────────────────────────
    public int getId()              { return id; }
    public String getCategory()     { return category; }
    public double getLimitAmount()  { return limitAmount; }
    public double getSpentAmount()  { return spentAmount; }
    public String getMonth()        { return month; }

    // ── Setters ──────────────────────────────────────────────
    public void setId(int id)                    { this.id = id; }
    public void setCategory(String category)     { this.category = category; }
    public void setLimitAmount(double limit)     { this.limitAmount = limit; }
    public void setSpentAmount(double spent)     { this.spentAmount = spent; }
    public void setMonth(String month)           { this.month = month; }
}
