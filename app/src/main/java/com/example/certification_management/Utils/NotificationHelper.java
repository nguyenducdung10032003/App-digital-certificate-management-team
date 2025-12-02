package com.example.certification_management.Utils;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.certification_management.MainActivity;
import com.example.certification_management.R;

/**
 * Helper class để tạo và hiển thị notifications
 *
 * Feature: Set Expiration Reminders
 */
public class NotificationHelper {

    private static final String TAG = "NotificationHelper";
    private static final String CHANNEL_ID = "certificate_reminders";
    private static final String CHANNEL_NAME = "Certificate Reminders";
    private static final String CHANNEL_DESCRIPTION = "Notifications for certificate expiration reminders";

    /**
     * Tạo notification channel (Android 8.0+)
     */
    public static void createNotificationChannel(Context context) {
        Log.d(TAG, "Creating notification channel...");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(CHANNEL_DESCRIPTION);
            channel.enableVibration(true);
            channel.enableLights(true);

            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
                Log.d(TAG, "✅ Notification channel created!");
            } else {
                Log.e(TAG, "❌ NotificationManager is null");
            }
        } else {
            Log.d(TAG, "Android < O, no channel needed");
        }
    }

    /**
     * Hiển thị notification reminder
     */
    public static void showReminderNotification(Context context, int certificateId, 
                                                String certificateName, int daysBefore) {
        Log.d(TAG, "showReminderNotification called");
        Log.d(TAG, "Certificate: " + certificateName + ", daysBefore: " + daysBefore);
        
        createNotificationChannel(context);

        //Check notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) 
                    != PackageManager.PERMISSION_GRANTED) {
                Log.e(TAG, "❌ POST_NOTIFICATIONS permission not granted!");
                Log.e(TAG, "Go to: Settings → Apps → Your App → Notifications → ENABLE");
                return;
            }
        }

        // Tạo intent để mở app khi click notification
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        intent.putExtra("CERTIFICATE_ID", certificateId);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                certificateId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Tạo notification content
        String title;
        String message;
        
        if (daysBefore == 0) {
            title = "⚡ TEST NOTIFICATION - Success!";
            message = String.format(
                    "This is a test notification for '%s'. Your notification system is working correctly!",
                    certificateName
            );
        } else {
            // Normal mode
            title = "Certificate Expiring Soon!";
            message = String.format(
                    "Your certificate '%s' will expire in %d days. Please renew it soon!",
                    certificateName,
                    daysBefore
            );
        }
        
        Log.d(TAG, "Building notification: " + title);

        // Build notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info) // Use system icon
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        // Hiển thị notification
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        
        try {
            notificationManager.notify(certificateId, builder.build());
            Log.d(TAG, "✅ Notification displayed successfully!");
        } catch (SecurityException e) {
            Log.e(TAG, "❌ SecurityException: " + e.getMessage());
            Log.e(TAG, "Need to grant POST_NOTIFICATIONS permission!");
        }
    }
}
