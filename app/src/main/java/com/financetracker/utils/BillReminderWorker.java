package com.financetracker.utils;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.financetracker.constants.AppConstants;
import com.financetracker.data.dao.BillDao;
import com.financetracker.data.database.AppDatabase;
import com.financetracker.data.model.Bill;

import java.util.List;

/**
 * Runs once daily in the background.
 * Checks for bills due within the next N days and fires notifications.
 * Scheduled by WorkManager in DashboardActivity.
 */
public class BillReminderWorker extends Worker {

    private static final String TAG = "BillReminderWorker";

    public BillReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        Log.d(TAG, "Running daily bill reminder check");

        try {
            BillDao billDao = AppDatabase.getInstance(context).billDao();

            long now           = System.currentTimeMillis();
            long alertWindow   = now + ((long) AppConstants.BILLS_DUE_ALERT_DAYS * 24 * 60 * 60 * 1000L);

            // Fetch unpaid bills due within the alert window
            List<Bill> upcomingBills = billDao.getBillsDueSoon(now, alertWindow);

            Log.d(TAG, "Found " + upcomingBills.size() + " upcoming bill(s)");

            for (Bill bill : upcomingBills) {
                NotificationHelper.sendBillReminderNotification(context, bill);
            }

            return Result.success();

        } catch (Exception e) {
            Log.e(TAG, "Worker failed — will retry", e);
            return Result.retry(); // WorkManager retries with exponential backoff
        }
    }
}
