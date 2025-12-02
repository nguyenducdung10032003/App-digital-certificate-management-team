package com.example.certification_management.Activity;

import android.app.Dialog;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.Certificate;
import com.example.certification_management.Entity.Reminder;
import com.example.certification_management.R;
import com.example.certification_management.Receiver.ConnectivityReceiver;
import com.example.certification_management.Utils.NetworkUtil;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.Calendar;
import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * BottomSheet để set reminder cho certificate expiration
 * Pattern: Giống ShowcaseActivity - logic trực tiếp trong Activity
 * 
 * Author: Phúc
 * Feature: Set Expiration Reminders
 */
public class ReminderBottomSheet extends BottomSheetDialogFragment 
        implements ConnectivityReceiver.ConnectivityListener {

    private static final String TAG = "ReminderBottomSheet";
    private static final String ARG_CERTIFICATE_ID = "certificate_id";
    private static final String ARG_CERTIFICATE_NAME = "certificate_name";
    private static final String ARG_EXPIRATION_DATE = "expiration_date";

    private int certificateId;
    private String certificateName;
    private long expirationDateMillis;
    private AppDatabase db;

    private RadioGroup rgReminderTime;
    private RadioButton rb10Seconds, rb1Week, rb2Weeks, rb1Month, rb3Months;
    private Button btnCancel, btnSetReminder;
    private ProgressBar progressBar;
    private TextView tvNetworkStatus;
    
    private ConnectivityReceiver connectivityReceiver;
    private boolean isConnected = false;

    public static ReminderBottomSheet newInstance(int certificateId, String certificateName, Date expirationDate) {
        ReminderBottomSheet fragment = new ReminderBottomSheet();
        Bundle args = new Bundle();
        args.putInt(ARG_CERTIFICATE_ID, certificateId);
        args.putString(ARG_CERTIFICATE_NAME, certificateName);
        args.putLong(ARG_EXPIRATION_DATE, expirationDate != null ? expirationDate.getTime() : 0);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            certificateId = getArguments().getInt(ARG_CERTIFICATE_ID);
            certificateName = getArguments().getString(ARG_CERTIFICATE_NAME);
            expirationDateMillis = getArguments().getLong(ARG_EXPIRATION_DATE);
        }
        db = AppDatabase.getDatabase(requireContext());
        
        // Khởi tạo ConnectivityReceiver
        connectivityReceiver = new ConnectivityReceiver();
        
        // Kiểm tra kết nối ban đầu
        isConnected = NetworkUtil.isNetworkAvailable(requireContext());
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);

        View view = LayoutInflater.from(getContext())
                .inflate(R.layout.bottom_sheet_reminder, null);
        dialog.setContentView(view);

        initViews(view);
        setupListeners();
        updateNetworkStatus(); // Hiển thị trạng thái mạng ban đầu

        return dialog;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Đăng ký receiver để lắng nghe thay đổi mạng
        ConnectivityReceiver.setConnectivityListener(this);
        IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        requireContext().registerReceiver(connectivityReceiver, filter);
        
        // Cập nhật trạng thái mạng
        isConnected = NetworkUtil.isNetworkAvailable(requireContext());
        updateNetworkStatus();
    }

    @Override
    public void onPause() {
        super.onPause();
        // Hủy đăng ký receiver
        try {
            requireContext().unregisterReceiver(connectivityReceiver);
            ConnectivityReceiver.removeConnectivityListener();
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "Receiver not registered", e);
        }
    }

    @Override
    public void onNetworkConnectionChanged(boolean isConnected, String connectionType) {
        // Callback từ ConnectivityReceiver
        this.isConnected = isConnected;
        if (getActivity() != null) {
            getActivity().runOnUiThread(this::updateNetworkStatus);
        }
    }

    private void initViews(View view) {
        rgReminderTime = view.findViewById(R.id.rgReminderTime);
        rb10Seconds = view.findViewById(R.id.rb10Seconds);
        rb1Week = view.findViewById(R.id.rb1Week);
        rb2Weeks = view.findViewById(R.id.rb2Weeks);
        rb1Month = view.findViewById(R.id.rb1Month);
        rb3Months = view.findViewById(R.id.rb3Months);
        btnCancel = view.findViewById(R.id.btnCancelReminder);
        btnSetReminder = view.findViewById(R.id.btnSetReminder);
        progressBar = view.findViewById(R.id.progressBarReminder);
        tvNetworkStatus = view.findViewById(R.id.tvNetworkStatus);
    }

    private void updateNetworkStatus() {
        if (tvNetworkStatus == null) return;
        
        String connectionType = NetworkUtil.getConnectionType(requireContext());
        
        if (isConnected) {
            tvNetworkStatus.setText("🌐 " + connectionType + " connected");
            tvNetworkStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        } else {
            tvNetworkStatus.setText("⚠️ No internet - Reminders work offline");
            tvNetworkStatus.setTextColor(getResources().getColor(android.R.color.holo_orange_dark));
        }
        tvNetworkStatus.setVisibility(View.VISIBLE);
    }

    private void setupListeners() {
        btnCancel.setOnClickListener(v -> dismiss());

        btnSetReminder.setOnClickListener(v -> {
            int selectedId = rgReminderTime.getCheckedRadioButtonId();
            int daysBefore = getDaysBeforeFromSelection(selectedId);
            String reminderType = getReminderTypeFromSelection(selectedId);
            
            // TEST MODE: 10 seconds
            if (daysBefore == 0) {
                setTestReminder(reminderType);
            } else {
                setReminder(daysBefore, reminderType);
            }
        });
    }

    private int getDaysBeforeFromSelection(int selectedId) {
        if (selectedId == R.id.rb10Seconds) {
            return 0; // TEST MODE
        } else if (selectedId == R.id.rb1Week) {
            return 7;
        } else if (selectedId == R.id.rb2Weeks) {
            return 14;
        } else if (selectedId == R.id.rb1Month) {
            return 30;
        } else if (selectedId == R.id.rb3Months) {
            return 90;
        }
        return 7; // Default
    }

    private String getReminderTypeFromSelection(int selectedId) {
        if (selectedId == R.id.rb10Seconds) {
            return "10 seconds (TEST)";
        } else if (selectedId == R.id.rb1Week) {
            return "1 week before";
        } else if (selectedId == R.id.rb2Weeks) {
            return "2 weeks before";
        } else if (selectedId == R.id.rb1Month) {
            return "1 month before";
        } else if (selectedId == R.id.rb3Months) {
            return "3 months before";
        }
        return "1 week before";
    }

    private void setReminder(int daysBefore, String reminderType) {
        showProgress(true);

        // Tính reminder date
        Calendar expirationCal = Calendar.getInstance();
        expirationCal.setTimeInMillis(expirationDateMillis);
        
        Calendar reminderCal = Calendar.getInstance();
        reminderCal.setTimeInMillis(expirationDateMillis);
        reminderCal.add(Calendar.DAY_OF_YEAR, -daysBefore);
        
        Date reminderDate = reminderCal.getTime();
        Date now = new Date();

        // Check nếu reminder date đã qua
        if (reminderDate.before(now)) {
            showProgress(false);
            Toast.makeText(getContext(), 
                "Cannot set reminder: Certificate expires too soon!", 
                Toast.LENGTH_LONG).show();
            return;
        }

        // Lưu vào database
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                // Xóa reminder cũ nếu có
                db.reminderDao().deleteRemindersForCertificate(certificateId);

                // Tạo reminder mới
                Reminder reminder = new Reminder(certificateId, reminderType, reminderDate);
                long reminderId = db.reminderDao().insert(reminder);

                // Schedule notification với WorkManager
                scheduleNotification(reminderId, reminderDate, daysBefore);

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showProgress(false);
                        Toast.makeText(getContext(), 
                            "Reminder set successfully!", 
                            Toast.LENGTH_SHORT).show();
                        dismiss();
                    });
                }

                Log.d(TAG, "Reminder set for certificate: " + certificateId);
                
            } catch (Exception e) {
                Log.e(TAG, "Error setting reminder", e);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showProgress(false);
                        Toast.makeText(getContext(), 
                            "Error setting reminder: " + e.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void scheduleNotification(long reminderId, Date reminderDate, int daysBefore) {
        // Tính delay time
        long currentTime = System.currentTimeMillis();
        long reminderTime = reminderDate.getTime();
        long delay = reminderTime - currentTime;

        if (delay < 0) {
            delay = 0; // Nếu đã qua thời gian, trigger ngay
        }

        // Tạo data cho Worker
        Data inputData = new Data.Builder()
                .putInt("certificateId", certificateId)
                .putString("certificateName", certificateName)
                .putLong("reminderId", reminderId)
                .putInt("daysBefore", daysBefore)
                .build();

        // Schedule với WorkManager
        OneTimeWorkRequest notificationWork = new OneTimeWorkRequest.Builder(
                com.example.certification_management.Utils.ReminderWorker.class)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(inputData)
                .addTag("reminder_" + certificateId)
                .build();

        WorkManager.getInstance(requireContext()).enqueue(notificationWork);

        Log.d(TAG, "Notification scheduled for " + reminderDate);
    }

    /**
     * TEST MODE: Set reminder for 10 seconds later
     */
    private void setTestReminder(String reminderType) {
        showProgress(true);
        Log.d(TAG, "TEST MODE: Setting 10-second reminder");

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                // Delete old reminders
                db.reminderDao().deleteRemindersForCertificate(certificateId);

                // Create reminder date = now + 10 seconds
                Calendar testCal = Calendar.getInstance();
                testCal.add(Calendar.SECOND, 10);
                Date testReminderDate = testCal.getTime();

                // Save to database
                Reminder reminder = new Reminder(certificateId, reminderType, testReminderDate);
                long reminderId = db.reminderDao().insert(reminder);

                // Schedule notification for 10 seconds later
                Data inputData = new Data.Builder()
                        .putInt("certificateId", certificateId)
                        .putString("certificateName", certificateName)
                        .putLong("reminderId", reminderId)
                        .putInt("daysBefore", 0) // 0 = TEST MODE
                        .build();

                OneTimeWorkRequest testWork = new OneTimeWorkRequest.Builder(
                        com.example.certification_management.Utils.ReminderWorker.class)
                        .setInitialDelay(10, TimeUnit.SECONDS)
                        .setInputData(inputData)
                        .addTag("test_reminder_" + certificateId)
                        .build();

                WorkManager.getInstance(requireContext()).enqueue(testWork);

                Log.d(TAG, "✅ TEST: Notification will appear in 10 seconds!");

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showProgress(false);
                        Toast.makeText(getContext(),
                                "TEST: Notification will appear in 10 seconds!",
                                Toast.LENGTH_LONG).show();
                        dismiss();
                    });
                }

            } catch (Exception e) {
                Log.e(TAG, "Error setting test reminder", e);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showProgress(false);
                        Toast.makeText(getContext(),
                                "Error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void showProgress(boolean show) {
        if (show) {
            progressBar.setVisibility(View.VISIBLE);
            btnSetReminder.setEnabled(false);
            btnCancel.setEnabled(false);
            rgReminderTime.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            btnSetReminder.setEnabled(true);
            btnCancel.setEnabled(true);
            rgReminderTime.setEnabled(true);
        }
    }
}
