package com.financetracker.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.financetracker.data.model.Transaction;

import java.util.List;

@Dao
public interface TransactionDao {

    // ── Insert / Update / Delete ──────────────────────────────
    @Insert
    void insert(Transaction transaction);

    @Update
    void update(Transaction transaction);

    @Delete
    void delete(Transaction transaction);

    // ── Queries ───────────────────────────────────────────────

    // All transactions ordered newest first (LiveData = auto-refreshes UI)
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    LiveData<List<Transaction>> getAllTransactions();

    // Only expenses (for budget tracking)
    @Query("SELECT * FROM transactions WHERE type = 'Expense' ORDER BY date DESC")
    LiveData<List<Transaction>> getAllExpenses();

    // Only income
    @Query("SELECT * FROM transactions WHERE type = 'Income' ORDER BY date DESC")
    LiveData<List<Transaction>> getAllIncome();

    // Total spent per category (used to update budget spentAmount)
    // :month format is "2025-01" — matches stored date via strftime
    @Query("SELECT SUM(amount) FROM transactions WHERE category = :category " +
           "AND type = 'Expense' " +
           "AND strftime('%Y-%m', date/1000, 'unixepoch') = :month")
    double getTotalSpentByCategory(String category, String month);

    // Total income for a given month
    @Query("SELECT SUM(amount) FROM transactions WHERE type = 'Income' " +
           "AND strftime('%Y-%m', date/1000, 'unixepoch') = :month")
    double getTotalIncomeByMonth(String month);

    // Total expenses for a given month
    @Query("SELECT SUM(amount) FROM transactions WHERE type = 'Expense' " +
           "AND strftime('%Y-%m', date/1000, 'unixepoch') = :month")
    double getTotalExpensesByMonth(String month);

    // Recent transactions for dashboard (last 5)
    @Query("SELECT * FROM transactions ORDER BY date DESC LIMIT 5")
    LiveData<List<Transaction>> getRecentTransactions();

    // Transactions filtered by category
    @Query("SELECT * FROM transactions WHERE category = :category ORDER BY date DESC")
    LiveData<List<Transaction>> getTransactionsByCategory(String category);

    // All transactions for AI insights (non-LiveData, called in background)
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    List<Transaction> getAllTransactionsSync();
}
