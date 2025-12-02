package com.example.certification_management.Utils;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.certification_management.DataHelper.AppDatabase;

/**
 * Worker để hiển thị notification reminder cho certificate expiration
 * Được schedule bởi ReminderBottomSheet
 * 
 * Author: Phúc
 * Feature: Set Expiration Reminders
 */
public class ReminderWorker extends Worker {

    private static final String TAG = "ReminderWorker";

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            // Lấy data từ input
            int certificateId = getInputData().getInt("certificateId", -1);
            String certificateName = getInputData().getString("certificateName");
            long reminderId = getInputData().getLong("reminderId", -1);
            int daysBefore = getInputData().getInt("daysBefore", 7);

            if (certificateId == -1 || certificateName == null) {
                Log.e(TAG, "Invalid input data");
                return Result.failure();
            }

            Log.d(TAG, "Processing reminder for certificate: " + certificateName);

            // Hiển thị notification
            NotificationHelper.showReminderNotification(
                    getApplicationContext(),
                    certificateId,
                    certificateName,
                    daysBefore
            );

            // Mark reminder as sent trong database
            if (reminderId != -1) {
                AppDatabase db = AppDatabase.getDatabase(getApplicationContext());
                db.reminderDao().markAsSent((int) reminderId);
            }

            Log.d(TAG, "Reminder notification sent successfully");
            return Result.success();

        } catch (Exception e) {
            Log.e(TAG, "Error in ReminderWorker", e);
            return Result.failure();
        }
    }
}
