package com.example.certification_management.Activity;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.ShareHistory;
import com.example.certification_management.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Calendar;
import java.util.Date;
import java.util.UUID;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;


public class ShareCertificateBottomSheet extends BottomSheetDialogFragment {

    private static final String TAG = "ShareCertBottomSheet";
    private static final String ARG_CERTIFICATE_ID = "certificate_id";
    private static final String ARG_CERTIFICATE_NAME = "certificate_name";
    
    // Backend URL - Share server
    private static final String BASE_URL = "http://10.0.2.2:4000"; // For emulator
    // private static final String BASE_URL = "http://your-server-ip:4000"; // For real device
    
    // MOCK MODE - disabled when backend is used
    private static final boolean MOCK_MODE = false;

    private int certificateId;
    private String certificateName;
    private AppDatabase db;
    private OkHttpClient httpClient;

    // UI Components
    private RadioGroup rgExpirationTime;
    private RadioButton rb24Hours, rb48Hours, rb72Hours, rb168Hours;
    private Button btnCancel, btnGenerateLink;
    private LinearLayout layoutProgress;

    /**
     * Static factory method để tạo instance của BottomSheet
     */
    public static ShareCertificateBottomSheet newInstance(int certificateId, String certificateName) {
        ShareCertificateBottomSheet fragment = new ShareCertificateBottomSheet();
        Bundle args = new Bundle();
        args.putInt(ARG_CERTIFICATE_ID, certificateId);
        args.putString(ARG_CERTIFICATE_NAME, certificateName);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            certificateId = getArguments().getInt(ARG_CERTIFICATE_ID);
            certificateName = getArguments().getString(ARG_CERTIFICATE_NAME);
        }
        db = AppDatabase.getDatabase(requireContext());
        httpClient = new OkHttpClient(); // Giống ShowcaseActivity
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);

        View view = LayoutInflater.from(getContext())
                .inflate(R.layout.bottom_sheet_share_certificate, null);
        dialog.setContentView(view);

        initViews(view);
        setupListeners();

        return dialog;
    }

    private void initViews(View view) {
        rgExpirationTime = view.findViewById(R.id.rgExpirationTime);
        rb24Hours = view.findViewById(R.id.rb24Hours);
        rb48Hours = view.findViewById(R.id.rb48Hours);
        rb72Hours = view.findViewById(R.id.rb72Hours);
        rb168Hours = view.findViewById(R.id.rb168Hours);
        btnCancel = view.findViewById(R.id.btnCancel);
        btnGenerateLink = view.findViewById(R.id.btnGenerateLink);
        layoutProgress = view.findViewById(R.id.layoutProgress);
    }

    private void setupListeners() {
        btnCancel.setOnClickListener(v -> dismiss());

        btnGenerateLink.setOnClickListener(v -> {
            int expirationHours = getSelectedExpirationHours();
            generateShareLink(expirationHours);
        });
    }

    private int getSelectedExpirationHours() {
        int selectedId = rgExpirationTime.getCheckedRadioButtonId();
        if (selectedId == R.id.rb24Hours) {
            return 24;
        } else if (selectedId == R.id.rb48Hours) {
            return 48;
        } else if (selectedId == R.id.rb72Hours) {
            return 72;
        } else if (selectedId == R.id.rb168Hours) {
            return 168;
        }
        return 24; // Default
    }

    private void generateShareLink(int expirationHours) {
        // Show progress
        showProgress(true);

        // REAL MODE - Call backend API
        // Tạo JSON request body - Match backend API
        JSONObject requestBody = new JSONObject();
        try {
            // Backend expects: userId, certificateId
            requestBody.put("userId", "user_" + System.currentTimeMillis()); // Or get from session
            requestBody.put("certificateId", String.valueOf(certificateId));
        } catch (JSONException e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Error creating request", Toast.LENGTH_SHORT).show();
            showProgress(false);
            return;
        }

        // Tạo HTTP request - Call share backend
        Request request = new Request.Builder()
                .url(BASE_URL + "/api/share")
                .post(RequestBody.create(
                        MediaType.parse("application/json"),
                        requestBody.toString()
                ))
                .build();

        // Gọi API
        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showProgress(false);
                        Toast.makeText(getContext(), 
                            "Network error: " + e.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                    });
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                final String responseBody = response.body().string();

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showProgress(false);

                        try {
                            JSONObject jsonResponse = new JSONObject(responseBody);

                            // Backend returns: { url, token }
                            if (jsonResponse.has("url")) {
                                String shareUrl = jsonResponse.getString("url");
                                String shareId = jsonResponse.optString("token", "");
                                
                                // Lưu vào database (không cần email)
                                saveShareHistory(shareUrl, shareId, expirationHours);
                                
                                // Share URL
                                shareUrl(shareUrl);
                                
                                // Đóng bottom sheet
                                dismiss();
                                
                                Toast.makeText(getContext(), 
                                    "Share link generated successfully!", 
                                    Toast.LENGTH_SHORT).show();
                            } else {
                                String message = jsonResponse.optString("error", "Unknown error");
                                Toast.makeText(getContext(), 
                                    "Error: " + message, 
                                    Toast.LENGTH_SHORT).show();
                            }
                        } catch (JSONException e) {
                            Toast.makeText(getContext(), 
                                "Error parsing response", 
                                Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        });
    }

    private void saveShareHistory(String shareUrl, String shareId, int expirationHours) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                // Tính expiration date
                Calendar calendar = Calendar.getInstance();
                calendar.add(Calendar.HOUR_OF_DAY, expirationHours);
                Date expirationDate = calendar.getTime();

                // Tạo ShareHistory entity
                ShareHistory shareHistory = new ShareHistory(
                    certificateId,
                    "Shared via link", // No email needed
                    shareUrl,
                    expirationDate
                );

                // Lưu vào database
                db.shareHistoryDao().insert(shareHistory);
                
                Log.d(TAG, "Share history saved to database");
            } catch (Exception e) {
                Log.e(TAG, "Error saving share history", e);
            }
        });
    }

    private void shareUrl(String shareUrl) {
        try {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            
            String shareMessage = "I'm sharing my certificate '" + certificateName + "' with you.\n\n" +
                    "You can view and verify it here:\n" + shareUrl + "\n\n" +
                    "This link is time-limited and secure.";
            
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Certificate: " + certificateName);
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);

            // Tạo chooser để user chọn app để share
            Intent chooser = Intent.createChooser(shareIntent, "Share certificate via");
            startActivity(chooser);
            
        } catch (Exception e) {
            Log.e(TAG, "Error sharing URL", e);
            Toast.makeText(getContext(), 
                "Error sharing link: " + e.getMessage(), 
                Toast.LENGTH_SHORT).show();
        }
    }

    private void showProgress(boolean show) {
        if (show) {
            layoutProgress.setVisibility(View.VISIBLE);
            btnGenerateLink.setEnabled(false);
            btnCancel.setEnabled(false);
            rgExpirationTime.setEnabled(false);
        } else {
            layoutProgress.setVisibility(View.GONE);
            btnGenerateLink.setEnabled(true);
            btnCancel.setEnabled(true);
            rgExpirationTime.setEnabled(true);
        }
    }
}
