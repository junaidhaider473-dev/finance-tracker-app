package com.financetracker.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "bills")
public class Bill {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String name;          // e.g. "Electricity Bill"
    private double amount;        // bill amount in PKR
    private long dueDate;         // due date in milliseconds
    private boolean isRecurring;  // true = monthly recurring
    private boolean isPaid;       // false by default

    // Constructor
    public Bill(String name, double amount, long dueDate, boolean isRecurring, boolean isPaid) {
        this.name = name;
        this.amount = amount;
        this.dueDate = dueDate;
        this.isRecurring = isRecurring;
        this.isPaid = isPaid;
    }

    // Helper — days remaining until due
    public long getDaysUntilDue() {
        long now = System.currentTimeMillis();
        long diff = dueDate - now;
        return diff / (1000 * 60 * 60 * 24); // convert ms → days
    }

    // Helper — true if overdue and unpaid
    public boolean isOverdue() {
        return !isPaid && dueDate < System.currentTimeMillis();
    }

    // ── Getters ──────────────────────────────────────────────
    public int getId()          { return id; }
    public String getName()     { return name; }
    public double getAmount()   { return amount; }
    public long getDueDate()    { return dueDate; }
    public boolean isRecurring(){ return isRecurring; }
    public boolean isPaid()     { return isPaid; }

    // ── Setters ──────────────────────────────────────────────
    public void setId(int id)                  { this.id = id; }
    public void setName(String name)           { this.name = name; }
    public void setAmount(double amount)       { this.amount = amount; }
    public void setDueDate(long dueDate)       { this.dueDate = dueDate; }
    public void setRecurring(boolean recurring){ this.isRecurring = recurring; }
    public void setPaid(boolean paid)          { this.isPaid = paid; }
}
