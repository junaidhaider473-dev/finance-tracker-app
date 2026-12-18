package com.financetracker.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.financetracker.data.model.Bill;
import com.financetracker.data.model.Budget;
import com.financetracker.data.model.Transaction;
import com.financetracker.repository.FinanceRepository;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Survives screen rotations. Activities observe LiveData from here.
 * Never holds a reference to Context or Activity — uses Application instead.
 */
public class FinanceViewModel extends AndroidViewModel {

    private final FinanceRepository repository;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // ── Cached LiveData exposed to the UI ─────────────────────────────────────
    private final LiveData<List<Transaction>> allTransactions;
    private final LiveData<List<Transaction>> recentTransactions;
    private final LiveData<List<Transaction>> allExpenses;
    private final LiveData<List<Transaction>> allIncome;
    private final LiveData<List<Bill>> allBills;
    private final LiveData<List<Bill>> unpaidBills;

    // Month-specific budget — updated when selectedMonth changes
    private final MutableLiveData<String> selectedMonth = new MutableLiveData<>();
    private LiveData<List<Budget>> budgetsByMonth;

    // Dashboard summary values (computed on background thread, posted to main)
    private final MutableLiveData<Double> totalIncome   = new MutableLiveData<>(0.0);
    private final MutableLiveData<Double> totalExpenses = new MutableLiveData<>(0.0);
    private final MutableLiveData<Double> balance       = new MutableLiveData<>(0.0);

    // ── Constructor ───────────────────────────────────────────────────────────

    public FinanceViewModel(@NonNull Application application) {
        super(application);
        repository = new FinanceRepository(application);

        allTransactions  = repository.getAllTransactions();
        recentTransactions = repository.getRecentTransactions();
        allExpenses      = repository.getAllExpenses();
        allIncome        = repository.getAllIncome();
        allBills         = repository.getAllBills();
        unpaidBills      = repository.getUnpaidBills();

        // Set default selected month to current month and load its budgets
        String currentMonth = FinanceRepository.getCurrentMonth();
        selectedMonth.setValue(currentMonth);
        budgetsByMonth = repository.getBudgetsByMonth(currentMonth);

        // Load initial dashboard totals
        loadMonthlySummary(currentMonth);
    }

    // ════════════════════════════════════════════════════════════════════════
    //  TRANSACTION METHODS
    // ════════════════════════════════════════════════════════════════════════

    public void insertTransaction(Transaction transaction) {
        repository.insertTransaction(transaction);
        // Refresh summary after every insert
        loadMonthlySummary(selectedMonth.getValue());
    }

    public void updateTransaction(Transaction transaction) {
        repository.updateTransaction(transaction);
        loadMonthlySummary(selectedMonth.getValue());
    }

    public void deleteTransaction(Transaction transaction) {
        repository.deleteTransaction(transaction);
        loadMonthlySummary(selectedMonth.getValue());
    }

    public LiveData<List<Transaction>> getAllTransactions()   { return allTransactions; }
    public LiveData<List<Transaction>> getRecentTransactions(){ return recentTransactions; }
    public LiveData<List<Transaction>> getAllExpenses()        { return allExpenses; }
    public LiveData<List<Transaction>> getAllIncome()          { return allIncome; }

    public LiveData<List<Transaction>> getTransactionsByCategory(String category) {
        return repository.getTransactionsByCategory(category);
    }

    // ════════════════════════════════════════════════════════════════════════
    //  BUDGET METHODS
    // ════════════════════════════════════════════════════════════════════════

    public void insertBudget(Budget budget) {
        repository.insertBudget(budget);
    }

    public void updateBudget(Budget budget) {
        repository.updateBudget(budget);
    }

    public void deleteBudget(Budget budget) {
        repository.deleteBudget(budget);
    }

    public LiveData<List<Budget>> getBudgetsByMonth() {
        return budgetsByMonth;
    }

    /**
     * Call this when the user navigates to a different month on the Budget screen.
     * Swaps out the LiveData source for the new month.
     */
    public void setSelectedMonth(String month) {
        selectedMonth.setValue(month);
        budgetsByMonth = repository.getBudgetsByMonth(month);
        loadMonthlySummary(month);
    }

    public LiveData<String> getSelectedMonth() { return selectedMonth; }

    public void refreshBudgetSpent(String category, String month) {
        repository.refreshBudgetSpent(category, month);
    }

    // ════════════════════════════════════════════════════════════════════════
    //  BILL METHODS
    // ════════════════════════════════════════════════════════════════════════

    public void insertBill(Bill bill) {
        repository.insertBill(bill);
    }

    public void updateBill(Bill bill) {
        repository.updateBill(bill);
    }

    public void deleteBill(Bill bill) {
        repository.deleteBill(bill);
    }

    public LiveData<List<Bill>> getAllBills()    { return allBills; }
    public LiveData<List<Bill>> getUnpaidBills() { return unpaidBills; }

    public void markBillAsPaid(int billId) {
        repository.markBillAsPaid(billId);
    }

    public void markBillAsUnpaid(int billId) {
        repository.markBillAsUnpaid(billId);
    }

    // ════════════════════════════════════════════════════════════════════════
    //  DASHBOARD SUMMARY
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Queries income and expenses for the given month on a background thread,
     * then posts the results to LiveData so the dashboard cards update.
     */
    public void loadMonthlySummary(String month) {
        if (month == null) return;
        executor.execute(() -> {
            double income   = repository.getTotalIncomeByMonth(month);
            double expenses = repository.getTotalExpensesByMonth(month);
            double bal      = income - expenses;

            // postValue is safe to call from background threads
            totalIncome.postValue(income);
            totalExpenses.postValue(expenses);
            balance.postValue(bal);
        });
    }

    public LiveData<Double> getTotalIncome()    { return totalIncome; }
    public LiveData<Double> getTotalExpenses()  { return totalExpenses; }
    public LiveData<Double> getBalance()        { return balance; }

    // ════════════════════════════════════════════════════════════════════════
    //  AI INSIGHTS HELPER
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Builds a plain-text spending summary for the current month.
     * Used as the prompt context for the Claude AI Insights call.
     * Callback receives the String on the main thread.
     */
    public void buildAIPromptContext(AISummaryCallback callback) {
        executor.execute(() -> {
            List<Transaction> transactions = repository.getAllTransactionsSync();
            String month = FinanceRepository.getCurrentMonth();

            double totalExp = repository.getTotalExpensesByMonth(month);
            double totalInc = repository.getTotalIncomeByMonth(month);

            // Tally expenses per category
            java.util.Map<String, Double> categoryTotals = new java.util.LinkedHashMap<>();
            for (Transaction t : transactions) {
                if ("Expense".equals(t.getType())) {
                    String cat = t.getCategory();
                    categoryTotals.put(cat,
                        categoryTotals.getOrDefault(cat, 0.0) + t.getAmount());
                }
            }

            // Build the context string
            StringBuilder sb = new StringBuilder();
            sb.append("Month: ").append(month).append("\n");
            sb.append("Total Income: PKR ").append(String.format("%.0f", totalInc)).append("\n");
            sb.append("Total Expenses: PKR ").append(String.format("%.0f", totalExp)).append("\n");
            sb.append("Expenses by category:\n");
            for (java.util.Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
                sb.append("  - ").append(entry.getKey())
                  .append(": PKR ").append(String.format("%.0f", entry.getValue()))
                  .append("\n");
            }

            String summary = sb.toString();

            // Post back to main thread via Handler
            new android.os.Handler(android.os.Looper.getMainLooper())
                .post(() -> callback.onReady(summary));
        });
    }

    // Callback interface for the AI summary
    public interface AISummaryCallback {
        void onReady(String promptContext);
    }

    // ════════════════════════════════════════════════════════════════════════
    //  CATEGORY HELPER
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Auto-classifies a transaction note into a category.
     * Called in AddTransactionActivity when the user types a note.
     */
    public static String autoDetectCategory(String note) {
        if (note == null || note.isEmpty()) return "Other";
        String lower = note.toLowerCase();

        if (lower.contains("food") || lower.contains("restaurant") ||
            lower.contains("pizza") || lower.contains("burger") ||
            lower.contains("cafe")  || lower.contains("eat"))        return "Food";

        if (lower.contains("uber") || lower.contains("taxi") ||
            lower.contains("bus")  || lower.contains("fuel") ||
            lower.contains("petrol") || lower.contains("transport"))  return "Transport";

        if (lower.contains("electricity") || lower.contains("water") ||
            lower.contains("gas")  || lower.contains("internet") ||
            lower.contains("wifi") || lower.contains("bill"))        return "Bills";

        if (lower.contains("amazon") || lower.contains("daraz") ||
            lower.contains("shop")   || lower.contains("mall") ||
            lower.contains("cloth")  || lower.contains("shoes"))     return "Shopping";

        if (lower.contains("netflix") || lower.contains("spotify") ||
            lower.contains("movie")   || lower.contains("game") ||
            lower.contains("cinema"))                                 return "Entertainment";

        if (lower.contains("hospital") || lower.contains("doctor") ||
            lower.contains("medicine") || lower.contains("pharmacy")) return "Health";

        if (lower.contains("fee") || lower.contains("book") ||
            lower.contains("course") || lower.contains("school"))    return "Education";

        if (lower.contains("salary") || lower.contains("freelance") ||
            lower.contains("income")  || lower.contains("payment"))  return "Income";

        return "Other";
    }

    // ════════════════════════════════════════════════════════════════════════
    //  CLEANUP
    // ════════════════════════════════════════════════════════════════════════

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdown(); // Clean up background thread when ViewModel is destroyed
    }
}
