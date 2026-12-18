package com.financetracker.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.financetracker.constants.AppConstants;
import com.financetracker.data.model.Bill;
import com.financetracker.ui.bills.BillsActivity;

public class NotificationHelper {

    /**
     * Creates the notification channel.
     * Must be called before posting any notifications (safe to call multiple times).
     * Call this in DashboardActivity.onCreate().
     */
    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                AppConstants.NOTIFICATION_CHANNEL_ID,
                AppConstants.NOTIFICATION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Alerts for upcoming bill due dates");
            channel.enableVibration(true);
            channel.setShowBadge(true);

            NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * Fires a reminder notification for a single bill.
     *
     * @param context  Application context
     * @param bill     The bill to remind about
     */
    public static void sendBillReminderNotification(Context context, Bill bill) {
        // Tapping the notification opens the Bills screen
        Intent intent = new Intent(context, BillsActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(
            context,
            bill.getId(),       // unique request code per bill
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String timeText = buildDueText(bill);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(
                context, AppConstants.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("💳 Bill Due: " + bill.getName())
            .setContentText("PKR " + String.format("%.0f", bill.getAmount()) + " " + timeText)
            .setStyle(new NotificationCompat.BigTextStyle()
                .bigText("Your bill " + bill.getName() + " of PKR " +
                    String.format("%.0f", bill.getAmount()) + " is " + timeText +
                    ". Tap to view all bills."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVibrate(new long[]{0, 250, 250, 250});

        try {
            NotificationManagerCompat.from(context).notify(bill.getId(), builder.build());
        } catch (SecurityException e) {
            // POST_NOTIFICATIONS permission not granted on Android 13+ — silently skip
        }
    }

    // ── Private helpers ───────────────────────────────────────────────────

    private static String buildDueText(Bill bill) {
        long days = bill.getDaysUntilDue();
        if (days < 0)  return "OVERDUE by " + Math.abs(days) + " days!";
        if (days == 0) return "due TODAY!";
        if (days == 1) return "due TOMORROW";
        return "due in " + days + " days";
    }
}
