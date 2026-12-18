package com.financetracker.ui.transactions;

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
import com.financetracker.data.model.Transaction;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TransactionAdapter extends ListAdapter<Transaction, TransactionAdapter.ViewHolder> {

    // Callback for delete/edit actions from the Activity
    public interface OnTransactionClickListener {
        void onDeleteClick(Transaction transaction);
    }

    private OnTransactionClickListener listener;
    private final SimpleDateFormat dateFormat =
        new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    // DiffUtil — only redraws items that actually changed
    private static final DiffUtil.ItemCallback<Transaction> DIFF_CALLBACK =
        new DiffUtil.ItemCallback<Transaction>() {
            @Override
            public boolean areItemsTheSame(@NonNull Transaction a, @NonNull Transaction b) {
                return a.getId() == b.getId();
            }
            @Override
            public boolean areContentsTheSame(@NonNull Transaction a, @NonNull Transaction b) {
                return a.getAmount() == b.getAmount()
                    && a.getCategory().equals(b.getCategory())
                    && a.getDate() == b.getDate();
            }
        };

    public TransactionAdapter() {
        super(DIFF_CALLBACK);
    }

    public void setOnTransactionClickListener(OnTransactionClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaction t = getItem(position);

        // Category emoji icon
        holder.tvCategoryIcon.setText(getCategoryEmoji(t.getCategory()));
        holder.tvCategoryIcon.setBackgroundResource(
            "Expense".equals(t.getType()) ? R.drawable.circle_red : R.drawable.circle_green
        );

        // Text fields
        holder.tvCategory.setText(t.getCategory());
        holder.tvNote.setText(t.getNote().isEmpty() ? "No note" : t.getNote());
        holder.tvDate.setText(dateFormat.format(new Date(t.getDate())));

        // Amount with +/- prefix and color
        if ("Income".equals(t.getType())) {
            holder.tvAmount.setText(String.format("+PKR %.0f", t.getAmount()));
            holder.tvAmount.setTextColor(Color.parseColor("#2E7D32"));
        } else {
            holder.tvAmount.setText(String.format("-PKR %.0f", t.getAmount()));
            holder.tvAmount.setTextColor(Color.parseColor("#C62828"));
        }

        // Long-press to delete
        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) listener.onDeleteClick(t);
            return true;
        });
    }

    // Maps category names to emoji icons
    private String getCategoryEmoji(String category) {
        switch (category) {
            case "Food":          return "🍔";
            case "Transport":     return "🚗";
            case "Bills":         return "💡";
            case "Shopping":      return "🛍";
            case "Entertainment": return "🎬";
            case "Health":        return "💊";
            case "Education":     return "📚";
            case "Salary":        return "💰";
            case "Freelance":     return "💻";
            default:              return "💳";
        }
    }

    // ── ViewHolder ─────────────────────────────────────────────────────────

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategoryIcon, tvCategory, tvNote, tvDate, tvAmount;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategoryIcon = itemView.findViewById(R.id.tv_category_icon);
            tvCategory     = itemView.findViewById(R.id.tv_category);
            tvNote         = itemView.findViewById(R.id.tv_note);
            tvDate         = itemView.findViewById(R.id.tv_date);
            tvAmount       = itemView.findViewById(R.id.tv_amount);
        }
    }
}
