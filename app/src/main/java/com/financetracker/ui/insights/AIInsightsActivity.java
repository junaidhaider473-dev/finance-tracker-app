package com.financetracker.ui.insights;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.lifecycle.ViewModelProvider;

import com.financetracker.R;
import com.financetracker.ui.bills.BillsActivity;
import com.financetracker.ui.budget.BudgetActivity;
import com.financetracker.ui.dashboard.DashboardActivity;
import com.financetracker.utils.GroqApiHelper;
import com.financetracker.viewmodel.FinanceViewModel;
import com.financetracker.viewmodel.ViewModelFactory;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AIInsightsActivity extends AppCompatActivity {

    // ── Fields ────────────────────────────────────────────────────────────

    private FinanceViewModel viewModel;
    private GroqApiHelper    apiHelper;

    // Main views
    private TextView           tvAiSubtitle, tvAiResponse, tvErrorMessage;
    private TextView           tvSummaryIncome, tvSummaryExpenses, tvSummarySaved;
    private LinearLayout       layoutLoading, layoutError, layoutConversation;
    private NestedScrollView   scrollView;
    private TextInputEditText  etQuestion;
    private MaterialButton     btnRefresh, btnRetry;
    private FloatingActionButton fabSend;

    // State
    private String                    spendingContext  = "";
    private final List<Map<String,String>> conversationHistory = new ArrayList<>();
    private boolean                   isLoading        = false;

    // Reference to the "thinking" bubble so we can update it when AI responds
    private View     pendingThinkingCard = null;
    private TextView pendingThinkingText = null;

    // ── Lifecycle ─────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_insights);
        setSupportActionBar(findViewById(R.id.toolbar));

        apiHelper = new GroqApiHelper();

        initViews();
        setupViewModel();
        setupQuickQuestions();
        setupChatInput();
        setupBottomNavigation();
    }

    // ── Init ──────────────────────────────────────────────────────────────

    private void initViews() {
        tvAiSubtitle       = findViewById(R.id.tv_ai_subtitle);
        tvAiResponse       = findViewById(R.id.tv_ai_response);
        tvErrorMessage     = findViewById(R.id.tv_error_message);
        tvSummaryIncome    = findViewById(R.id.tv_summary_income);
        tvSummaryExpenses  = findViewById(R.id.tv_summary_expenses);
        tvSummarySaved     = findViewById(R.id.tv_summary_saved);
        layoutLoading      = findViewById(R.id.layout_loading);
        layoutError        = findViewById(R.id.layout_error);
        layoutConversation = findViewById(R.id.layout_conversation);
        scrollView         = findViewById(R.id.scroll_view);
        etQuestion         = findViewById(R.id.et_question);
        btnRefresh         = findViewById(R.id.btn_refresh);
        btnRetry           = findViewById(R.id.btn_retry);
        fabSend            = findViewById(R.id.fab_send);

        btnRefresh.setOnClickListener(v -> restartAnalysis());
        btnRetry.setOnClickListener(v   -> callClaudeApi(false));
    }

    // ── ViewModel & initial data load ─────────────────────────────────────

    private void setupViewModel() {
        ViewModelFactory factory = new ViewModelFactory(getApplication());
        viewModel = new ViewModelProvider(this, factory).get(FinanceViewModel.class);

        // Live mini-card values
        viewModel.getTotalIncome().observe(this, v ->
            tvSummaryIncome.setText(String.format("PKR %.0f", v)));
        viewModel.getTotalExpenses().observe(this, v ->
            tvSummaryExpenses.setText(String.format("PKR %.0f", v)));
        viewModel.getBalance().observe(this, v ->
            tvSummarySaved.setText(String.format("PKR %.0f", Math.max(v, 0))));

        // Build spending context then trigger initial AI call
        viewModel.buildAIPromptContext(context -> {
            spendingContext = context;
            restartAnalysis();
        });
    }

    // ── Analysis flow ─────────────────────────────────────────────────────

    /** Clears conversation and runs a fresh analysis. */
    private void restartAnalysis() {
        if (isLoading) return;
        conversationHistory.clear();
        layoutConversation.removeAllViews();
        pendingThinkingCard = null;
        pendingThinkingText = null;

        conversationHistory.add(msg("user",
            "Please analyse my spending for this month and give me your top financial insights and recommendations."));

        callClaudeApi(false); // false = update the main response card
    }

    // ── Quick question buttons ────────────────────────────────────────────

    private void setupQuickQuestions() {
        findViewById(R.id.btn_q1).setOnClickListener(v ->
            askFollowUp("Where exactly am I overspending? Which category needs the most attention?"));
        findViewById(R.id.btn_q2).setOnClickListener(v ->
            askFollowUp("Based on my income and expenses, what specific saving target should I set this month?"));
        findViewById(R.id.btn_q3).setOnClickListener(v ->
            askFollowUp("Give me 3 concrete, actionable tips I can start doing today to reduce my expenses."));
        findViewById(R.id.btn_q4).setOnClickListener(v ->
            askFollowUp("Deep-dive into my biggest expense category. Am I spending too much on it?"));
    }

    // ── Chat input ────────────────────────────────────────────────────────

    private void setupChatInput() {
        fabSend.setOnClickListener(v -> sendCustomQuestion());

        etQuestion.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendCustomQuestion();
                return true;
            }
            return false;
        });
    }

    private void sendCustomQuestion() {
        if (etQuestion.getText() == null) return;
        String q = etQuestion.getText().toString().trim();
        if (q.isEmpty() || isLoading) return;
        etQuestion.setText("");
        hideKeyboard();
        askFollowUp(q);
    }

    // ── Follow-up question (adds bubbles to conversation thread) ──────────

    private void askFollowUp(String question) {
        if (isLoading) return;

        conversationHistory.add(msg("user", question));

        // 1. Add user bubble immediately
        addBubble("You", question, false, false);

        // 2. Add "thinking" bubble — save reference to update later
        View thinkingCard = addBubble("AI Advisor", "", true, true);
        pendingThinkingCard = thinkingCard;
        pendingThinkingText = thinkingCard.findViewById(R.id.tv_insight_message);

        // 3. Call API (true = follow-up mode)
        callClaudeApi(true);
    }

    // ── Claude API call ───────────────────────────────────────────────────

    /**
     * @param isFollowUp false = update main card; true = update conversation bubble
     */
    private void callClaudeApi(boolean isFollowUp) {
        isLoading = true;

        if (!isFollowUp) {
            // Show spinner inside main analysis card
            layoutLoading.setVisibility(View.VISIBLE);
            tvAiResponse.setVisibility(View.GONE);
            layoutError.setVisibility(View.GONE);
            tvAiSubtitle.setText("Analysing your finances…");
        }

        apiHelper.getFinancialInsights(spendingContext, conversationHistory,
            new GroqApiHelper.ApiCallback() {

                @Override
                public void onSuccess(String response) {
                    isLoading = false;

                    // Save AI response to conversation history
                    conversationHistory.add(msg("assistant", response));

                    int insights = conversationHistory.size() / 2;
                    tvAiSubtitle.setText("Powered by Groq AI  •  " + insights +
                        " insight" + (insights == 1 ? "" : "s") + " generated");

                    if (!isFollowUp) {
                        // Update main analysis card
                        layoutLoading.setVisibility(View.GONE);
                        layoutError.setVisibility(View.GONE);
                        tvAiResponse.setVisibility(View.VISIBLE);
                        tvAiResponse.setText(response);
                    } else {
                        // Populate the pending "thinking" bubble
                        resolveThinkingBubble(response, false);
                    }

                    scrollToBottom();
                }

                @Override
                public void onError(String errorMessage) {
                    isLoading = false;

                    if (!isFollowUp) {
                        layoutLoading.setVisibility(View.GONE);
                        tvAiResponse.setVisibility(View.GONE);
                        layoutError.setVisibility(View.VISIBLE);
                        tvErrorMessage.setText("⚠️  " + errorMessage);
                    } else {
                        resolveThinkingBubble("⚠️  " + errorMessage, true);
                    }
                }
            });
    }

    /** Fills in the pending thinking bubble with the real response or an error. */
    private void resolveThinkingBubble(String text, boolean isError) {
        if (pendingThinkingCard == null) return;

        // Hide spinner
        ProgressBar pb = pendingThinkingCard.findViewById(R.id.progress_thinking);
        if (pb != null) pb.setVisibility(View.GONE);

        // Show text
        if (pendingThinkingText != null) {
            pendingThinkingText.setVisibility(View.VISIBLE);
            pendingThinkingText.setText(text);
            if (isError) {
                pendingThinkingText.setTextColor(
                    ContextCompat.getColor(this, R.color.colorExpense));
            }
        }

        pendingThinkingCard = null;
        pendingThinkingText = null;
    }

    // ── Conversation bubble builder ────────────────────────────────────────

    /**
     * Inflates a conversation card and appends it to layoutConversation.
     *
     * @param sender    Display name ("You" or "AI Advisor")
     * @param message   Message text (empty string while thinking)
     * @param isAi      true = green dot; false = grey dot
     * @param isThinking true = show spinner, hide text
     * @return          The inflated View so we can update it later if thinking
     */
    private View addBubble(String sender, String message, boolean isAi, boolean isThinking) {
        View card = LayoutInflater.from(this)
            .inflate(R.layout.item_insight_card, layoutConversation, false);

        TextView   tvSender  = card.findViewById(R.id.tv_insight_sender);
        TextView   tvMessage = card.findViewById(R.id.tv_insight_message);
        ProgressBar pb       = card.findViewById(R.id.progress_thinking);
        View       dot       = card.findViewById(R.id.view_color_dot);

        // Colour scheme
        int color = ContextCompat.getColor(this,
            isAi ? R.color.colorPrimary : R.color.colorTextSecondary);

        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        dot.setBackground(circle);

        tvSender.setText(sender);
        tvSender.setTextColor(color);

        if (isThinking) {
            pb.setVisibility(View.VISIBLE);
            tvMessage.setVisibility(View.GONE);
        } else {
            pb.setVisibility(View.GONE);
            tvMessage.setVisibility(View.VISIBLE);
            tvMessage.setText(message);
        }

        layoutConversation.addView(card);
        return card;
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private Map<String, String> msg(String role, String content) {
        Map<String, String> m = new HashMap<>();
        m.put("role",    role);
        m.put("content", content);
        return m;
    }

    private void scrollToBottom() {
        scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
    }

    private void hideKeyboard() {
        InputMethodManager imm =
            (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        View focus = getCurrentFocus();
        if (imm != null && focus != null) {
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    // ── Bottom navigation ─────────────────────────────────────────────────

    private void setupBottomNavigation() {
        BottomNavigationView nav = findViewById(R.id.bottom_navigation);
        nav.setSelectedItemId(R.id.nav_insights);

        nav.setOnItemSelectedListener(item -> {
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
                startActivity(new Intent(this, BillsActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_insights) {
                return true; // already here
            }
            return false;
        });
    }
}
