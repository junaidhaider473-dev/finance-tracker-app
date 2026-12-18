package com.financetracker.ui.bills;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.financetracker.R;
import com.financetracker.data.model.Bill;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class BillAdapter extends ListAdapter<Bill, BillAdapter.ViewHolder> {

    public interface OnBillActionListener {
        void onMarkPaid(Bill bill);
        void onMarkUnpaid(Bill bill);
        void onDelete(Bill bill);
    }

    private OnBillActionListener listener;
    private final SimpleDateFormat dateFormat =
        new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    private static final DiffUtil.ItemCallback<Bill> DIFF_CALLBACK =
        new DiffUtil.ItemCallback<Bill>() {
            @Override
            public boolean areItemsTheSame(@NonNull Bill a, @NonNull Bill b) {
                return a.getId() == b.getId();
            }
            @Override
            public boolean areContentsTheSame(@NonNull Bill a, @NonNull Bill b) {
                return a.isPaid() == b.isPaid()
                    && a.getDueDate() == b.getDueDate();
            }
        };

    public BillAdapter() { super(DIFF_CALLBACK); }

    public void setOnBillActionListener(OnBillActionListener l) {
        this.listener = l;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_bill, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Bill bill = getItem(position);

        holder.tvName.setText(bill.getName());
        holder.tvAmount.setText(String.format("PKR %.0f", bill.getAmount()));
        holder.tvRecurring.setVisibility(bill.isRecurring() ? View.VISIBLE : View.GONE);

        // Due date label
        if (bill.isPaid()) {
            holder.tvDue.setText("✓ Paid");
            holder.tvDue.setTextColor(Color.parseColor("#2E7D32"));
            holder.card.setCardBackgroundColor(Color.parseColor("#F1F8E9"));
            holder.btnMarkPaid.setText("Undo");
            holder.btnMarkPaid.setOnClickListener(v -> {
                if (listener != null) listener.onMarkUnpaid(bill);
            });
        } else if (bill.isOverdue()) {
            long days = Math.abs(bill.getDaysUntilDue());
            holder.tvDue.setText("Overdue by " + days + " days");
            holder.tvDue.setTextColor(Color.parseColor("#C62828"));
            holder.card.setCardBackgroundColor(Color.parseColor("#FFEBEE"));
            holder.btnMarkPaid.setText("Mark Paid");
            holder.btnMarkPaid.setOnClickListener(v -> {
                if (listener != null) listener.onMarkPaid(bill);
            });
        } else {
            long days = bill.getDaysUntilDue();
            String dueText = days == 0 ? "Due today!"
                : days == 1 ? "Due tomorrow"
                : "Due in " + days + " days (" +
                  dateFormat.format(new Date(bill.getDueDate())) + ")";
            holder.tvDue.setText(dueText);
            holder.tvDue.setTextColor(days <= 3
                ? Color.parseColor("#FF9800")
                : Color.parseColor("#757575"));
            holder.card.setCardBackgroundColor(Color.WHITE);
            holder.btnMarkPaid.setText("Mark Paid");
            holder.btnMarkPaid.setOnClickListener(v -> {
                if (listener != null) listener.onMarkPaid(bill);
            });
        }

        // Long press to delete
        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) listener.onDelete(bill);
            return true;
        });
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView card;
        TextView tvName, tvDue, tvAmount, tvRecurring;
        MaterialButton btnMarkPaid;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            card         = itemView.findViewById(R.id.card_bill);
            tvName       = itemView.findViewById(R.id.tv_bill_name);
            tvDue        = itemView.findViewById(R.id.tv_bill_due);
            tvAmount     = itemView.findViewById(R.id.tv_bill_amount);
            tvRecurring  = itemView.findViewById(R.id.tv_recurring);
            btnMarkPaid  = itemView.findViewById(R.id.btn_mark_paid);
        }
    }
}
