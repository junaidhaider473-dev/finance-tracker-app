package com.financetracker.ui.budget;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.financetracker.R;
import com.financetracker.data.model.Budget;
import com.financetracker.repository.FinanceRepository;
import com.financetracker.ui.bills.BillsActivity;
import com.financetracker.ui.dashboard.DashboardActivity;
import com.financetracker.viewmodel.FinanceViewModel;
import com.financetracker.ui.insights.AIInsightsActivity;
import com.financetracker.viewmodel.ViewModelFactory;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

public class BudgetActivity extends AppCompatActivity {

    private FinanceViewModel viewModel;
    private BudgetAdapter adapter;
    private TextView tvNoBudgets;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget);

        setSupportActionBar(findViewById(R.id.toolbar));
        tvNoBudgets = findViewById(R.id.tv_no_budgets);

        setupViewModel();
        setupRecyclerView();
        setupFab();
        setupBottomNavigation();
    }

    private void setupViewModel() {
        ViewModelFactory factory = new ViewModelFactory(getApplication());
        viewModel = new ViewModelProvider(this, factory).get(FinanceViewModel.class);

        viewModel.getBudgetsByMonth().observe(this, budgets -> {
            adapter.submitList(budgets);
            boolean empty = budgets == null || budgets.isEmpty();
            tvNoBudgets.setVisibility(empty ? View.VISIBLE : View.GONE);
        });
    }

    private void setupRecyclerView() {
        RecyclerView rv = findViewById(R.id.rv_budgets);
        adapter = new BudgetAdapter();
        rv.setAdapter(adapter);
        rv.setLayoutManager(new LinearLayoutManager(this));

        // Long press → delete budget
        adapter.setOnBudgetLongClickListener(budget ->
            new AlertDialog.Builder(this)
                .setTitle("Delete budget?")
                .setMessage("Remove budget for " + budget.getCategory() + "?")
                .setPositiveButton("Delete", (d, w) ->
                    viewModel.deleteBudget(budget))
                .setNegativeButton("Cancel", null)
                .show()
        );
    }

    private void setupFab() {
        FloatingActionButton fab = findViewById(R.id.fab_add_budget);
        fab.setOnClickListener(v -> showAddBudgetDialog());
    }

    private void showAddBudgetDialog() {
        View dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_add_budget, null);

        Spinner spinner = dialogView.findViewById(R.id.spinner_budget_category);
        TextInputEditText etLimit = dialogView.findViewById(R.id.et_budget_limit);

        // Populate spinner with expense categories
        String[] categories = getResources().getStringArray(R.array.expense_categories);
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
            this, android.R.layout.simple_spinner_item, categories
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(spinnerAdapter);

        new AlertDialog.Builder(this)
            .setTitle("Set Budget")
            .setView(dialogView)
            .setPositiveButton("Save", (dialog, which) -> {
                String limitStr = etLimit.getText() != null
                    ? etLimit.getText().toString().trim() : "";
                String category = spinner.getSelectedItem().toString();

                if (limitStr.isEmpty()) {
                    Toast.makeText(this, "Please enter a limit", Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    double limit = Double.parseDouble(limitStr);
                    if (limit <= 0) throw new NumberFormatException();
                    String month = FinanceRepository.getCurrentMonth();
                    Budget budget = new Budget(category, limit, 0.0, month);
                    viewModel.insertBudget(budget);
                    // Recalculate spent from existing transactions
                    viewModel.refreshBudgetSpent(category, month);
                    Toast.makeText(this,
                        "Budget set for " + category, Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Enter a valid amount", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_budget);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, DashboardActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_budget) {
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
}
