package com.financetracker.ui.bills;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.financetracker.R;
import com.financetracker.data.model.Bill;
import com.financetracker.ui.budget.BudgetActivity;
import com.financetracker.ui.dashboard.DashboardActivity;
import com.financetracker.viewmodel.FinanceViewModel;
import com.financetracker.ui.insights.AIInsightsActivity;
import com.financetracker.viewmodel.ViewModelFactory;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class BillsActivity extends AppCompatActivity {

    private FinanceViewModel viewModel;
    private BillAdapter adapter;
    private TextView tvNoBills;

    // Holds the selected date from the dialog's date picker
    private long dialogSelectedDate = System.currentTimeMillis();
    private final SimpleDateFormat dateFormat =
        new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bills);

        setSupportActionBar(findViewById(R.id.toolbar));
        tvNoBills = findViewById(R.id.tv_no_bills);

        setupViewModel();
        setupRecyclerView();
        setupFab();
        setupBottomNavigation();
    }

    private void setupViewModel() {
        ViewModelFactory factory = new ViewModelFactory(getApplication());
        viewModel = new ViewModelProvider(this, factory).get(FinanceViewModel.class);

        // Observe all bills (sorted by due date)
        viewModel.getAllBills().observe(this, bills -> {
            adapter.submitList(bills);
            boolean empty = bills == null || bills.isEmpty();
            tvNoBills.setVisibility(empty ? View.VISIBLE : View.GONE);
        });
    }

    private void setupRecyclerView() {
        RecyclerView rv = findViewById(R.id.rv_bills);
        adapter = new BillAdapter();
        rv.setAdapter(adapter);
        rv.setLayoutManager(new LinearLayoutManager(this));

        adapter.setOnBillActionListener(new BillAdapter.OnBillActionListener() {
            @Override
            public void onMarkPaid(Bill bill) {
                viewModel.markBillAsPaid(bill.getId());
                Toast.makeText(BillsActivity.this,
                    bill.getName() + " marked as paid ✓", Toast.LENGTH_SHORT).show();
            }
            @Override
            public void onMarkUnpaid(Bill bill) {
                viewModel.markBillAsUnpaid(bill.getId());
            }
            @Override
            public void onDelete(Bill bill) {
                new AlertDialog.Builder(BillsActivity.this)
                    .setTitle("Delete bill?")
                    .setMessage("Remove " + bill.getName() + "?")
                    .setPositiveButton("Delete", (d, w) ->
                        viewModel.deleteBill(bill))
                    .setNegativeButton("Cancel", null)
                    .show();
            }
        });
    }

    private void setupFab() {
        FloatingActionButton fab = findViewById(R.id.fab_add_bill);
        fab.setOnClickListener(v -> showAddBillDialog());
    }

    private void showAddBillDialog() {
        dialogSelectedDate = System.currentTimeMillis(); // reset to today

        View dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_add_bill, null);

        TextInputEditText etName   = dialogView.findViewById(R.id.et_bill_name);
        TextInputEditText etAmount = dialogView.findViewById(R.id.et_bill_amount);
        MaterialButton   btnDate   = dialogView.findViewById(R.id.btn_bill_date);
        SwitchMaterial   swRecurring = dialogView.findViewById(R.id.switch_recurring);

        // Update button text when date is chosen
        btnDate.setText("Due: " + dateFormat.format(dialogSelectedDate));
        btnDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, year, month, day) -> {
                Calendar selected = Calendar.getInstance();
                selected.set(year, month, day, 0, 0, 0);
                selected.set(Calendar.MILLISECOND, 0);
                dialogSelectedDate = selected.getTimeInMillis();
                btnDate.setText("Due: " + dateFormat.format(dialogSelectedDate));
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        new AlertDialog.Builder(this)
            .setTitle("Add Bill")
            .setView(dialogView)
            .setPositiveButton("Save", (dialog, which) -> {
                String name      = etName.getText() != null
                    ? etName.getText().toString().trim() : "";
                String amountStr = etAmount.getText() != null
                    ? etAmount.getText().toString().trim() : "";

                if (name.isEmpty() || amountStr.isEmpty()) {
                    Toast.makeText(this, "Fill in all fields", Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    double amount = Double.parseDouble(amountStr);
                    boolean recurring = swRecurring.isChecked();
                    Bill bill = new Bill(name, amount, dialogSelectedDate, recurring, false);
                    viewModel.insertBill(bill);
                    Toast.makeText(this,
                        name + " added to bills", Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Enter a valid amount", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_bills);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, DashboardActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_budget) {
                startActivity(new Intent(this, BudgetActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_bills) {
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
