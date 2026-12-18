package com.financetracker.ui.dashboard;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.financetracker.R;
import com.financetracker.data.model.Transaction;
import com.financetracker.repository.FinanceRepository;
import com.financetracker.ui.bills.BillsActivity;
import com.financetracker.ui.budget.BudgetActivity;
import com.financetracker.ui.transactions.AddTransactionActivity;
import com.financetracker.ui.transactions.TransactionAdapter;
import com.financetracker.viewmodel.FinanceViewModel;
import com.financetracker.viewmodel.ViewModelFactory;
import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import com.financetracker.constants.AppConstants;
import com.financetracker.ui.insights.AIInsightsActivity;
import com.financetracker.utils.BillReminderWorker;
import com.financetracker.utils.NotificationHelper;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import java.util.concurrent.TimeUnit;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Calendar;
import java.util.ArrayList;

public class DashboardActivity extends AppCompatActivity {

    private FinanceViewModel viewModel;
    private TransactionAdapter adapter;
    private PieChart pieChart;
    private TextView tvBalance, tvIncome, tvExpenses, tvMonth;
    private TextView tvNoTransactions, tvNoDataChart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        // ── New in Phase 5 ──────────────────────────────────────
        NotificationHelper.createNotificationChannel(this);
        scheduleDailyBillReminder();
        requestNotificationPermissionIfNeeded();
        // ─────────────────────────────────────────────────────────

        initViews();
        setupViewModel();
        setupRecyclerView();
        setupPieChart();
        setupBottomNavigation();
        setupFab();
        displayCurrentMonth();
    }

    private void scheduleDailyBillReminder() {
        PeriodicWorkRequest reminderWork =
            new PeriodicWorkRequest.Builder(BillReminderWorker.class, 1, TimeUnit.DAYS)
                .addTag(AppConstants.BILL_REMINDER_WORK_TAG)
                .build();

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            AppConstants.BILL_REMINDER_WORK_TAG,
            ExistingPeriodicWorkPolicy.KEEP,   // don't reschedule if already running
            reminderWork
        );
    }

    private void requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                    new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                    1001
                );
            }
        }
    }

    // ── Initialise all views ──────────────────────────────────────────────

    private void initViews() {
        tvBalance         = findViewById(R.id.tv_balance);
        tvIncome          = findViewById(R.id.tv_income);
        tvExpenses        = findViewById(R.id.tv_expenses);
        tvMonth           = findViewById(R.id.tv_current_month);
        tvNoTransactions  = findViewById(R.id.tv_no_transactions);
        tvNoDataChart     = findViewById(R.id.tv_no_data_chart);
        pieChart          = findViewById(R.id.pie_chart);

        // "See All" tap — opens a full transaction list (reuses AddTransactionActivity scroll)
        TextView tvSeeAll = findViewById(R.id.tv_see_all);
        tvSeeAll.setOnClickListener(v ->
            startActivity(new Intent(this, AddTransactionActivity.class)
                .putExtra("mode", "list"))
        );
    }

    // ── ViewModel + LiveData observers ────────────────────────────────────

    private void setupViewModel() {
        ViewModelFactory factory = new ViewModelFactory(getApplication());
        viewModel = new ViewModelProvider(this, factory).get(FinanceViewModel.class);

        // Recent transactions (last 5) → RecyclerView
        viewModel.getRecentTransactions().observe(this, transactions -> {
            adapter.submitList(transactions);
            boolean empty = transactions == null || transactions.isEmpty();
            tvNoTransactions.setVisibility(empty ? View.VISIBLE : View.GONE);
        });

        // All transactions → pie chart
        viewModel.getAllTransactions().observe(this, this::updatePieChart);

        // Summary cards
        viewModel.getTotalIncome().observe(this, income ->
            tvIncome.setText(String.format("PKR %.0f", income))
        );
        viewModel.getTotalExpenses().observe(this, expenses ->
            tvExpenses.setText(String.format("PKR %.0f", expenses))
        );
        viewModel.getBalance().observe(this, balance -> {
            tvBalance.setText(String.format("PKR %.0f", balance));
        });
    }

    // ── RecyclerView ──────────────────────────────────────────────────────

    private void setupRecyclerView() {
        RecyclerView rv = findViewById(R.id.rv_recent_transactions);
        adapter = new TransactionAdapter();
        rv.setAdapter(adapter);
        rv.setLayoutManager(new LinearLayoutManager(this));

        // Long-press to delete
        adapter.setOnTransactionClickListener(transaction ->
            new AlertDialog.Builder(this)
                .setTitle("Delete transaction?")
                .setMessage(transaction.getCategory() + " — PKR " +
                    String.format("%.0f", transaction.getAmount()))
                .setPositiveButton("Delete", (d, w) ->
                    viewModel.deleteTransaction(transaction))
                .setNegativeButton("Cancel", null)
                .show()
        );
    }

    // ── MPAndroidChart Pie Chart ──────────────────────────────────────────

    private void setupPieChart() {
        pieChart.setUsePercentValues(false);
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.WHITE);
        pieChart.setHoleRadius(55f);
        pieChart.setTransparentCircleRadius(60f);
        pieChart.setCenterText("Spending");
        pieChart.setCenterTextSize(14f);
        pieChart.setRotationEnabled(false);
        pieChart.setHighlightPerTapEnabled(true);
        pieChart.setEntryLabelTextSize(11f);
        pieChart.setEntryLabelColor(Color.DKGRAY);

        Legend legend = pieChart.getLegend();
        legend.setEnabled(true);
        legend.setOrientation(Legend.LegendOrientation.VERTICAL);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.CENTER);
    }

    private void updatePieChart(List<Transaction> transactions) {
        // Tally expenses per category
        Map<String, Float> categoryMap = new HashMap<>();
        for (Transaction t : transactions) {
            if ("Expense".equals(t.getType())) {
                String cat = t.getCategory();
                float current = categoryMap.containsKey(cat) ? categoryMap.get(cat) : 0f;
                categoryMap.put(cat, current + (float) t.getAmount());
            }
        }

        if (categoryMap.isEmpty()) {
            pieChart.setVisibility(View.GONE);
            tvNoDataChart.setVisibility(View.VISIBLE);
            return;
        }

        pieChart.setVisibility(View.VISIBLE);
        tvNoDataChart.setVisibility(View.GONE);

        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Float> entry : categoryMap.entrySet()) {
            entries.add(new PieEntry(entry.getValue(), entry.getKey()));
        }

        int[] colors = {
            Color.parseColor("#1D9E75"),
            Color.parseColor("#3B8BD4"),
            Color.parseColor("#FAC775"),
            Color.parseColor("#E85D24"),
            Color.parseColor("#9B59B6"),
            Color.parseColor("#E74C3C"),
            Color.parseColor("#27AE60"),
            Color.parseColor("#F39C12")
        };

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(colors);
        dataSet.setValueTextSize(10f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setSliceSpace(3f);
        dataSet.setSelectionShift(5f);

        PieData data = new PieData(dataSet);
        data.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return "PKR " + (int) value;
            }
        });

        pieChart.setData(data);
        pieChart.invalidate();
        pieChart.animateY(1000, Easing.EaseInOutQuad);
    }

    // ── Bottom Navigation ─────────────────────────────────────────────────

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_dashboard);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                return true;
            } else if (id == R.id.nav_budget) {
                startActivity(new Intent(this, BudgetActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_bills) {
                startActivity(new Intent(this, BillsActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_insights) {          // ← NEW
                startActivity(new Intent(this, AIInsightsActivity.class));
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });
    }

    // ── FAB ───────────────────────────────────────────────────────────────

    private void setupFab() {
        FloatingActionButton fab = findViewById(R.id.fab_add_transaction);
        fab.setOnClickListener(v ->
            startActivity(new Intent(this, AddTransactionActivity.class))
        );
    }

    // ── Month label ───────────────────────────────────────────────────────

    private void displayCurrentMonth() {
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat fmt = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        tvMonth.setText(fmt.format(cal.getTime()));
    }
}
