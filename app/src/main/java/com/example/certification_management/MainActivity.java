package com.example.certification_management;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.certification_management.Activity.CertificateListActivity;
import com.example.certification_management.Activity.LoginActivity;
import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Utils.NotificationHelper;
import com.example.certification_management.Utils.SupabaseClient;

public class MainActivity extends AppCompatActivity {

    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // ⚡ Initialize notification channel
        NotificationHelper.createNotificationChannel(this);

        // Access the SharedPreferences file
        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);

        // Khởi tạo database
        db = AppDatabase.getDatabase(this);

        // Kiểm tra đăng nhập
        checkLoginStatus();
    }

    private void checkLoginStatus() {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        int userId = prefs.getInt("userId", -1);

        if (userId == -1) {
            // Chưa đăng nhập, chuyển đến LoginActivity
            startActivity(new Intent(this, LoginActivity.class));
        } else {
            // Đã đăng nhập, chuyển đến CertificateListActivity
            startActivity(new Intent(this, CertificateListActivity.class));
        }
        finish();
    }
}