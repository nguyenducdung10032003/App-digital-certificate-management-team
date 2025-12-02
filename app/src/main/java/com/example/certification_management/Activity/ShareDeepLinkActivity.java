package com.example.certification_management.Activity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.Certificate;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Activity để handle deep link khi user click vào share link
 * Sẽ verify token với backend và redirect đến CertificateDetailActivity
 */
public class ShareDeepLinkActivity extends AppCompatActivity {

    private static final String TAG = "ShareDeepLinkActivity";
    private static final String BASE_URL = "http://10.0.2.2:4000"; // Backend URL

    private OkHttpClient httpClient;
    private AppDatabase db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Add a simple loading UI
        setContentView(android.R.layout.activity_list_item);

        httpClient = new OkHttpClient();
        db = AppDatabase.getDatabase(this);

        // Get intent data
        Intent intent = getIntent();
        Uri data = intent.getData();

        Log.d(TAG, "ShareDeepLinkActivity started");
        Log.d(TAG, "Intent action: " + intent.getAction());
        Log.d(TAG, "Intent data: " + (data != null ? data.toString() : "null"));

        if (data != null) {
            handleDeepLink(data);
        } else {
            Log.e(TAG, "No URI data in intent");
            Toast.makeText(this, "Invalid share link - no data", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void handleDeepLink(Uri uri) {
        Log.d(TAG, "Deep link received: " + uri.toString());

        // Extract token from URL
        // Format: certapp://share/TOKEN or http://localhost:4000/share/TOKEN
        String path = uri.getPath();
        if (path == null || path.isEmpty()) {
            Toast.makeText(this, "Invalid link format", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Remove leading slash and "share/" prefix
        String token = path.replaceFirst("^/share/", "").replaceFirst("^/", "");

        if (token.isEmpty()) {
            Toast.makeText(this, "No token found in link", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Log.d(TAG, "Token extracted: " + token);

        // Verify token with backend
        verifyTokenAndOpenCertificate(token);
    }

    private void verifyTokenAndOpenCertificate(String token) {
        // Show loading
        Toast.makeText(this, "Verifying share link...", Toast.LENGTH_SHORT).show();

        // Call backend to verify token and get certificate info
        Request request = new Request.Builder()
                .url(BASE_URL + "/api/share/verify/" + token)
                .get()
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    Log.e(TAG, "Network error", e);
                    Toast.makeText(ShareDeepLinkActivity.this,
                            "Network error: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                    finish();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                final String responseBody = response.body() != null ?
                        response.body().string() : "";

                runOnUiThread(() -> {
                    try {
                        if (!response.isSuccessful()) {
                            Toast.makeText(ShareDeepLinkActivity.this,
                                    "Invalid or expired link",
                                    Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }

                        JSONObject json = new JSONObject(responseBody);
                        String certificateId = json.getString("certificateId");
                        String userId = json.optString("userId", "");

                        Log.d(TAG, "Certificate verified: " + certificateId);

                        // Try to find certificate in local database
                        findAndOpenCertificate(certificateId);

                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing response", e);
                        Toast.makeText(ShareDeepLinkActivity.this,
                                "Error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
            }
        });
    }

    private void findAndOpenCertificate(String certificateIdStr) {
        new Thread(() -> {
            try {
                Log.d(TAG, "Searching for certificate: " + certificateIdStr);

                // Try to parse as integer
                int certId = Integer.parseInt(certificateIdStr);

                // Query database
                Certificate cert = db.certificateDao().getCertificateById(certId);

                runOnUiThread(() -> {
                    if (cert != null) {
                        // Certificate found - open detail
                        Log.d(TAG, "Certificate found in local DB: " + cert.getCertificateName());
                        Intent intent = new Intent(ShareDeepLinkActivity.this,
                                CertificateDetailActivity.class);
                        intent.putExtra("certificate_id", certId);
                        startActivity(intent);
                        finish();
                    } else {
                        // Certificate not found locally
                        Log.w(TAG, "Certificate ID " + certId + " not found in local database");
                        Toast.makeText(ShareDeepLinkActivity.this,
                                "Certificate ID: " + certId + "\n\n" +
                                "This certificate is not in your collection.\n" +
                                "It belongs to another user who shared it with you.",
                                Toast.LENGTH_LONG).show();

                        // Navigate to main activity
                        Intent intent = new Intent(ShareDeepLinkActivity.this,
                                CertificateListActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    }
                });

            } catch (NumberFormatException e) {
                Log.e(TAG, "Invalid certificate ID format: " + certificateIdStr, e);
                runOnUiThread(() -> {
                    Toast.makeText(ShareDeepLinkActivity.this,
                            "Invalid certificate ID format: " + certificateIdStr,
                            Toast.LENGTH_LONG).show();
                    finish();
                });
            } catch (Exception e) {
                Log.e(TAG, "Error querying database", e);
                runOnUiThread(() -> {
                    Toast.makeText(ShareDeepLinkActivity.this,
                            "Database error: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
        }).start();
    }
}
