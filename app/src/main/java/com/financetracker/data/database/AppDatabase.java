package com.financetracker.data.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.financetracker.data.dao.BillDao;
import com.financetracker.data.dao.BudgetDao;
import com.financetracker.data.dao.TransactionDao;
import com.financetracker.data.model.Bill;
import com.financetracker.data.model.Budget;
import com.financetracker.data.model.Transaction;

// List all your entities and set version = 1
@Database(
    entities = { Transaction.class, Budget.class, Bill.class },
    version = 1,
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    // Abstract methods — Room auto-generates the implementation
    public abstract TransactionDao transactionDao();
    public abstract BudgetDao budgetDao();
    public abstract BillDao billDao();

    // Singleton pattern — only one database instance exists at a time
    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "finance_tracker_db"     // ← this is the .db filename
                    )
                    .fallbackToDestructiveMigration() // during development only
                    .build();
                }
            }
        }
        return INSTANCE;
    }
}
