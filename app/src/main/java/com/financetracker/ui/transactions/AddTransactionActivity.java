package com.financetracker.ui.transactions;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.financetracker.R;
import com.financetracker.data.model.Transaction;
import com.financetracker.viewmodel.FinanceViewModel;
import com.financetracker.viewmodel.ViewModelFactory;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class AddTransactionActivity extends AppCompatActivity {

    private FinanceViewModel viewModel;
    private TextInputEditText etAmount, etNote;
    private TextInputLayout tilAmount;
    private Spinner spinnerCategory;
    private RadioGroup rgType;
    private TextView tvSelectedDate;
    private MaterialButton btnPickDate, btnSave;

    private long selectedDateMillis = System.currentTimeMillis();
    private final SimpleDateFormat dateFormat =
        new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        // Back arrow on toolbar
        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        initViews();
        setupViewModel();
        setupCategorySpinner("Expense"); // default to expense categories
        setupTypeToggle();
        setupDatePicker();
        setupNotAutoDetect();
        setupSaveButton();

        // Show today's date by default
        tvSelectedDate.setText(dateFormat.format(selectedDateMillis));
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    // ── Init ──────────────────────────────────────────────────────────────

    private void initViews() {
        etAmount      = findViewById(R.id.et_amount);
        etNote        = findViewById(R.id.et_note);
        tilAmount     = findViewById(R.id.til_amount);
        spinnerCategory = findViewById(R.id.spinner_category);
        rgType        = findViewById(R.id.rg_type);
        tvSelectedDate = findViewById(R.id.tv_selected_date);
        btnPickDate   = findViewById(R.id.btn_pick_date);
        btnSave       = findViewById(R.id.btn_save);
    }

    private void setupViewModel() {
        ViewModelFactory factory = new ViewModelFactory(getApplication());
        viewModel = new ViewModelProvider(this, factory).get(FinanceViewModel.class);
    }

    // ── Category Spinner ─────────────────────────────────────────────────

    private void setupCategorySpinner(String type) {
        String[] categories = "Expense".equals(type)
            ? getResources().getStringArray(R.array.expense_categories)
            : getResources().getStringArray(R.array.income_categories);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this, android.R.layout.simple_spinner_item, categories
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    // ── Type Toggle (Expense / Income) ────────────────────────────────────

    private void setupTypeToggle() {
        rgType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_expense) {
                setupCategorySpinner("Expense");
            } else {
                setupCategorySpinner("Income");
            }
        });
    }

    // ── Auto-detect category from note ───────────────────────────────────

    private void setupNotAutoDetect() {
        etNote.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String note = s.toString();
                String type = rgType.getCheckedRadioButtonId() == R.id.rb_expense
                    ? "Expense" : "Income";
                if ("Expense".equals(type)) {
                    String detectedCategory = FinanceViewModel.autoDetectCategory(note);
                    // Find position in spinner and auto-select it
                    ArrayAdapter<String> adapter =
                        (ArrayAdapter<String>) spinnerCategory.getAdapter();
                    if (adapter != null) {
                        int pos = adapter.getPosition(detectedCategory);
                        if (pos >= 0) spinnerCategory.setSelection(pos);
                    }
                }
            }
        });
    }

    // ── Date Picker ───────────────────────────────────────────────────────

    private void setupDatePicker() {
        btnPickDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(selectedDateMillis);

            new DatePickerDialog(this, (view, year, month, day) -> {
                Calendar selected = Calendar.getInstance();
                selected.set(year, month, day, 0, 0, 0);
                selected.set(Calendar.MILLISECOND, 0);
                selectedDateMillis = selected.getTimeInMillis();
                tvSelectedDate.setText(dateFormat.format(selectedDateMillis));
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)).show();
        });
    }

    // ── Save ──────────────────────────────────────────────────────────────

    private void setupSaveButton() {
        btnSave.setOnClickListener(v -> {
            String amountStr = etAmount.getText() != null
                ? etAmount.getText().toString().trim() : "";
            String note      = etNote.getText() != null
                ? etNote.getText().toString().trim() : "";
            String category  = spinnerCategory.getSelectedItem().toString();
            String type      = rgType.getCheckedRadioButtonId() == R.id.rb_expense
                ? "Expense" : "Income";

            // Validation
            if (amountStr.isEmpty()) {
                tilAmount.setError("Please enter an amount");
                return;
            }
            double amount;
            try {
                amount = Double.parseDouble(amountStr);
                if (amount <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                tilAmount.setError("Enter a valid amount");
                return;
            }
            tilAmount.setError(null);

            // Create and save
            Transaction transaction =
                new Transaction(amount, type, category, note, selectedDateMillis);
            viewModel.insertTransaction(transaction);

            Toast.makeText(this,
                type + " of PKR " + String.format("%.0f", amount) + " saved!",
                Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
