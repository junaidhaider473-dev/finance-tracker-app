package com.financetracker.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.financetracker.data.model.Budget;

import java.util.List;

@Dao
public interface BudgetDao {

    @Insert
    void insert(Budget budget);

    @Update
    void update(Budget budget);

    @Delete
    void delete(Budget budget);

    // All budgets for a specific month
    @Query("SELECT * FROM budgets WHERE month = :month")
    LiveData<List<Budget>> getBudgetsByMonth(String month);

    // Find one specific category budget for a month (for updating spentAmount)
    @Query("SELECT * FROM budgets WHERE category = :category AND month = :month LIMIT 1")
    Budget getBudgetByCategoryAndMonth(String category, String month);

    // Update only the spentAmount field (called after every new expense)
    @Query("UPDATE budgets SET spentAmount = :spent WHERE category = :category AND month = :month")
    void updateSpentAmount(String category, String month, double spent);

    // Check if a budget already exists before inserting
    @Query("SELECT COUNT(*) FROM budgets WHERE category = :category AND month = :month")
    int budgetExists(String category, String month);
}
