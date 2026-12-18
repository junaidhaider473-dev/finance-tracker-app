package com.financetracker.ui.budget;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.financetracker.R;
import com.financetracker.data.model.Budget;

public class BudgetAdapter extends ListAdapter<Budget, BudgetAdapter.ViewHolder> {

    public interface OnBudgetLongClickListener {
        void onLongClick(Budget budget);
    }

    private OnBudgetLongClickListener listener;

    private static final DiffUtil.ItemCallback<Budget> DIFF_CALLBACK =
        new DiffUtil.ItemCallback<Budget>() {
            @Override
            public boolean areItemsTheSame(@NonNull Budget a, @NonNull Budget b) {
                return a.getId() == b.getId();
            }
            @Override
            public boolean areContentsTheSame(@NonNull Budget a, @NonNull Budget b) {
                return a.getSpentAmount() == b.getSpentAmount()
                    && a.getLimitAmount() == b.getLimitAmount();
            }
        };

    public BudgetAdapter() { super(DIFF_CALLBACK); }

    public void setOnBudgetLongClickListener(OnBudgetLongClickListener l) {
        this.listener = l;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_budget, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Budget b = getItem(position);

        holder.tvCategory.setText(b.getCategory());
        holder.tvSpent.setText(String.format("PKR %.0f", b.getSpentAmount()));
        holder.tvLimit.setText(String.format("PKR %.0f", b.getLimitAmount()));

        int percent = (int) Math.min(b.getUsagePercent(), 100);
        holder.progressBar.setProgress(percent);
        holder.tvPercent.setText(percent + "%");

        // Color the percent text and tint the bar based on usage
        int color;
        if (percent < 75) {
            color = Color.parseColor("#4CAF50");  // green — ok
        } else if (percent < 90) {
            color = Color.parseColor("#FF9800");  // orange — warning
        } else {
            color = Color.parseColor("#F44336");  // red — over budget
        }
        holder.tvPercent.setTextColor(color);
        holder.progressBar.getProgressDrawable().setColorFilter(
            color, android.graphics.PorterDuff.Mode.SRC_IN
        );

        // Long-press to delete budget
        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) listener.onLongClick(b);
            return true;
        });
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategory, tvSpent, tvLimit, tvPercent;
        ProgressBar progressBar;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategory   = itemView.findViewById(R.id.tv_budget_category);
            tvSpent      = itemView.findViewById(R.id.tv_budget_spent);
            tvLimit      = itemView.findViewById(R.id.tv_budget_limit);
            tvPercent    = itemView.findViewById(R.id.tv_budget_percent);
            progressBar  = itemView.findViewById(R.id.progress_budget);
        }
    }
}
