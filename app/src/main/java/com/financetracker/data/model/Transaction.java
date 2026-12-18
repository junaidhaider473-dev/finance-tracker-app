package com.financetracker.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "transactions")
public class Transaction {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private double amount;       // e.g. 500.0
    private String type;         // "Income" or "Expense"
    private String category;     // "Food", "Transport", etc.
    private String note;         // optional description
    private long date;           // stored as milliseconds (System.currentTimeMillis())

    // Constructor
    public Transaction(double amount, String type, String category, String note, long date) {
        this.amount = amount;
        this.type = type;
        this.category = category;
        this.note = note;
        this.date = date;
    }

    // ── Getters ──────────────────────────────────────────────
    public int getId()         { return id; }
    public double getAmount()  { return amount; }
    public String getType()    { return type; }
    public String getCategory(){ return category; }
    public String getNote()    { return note; }
    public long getDate()      { return date; }

    // ── Setters ──────────────────────────────────────────────
    public void setId(int id)              { this.id = id; }
    public void setAmount(double amount)   { this.amount = amount; }
    public void setType(String type)       { this.type = type; }
    public void setCategory(String cat)    { this.category = cat; }
    public void setNote(String note)       { this.note = note; }
    public void setDate(long date)         { this.date = date; }
}
