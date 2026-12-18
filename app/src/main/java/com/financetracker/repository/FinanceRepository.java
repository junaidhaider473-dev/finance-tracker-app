package com.financetracker.repository;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.financetracker.data.dao.BillDao;
import com.financetracker.data.dao.BudgetDao;
import com.financetracker.data.dao.TransactionDao;
import com.financetracker.data.database.AppDatabase;
import com.financetracker.data.model.Bill;
import com.financetracker.data.model.Budget;
import com.financetracker.data.model.Transaction;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single source of truth for all data in the app.
 * All database writes happen on a background thread via ExecutorService.
 * All reads return LiveData — Room handles threading for those automatically.
 */
public class FinanceRepository {

    private final TransactionDao transactionDao;
    private final BudgetDao budgetDao;
    private final BillDao billDao;

    // A thread pool with 4 threads for background DB operations
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    // ── Constructor ───────────────────────────────────────────────────────────

    public FinanceRepository(Application application) {
        AppDatabase db = AppDatabase.getInstance(application);
        transactionDao = db.transactionDao();
        budgetDao      = db.budgetDao();
        billDao        = db.billDao();
    }

    // ════════════════════════════════════════════════════════════════════════
    //  TRANSACTION OPERATIONS
    // ════════════════════════════════════════════════════════════════════════

    public void insertTransaction(Transaction transaction) {
        executor.execute(() -> {
            transactionDao.insert(transaction);
            // After inserting an expense, refresh the matching budget's spentAmount
            if ("Expense".equals(transaction.getType())) {
                refreshBudgetSpent(transaction.getCategory(), getCurrentMonth());
            }
        });
    }

    public void updateTransaction(Transaction transaction) {
        executor.execute(() -> transactionDao.update(transaction));
    }

    public void deleteTransaction(Transaction transaction) {
        executor.execute(() -> transactionDao.delete(transaction));
    }

    public LiveData<List<Transaction>> getAllTransactions() {
        return transactionDao.getAllTransactions();
    }

    public LiveData<List<Transaction>> getAllExpenses() {
        return transactionDao.getAllExpenses();
    }

    public LiveData<List<Transaction>> getAllIncome() {
        return transactionDao.getAllIncome();
    }

    public LiveData<List<Transaction>> getRecentTransactions() {
        return transactionDao.getRecentTransactions();
    }

    public LiveData<List<Transaction>> getTransactionsByCategory(String category) {
        return transactionDao.getTransactionsByCategory(category);
    }

    // Used by AI Insights — returns plain List (must call from background thread)
    public List<Transaction> getAllTransactionsSync() {
        return transactionDao.getAllTransactionsSync();
    }

    // Totals for the dashboard summary cards
    public double getTotalIncomeByMonth(String month) {
        return transactionDao.getTotalIncomeByMonth(month);
    }

    public double getTotalExpensesByMonth(String month) {
        return transactionDao.getTotalExpensesByMonth(month);
    }

    // ════════════════════════════════════════════════════════════════════════
    //  BUDGET OPERATIONS
    // ════════════════════════════════════════════════════════════════════════

    public void insertBudget(Budget budget) {
        executor.execute(() -> {
            // Don't insert if a budget for this category+month already exists
            int exists = budgetDao.budgetExists(budget.getCategory(), budget.getMonth());
            if (exists == 0) {
                budgetDao.insert(budget);
            }
        });
    }

    public void updateBudget(Budget budget) {
        executor.execute(() -> budgetDao.update(budget));
    }

    public void deleteBudget(Budget budget) {
        executor.execute(() -> budgetDao.delete(budget));
    }

    public LiveData<List<Budget>> getBudgetsByMonth(String month) {
        return budgetDao.getBudgetsByMonth(month);
    }

    /**
     * Recalculates and saves the spentAmount for a category in a given month.
     * Called automatically after every expense insert.
     * Must run on a background thread — called from inside executor.execute().
     */
    public void refreshBudgetSpent(String category, String month) {
        executor.execute(() -> {
            double totalSpent = transactionDao.getTotalSpentByCategory(category, month);
            budgetDao.updateSpentAmount(category, month, totalSpent);
        });
    }

    // ════════════════════════════════════════════════════════════════════════
    //  BILL OPERATIONS
    // ════════════════════════════════════════════════════════════════════════

    public void insertBill(Bill bill) {
        executor.execute(() -> billDao.insert(bill));
    }

    public void updateBill(Bill bill) {
        executor.execute(() -> billDao.update(bill));
    }

    public void deleteBill(Bill bill) {
        executor.execute(() -> billDao.delete(bill));
    }

    public LiveData<List<Bill>> getAllBills() {
        return billDao.getAllBills();
    }

    public LiveData<List<Bill>> getUnpaidBills() {
        return billDao.getUnpaidBills();
    }

    public void markBillAsPaid(int billId) {
        executor.execute(() -> billDao.markAsPaid(billId));
    }

    public void markBillAsUnpaid(int billId) {
        executor.execute(() -> billDao.markAsUnpaid(billId));
    }

    // Used by BillReminderWorker — returns plain List (already on background thread)
    public List<Bill> getBillsDueSoon(long fromDate, long toDate) {
        return billDao.getBillsDueSoon(fromDate, toDate);
    }

    // ════════════════════════════════════════════════════════════════════════
    //  UTILITY
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Returns current month as "YYYY-MM" string.
     * Used for budget calculations. Example: "2025-01"
     */
    public static String getCurrentMonth() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int year  = cal.get(java.util.Calendar.YEAR);
        int month = cal.get(java.util.Calendar.MONTH) + 1; // Calendar months are 0-indexed
        return String.format(java.util.Locale.getDefault(), "%d-%02d", year, month);
    }
}
