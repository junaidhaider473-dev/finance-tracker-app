package com.financetracker.utils;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.financetracker.constants.AppConstants;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class GroqApiHelper {

    private static final String TAG = "GroqApiHelper";
    private static final MediaType JSON_TYPE = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final Gson gson;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // ── Callback interface ────────────────────────────────────────────────

    public interface ApiCallback {
        void onSuccess(String response);  // called on main thread
        void onError(String message);     // called on main thread
    }

    // ── Constructor ───────────────────────────────────────────────────────

    public GroqApiHelper() {
        httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();
        gson = new Gson();
    }

    // ── Main API call ─────────────────────────────────────────────────────

    public void getFinancialInsights(
            String spendingContext,
            List<Map<String, String>> history,
            ApiCallback callback) {

        // ── Build messages array (OpenAI format) ──────────────────────────
        JsonArray messages = new JsonArray();
        
        // 1. System message (injected first)
        JsonObject systemMsg = new JsonObject();
        systemMsg.addProperty("role", "system");
        systemMsg.addProperty("content", buildSystemPrompt(spendingContext));
        messages.add(systemMsg);

        // 2. History
        for (Map<String, String> msg : history) {
            JsonObject m = new JsonObject();
            m.addProperty("role",    msg.get("role"));
            m.addProperty("content", msg.get("content"));
            messages.add(m);
        }

        // ── Build request body ────────────────────────────────────────────
        JsonObject body = new JsonObject();
        body.addProperty("model",      AppConstants.GROQ_MODEL);
        body.add("messages", messages);

        RequestBody requestBody = RequestBody.create(gson.toJson(body), JSON_TYPE);

        Request request = new Request.Builder()
            .url(AppConstants.GROQ_API_URL)
            .addHeader("Authorization", "Bearer " + AppConstants.GROQ_API_KEY)
            .addHeader("Content-Type",  "application/json")
            .post(requestBody)
            .build();

        // ── Execute async ─────────────────────────────────────────────────
        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "Network failure", e);
                mainHandler.post(() -> callback.onError(
                    "Network error — check your internet connection.\n(" + e.getMessage() + ")"
                ));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String rawBody = response.body() != null ? response.body().string() : "";

                if (!response.isSuccessful()) {
                    Log.e(TAG, "HTTP " + response.code() + ": " + rawBody);
                    mainHandler.post(() -> callback.onError("Groq API error (HTTP " + response.code() + ")"));
                    return;
                }

                try {
                    JsonObject json = gson.fromJson(rawBody, JsonObject.class);
                    String text = json
                        .getAsJsonArray("choices")
                        .get(0).getAsJsonObject()
                        .getAsJsonObject("message")
                        .get("content").getAsString();

                    mainHandler.post(() -> callback.onSuccess(text.trim()));
                } catch (Exception e) {
                    Log.e(TAG, "Parse error: " + rawBody, e);
                    mainHandler.post(() -> callback.onError("Couldn't read the AI response. Please retry."));
                }
            }
        });
    }

    private String buildSystemPrompt(String spendingContext) {
        return "You are a friendly, practical personal finance advisor helping a Pakistani user " +
               "manage their money better. You have access to their real spending data below.\n\n" +
               "═══ SPENDING DATA ═══\n" +
               spendingContext +
               "═════════════════════\n\n" +
               "Your guidelines:\n" +
               "• Use PKR for all currency amounts.\n" +
               "• Give specific, number-based advice — reference the actual figures.\n" +
               "• Be encouraging and supportive, not judgmental.\n" +
               "• Keep responses concise — under 250 words.\n" +
               "• For follow-up questions, answer them directly and specifically.\n" +
               "• Highlight any category that looks overspent relative to typical spending.\n" +
               "• Use emojis sparingly to make the response feel friendly (1–2 max).";
    }
}
