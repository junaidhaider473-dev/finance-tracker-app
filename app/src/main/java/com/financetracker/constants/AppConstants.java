package com.financetracker.constants;

/**
 * Central config file. Put your API key here.
 *
 * ⚠ IMPORTANT — SECURITY WARNING:
 * For a semester project / demo, this approach is acceptable.
 * In a real production app, NEVER store an API key in the APK.
 * A reverse-engineered APK exposes any key inside it.
 * Production solution: route all API calls through your own backend server.
 *
 * Get your free API key at: https://console.anthropic.com
 */
public class AppConstants {

    // ── Groq API ─────────────────────────────────────────────────────────
    public static final String GROQ_API_KEY  = "YOUR_GROQ_API_KEY";
    public static final String GROQ_API_URL  = "https://api.groq.com/openai/v1/chat/completions";
    public static final String GROQ_MODEL    = "llama-3.3-70b-versatile"; // Fast and reliable

    // ── Notifications ─────────────────────────────────────────────────────
    public static final String NOTIFICATION_CHANNEL_ID   = "finance_bill_reminders";
    public static final String NOTIFICATION_CHANNEL_NAME = "Bill Reminders";

    // ── WorkManager ───────────────────────────────────────────────────────
    public static final String BILL_REMINDER_WORK_TAG = "daily_bill_reminder";

    // ── App-wide ──────────────────────────────────────────────────────────
    public static final int BILLS_DUE_ALERT_DAYS = 3; // notify this many days before due
}
