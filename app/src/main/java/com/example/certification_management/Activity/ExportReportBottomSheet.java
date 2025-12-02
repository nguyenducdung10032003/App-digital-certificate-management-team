package com.example.certification_management.Activity;

import android.app.Dialog;
import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.Certificate;
import com.example.certification_management.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * BottomSheet để export summary report
 * - Nếu có certificateId: chỉ export 1 certificate đó
 * - Nếu có userId: export tất cả certificates của user đó
 * <p>
 * Author: Phúc
 * Feature: Export a Summary Report
 */
public class ExportReportBottomSheet extends BottomSheetDialogFragment {

    private static final String TAG = "ExportReportBottomSheet";
    private static final String BASE_URL = "http://10.0.2.2:3000";

    // MOCK MODE - disabled when backend is used
    private static final boolean MOCK_MODE = true;
    private static final String ARG_CERTIFICATE_ID = "certificateId";
    private static final String ARG_USER_ID = "userId";

    private AppDatabase db;
    private OkHttpClient httpClient;

    private ProgressBar progressBar;
    private TextView tvProgress;
    private Button btnCancel, btnExport;

    private int certificateId = -1;
    private int userId = -1;

    /**
     * Factory method - Export TẤT CẢ certificates của user
     */
    public static ExportReportBottomSheet newInstance(int userId) {
        ExportReportBottomSheet fragment = new ExportReportBottomSheet();
        Bundle args = new Bundle();
        args.putInt(ARG_USER_ID, userId);
        fragment.setArguments(args);
        return fragment;
    }

    /**
     * Factory method - Export CHỈ 1 certificate cụ thể
     */
    public static ExportReportBottomSheet newInstanceForCertificate(int certificateId) {
        ExportReportBottomSheet fragment = new ExportReportBottomSheet();
        Bundle args = new Bundle();
        args.putInt(ARG_CERTIFICATE_ID, certificateId);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        View view = LayoutInflater.from(getContext()).inflate(
                R.layout.bottom_sheet_export_report, null);
        dialog.setContentView(view);

        // Get arguments
        if (getArguments() != null) {
            certificateId = getArguments().getInt(ARG_CERTIFICATE_ID, -1);
            userId = getArguments().getInt(ARG_USER_ID, -1);
        }

        // Initialize
        db = AppDatabase.getDatabase(requireContext());
        httpClient = new OkHttpClient();

        Log.d(TAG, "🎯 ExportReportBottomSheet initialized - MOCK_MODE = " + MOCK_MODE);
        Log.d(TAG, "📋 CertificateID: " + certificateId + ", UserID: " + userId);

        initViews(view);
        setupListeners();

        return dialog;
    }

    /**
     * Initialize views
     */
    private void initViews(View view) {
        progressBar = view.findViewById(R.id.progressBar);
        tvProgress = view.findViewById(R.id.tvProgress);
        btnCancel = view.findViewById(R.id.btnCancel);
        btnExport = view.findViewById(R.id.btnExport);
    }

    /**
     * Setup listeners
     */
    private void setupListeners() {
        btnCancel.setOnClickListener(v -> dismiss());
        btnExport.setOnClickListener(v -> generateReport());
    }

    /**
     * Generate report - call API
     */
    private void generateReport() {
        String format = "pdf";
        boolean includeExpired = true;

        Log.d(TAG, "Generating report - Format: " + format + ", Include expired: " + includeExpired);

        // Show loading
        setLoading(true);

        // Get certificates from database
        new Thread(() -> {
            try {
                List<Certificate> certificates;

                // ⚡ Nếu có certificateId -> chỉ export 1 certificate đó
                if (certificateId != -1) {
                    Certificate cert = db.certificateDao().getCertificateById(certificateId);
                    certificates = cert != null ? List.of(cert) : List.of();
                    Log.d(TAG, "📄 Exporting SINGLE certificate: ID=" + certificateId);
                }
                // ⚡ Nếu có userId -> export tất cả certificates của user đó
                else if (userId != -1) {
                    certificates = db.certificateDao().getUserCertificates(userId);
                    Log.d(TAG, "📚 Exporting ALL certificates for user: ID=" + userId);
                }
                // ⚡ Fallback: export tất cả
                else {
                    certificates = db.certificateDao().getAllCertificates();
                    Log.w(TAG, "⚠️ No userId/certificateId provided - exporting ALL certificates");
                }

                // FIX: Kiểm tra Fragment state trước khi update UI
                if (!isAdded() || getActivity() == null) {
                    Log.w(TAG, "Fragment not attached, skipping UI update");
                    return;
                }

                if (certificates.isEmpty()) {
                    getActivity().runOnUiThread(() -> {
                        if (isAdded()) {
                            setLoading(false);
                            Toast.makeText(getContext(), "No certificates found to export",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                    return;
                }

                Log.d(TAG, "✅ Found " + certificates.size() + " certificate(s) to export");

                // Build request
                JSONObject requestBody = buildRequestBody(certificates, format);

                // Call API trên main thread
                getActivity().runOnUiThread(() -> {
                    if (isAdded()) {
                        callExportApi(requestBody);
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Error getting certificates", e);
                // FIX: Exception handling an toàn
                if (getActivity() != null && isAdded()) {
                    getActivity().runOnUiThread(() -> {
                        if (isAdded()) {
                            setLoading(false);
                            Toast.makeText(getContext(), "Error: " + e.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        }).start();
    }

    /**
     * Build JSON request body
     */
    private JSONObject buildRequestBody(List<Certificate> certificates,
                                        String format) throws Exception {
        JSONObject json = new JSONObject();
        json.put("format", format);

        // Add certificates array
        JSONArray certificatesArray = new JSONArray();
        for (Certificate cert : certificates) {
            JSONObject certJson = new JSONObject();
            certJson.put("id", cert.getCertificateId());
            certJson.put("name", cert.getCertificateName());
            certJson.put("issuer", cert.getIssuingOrganization());
            certJson.put("issueDate", cert.getIssueDate().getTime());
            certJson.put("expirationDate", cert.getExpirationDate() != null ? cert.getExpirationDate().getTime() : 0);
            certJson.put("description", cert.getCredentialId() != null ? cert.getCredentialId() : "");
            certificatesArray.put(certJson);
        }
        json.put("certificates", certificatesArray);

        return json;
    }

    /**
     * Call Export API
     */
    private void callExportApi(JSONObject requestBody) {
        // ⭐ MOCK MODE - Test without backend
        if (MOCK_MODE) {
            Log.d(TAG, "🎯 MOCK MODE ACTIVE! Skipping backend call");
            Log.d(TAG, "Request would have been: " + requestBody.toString());

            // FIX: Kiểm tra Fragment state
            if (!isAdded() || getActivity() == null) return;

            getActivity().runOnUiThread(() -> {
                if (!isAdded()) return;

                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                    if (!isAdded()) return;

                    setLoading(false);

                    String mockFileName = "certificates_report_" + System.currentTimeMillis() + ".pdf";

                    // Create actual mock file
                    createMockPdfFile(mockFileName, requestBody);

                    Log.d(TAG, "✅ Mock export completed: " + mockFileName);

                    Toast.makeText(getContext(),
                            "✅ PDF report generated!\nSaved to Downloads/" + mockFileName,
                            Toast.LENGTH_LONG).show();

                    dismiss();
                }, 1500);
            });
            return;
        }

        // REAL MODE - Call backend API
        Log.d(TAG, "⚠️ REAL MODE - Calling backend API at: " + BASE_URL);
        MediaType JSON = MediaType.get("application/json; charset=utf-8");
        RequestBody body = RequestBody.create(requestBody.toString(), JSON);

        Request request = new Request.Builder()
                .url(BASE_URL + "/api/reports/export")
                .post(body)
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e(TAG, "API call failed", e);
                if (getActivity() != null && isAdded()) {
                    getActivity().runOnUiThread(() -> {
                        if (isAdded()) {
                            setLoading(false);
                            Toast.makeText(getContext(),
                                    "Network error: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response)
                    throws IOException {
                String responseBody = response.body() != null ?
                        response.body().string() : "";

                if (getActivity() != null && isAdded()) {
                    getActivity().runOnUiThread(() -> {
                        if (!isAdded()) return;

                        setLoading(false);

                        if (response.isSuccessful()) {
                            try {
                                JSONObject json = new JSONObject(responseBody);
                                String downloadUrl = json.getString("downloadUrl");
                                String fileName = json.getString("fileName");

                                Log.d(TAG, "Report generated successfully: " + downloadUrl);

                                // Download file
                                downloadReport(downloadUrl, fileName);

                                Toast.makeText(getContext(),
                                        "Report generated! Downloading...",
                                        Toast.LENGTH_SHORT).show();

                                dismiss();

                            } catch (Exception e) {
                                Log.e(TAG, "Error parsing response", e);
                                Toast.makeText(getContext(),
                                        "Error parsing response: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            }
                        } else {
                            Log.e(TAG, "Server error: " + response.code());
                            Toast.makeText(getContext(),
                                    "Server error: " + response.code(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        });
    }

    /**
     * Download report file using DownloadManager
     */
    private void downloadReport(String downloadUrl, String fileName) {
        try {
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(downloadUrl));
            request.setTitle("Certificate Report");
            request.setDescription("Downloading " + fileName);
            request.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS, fileName);

            DownloadManager downloadManager = (DownloadManager)
                    requireContext().getSystemService(Context.DOWNLOAD_SERVICE);

            if (downloadManager != null) {
                long downloadId = downloadManager.enqueue(request);
                Log.d(TAG, "Download started with ID: " + downloadId);
            }

        } catch (Exception e) {
            Log.e(TAG, "Error downloading file", e);
            if (isAdded()) {
                Toast.makeText(getContext(),
                        "Error downloading file: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * ⚡ Create real PDF file using Android PDF API
     */
    private void createMockPdfFile(String fileName, JSONObject requestBody) {
        new Thread(() -> {
            try {
                // FIX: Kiểm tra Fragment state
                if (!isAdded() || getActivity() == null) return;

                // Get certificates from JSON
                JSONArray certificates = requestBody.getJSONArray("certificates");

                // Create PDF using Android's built-in PDF API
                android.graphics.pdf.PdfDocument pdfDocument = new android.graphics.pdf.PdfDocument();
                android.graphics.pdf.PdfDocument.PageInfo pageInfo = 
                    new android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create(); // A4
                android.graphics.pdf.PdfDocument.Page page = pdfDocument.startPage(pageInfo);
                
                android.graphics.Canvas canvas = page.getCanvas();
                android.graphics.Paint paint = new android.graphics.Paint();
                paint.setColor(android.graphics.Color.BLACK);
                
                // Title
                paint.setTextSize(24);
                paint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD));
                canvas.drawText("CERTIFICATE REPORT", 50, 50, paint);
                
                // Date & Info
                paint.setTextSize(12);
                paint.setTypeface(android.graphics.Typeface.DEFAULT);
                canvas.drawText("Generated: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                        .format(new Date()), 50, 80, paint);
                canvas.drawText("Total Certificates: " + certificates.length(), 50, 100, paint);
                
                // Draw line
                paint.setStrokeWidth(2);
                canvas.drawLine(50, 110, 545, 110, paint);
                
                int yPosition = 140;
                
                // Draw certificates
                for (int i = 0; i < certificates.length(); i++) {
                    JSONObject cert = certificates.getJSONObject(i);
                    
                    // Certificate number
                    paint.setTextSize(14);
                    paint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD));
                    canvas.drawText("Certificate #" + (i + 1), 50, yPosition, paint);
                    yPosition += 25;
                    
                    // Certificate details
                    paint.setTextSize(11);
                    paint.setTypeface(android.graphics.Typeface.DEFAULT);
                    canvas.drawText("Name: " + cert.getString("name"), 70, yPosition, paint);
                    yPosition += 18;
                    canvas.drawText("Issuer: " + cert.getString("issuer"), 70, yPosition, paint);
                    yPosition += 18;
                    canvas.drawText("Credential: " + cert.getString("description"), 70, yPosition, paint);
                    yPosition += 18;
                    canvas.drawText("Issue Date: " + new SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                            .format(new Date(cert.getLong("issueDate"))), 70, yPosition, paint);
                    yPosition += 18;
                    
                    long expDate = cert.getLong("expirationDate");
                    if (expDate > 0) {
                        canvas.drawText("Expiration: " + new SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                                .format(new Date(expDate)), 70, yPosition, paint);
                        yPosition += 18;
                    }
                    
                    yPosition += 15; // Space between certificates
                    
                    // Check if need new page
                    if (yPosition > 750 && i < certificates.length() - 1) {
                        pdfDocument.finishPage(page);
                        page = pdfDocument.startPage(pageInfo);
                        canvas = page.getCanvas();
                        yPosition = 50;
                    }
                }
                
                pdfDocument.finishPage(page);
                
                // Save to Downloads
                File downloadsDir = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS);
                File file = new File(downloadsDir, fileName);
                
                pdfDocument.writeTo(new FileOutputStream(file));
                pdfDocument.close();
                
                Log.d(TAG, "✅ Real PDF created: " + file.getAbsolutePath());
                
                // Show success message
                final String finalFileName = fileName;
                if (getActivity() != null && isAdded()) {
                    getActivity().runOnUiThread(() -> {
                        if (isAdded()) {
                            Toast.makeText(getContext(),
                                    "✅ PDF saved to Downloads/" + finalFileName,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }

            } catch (Exception e) {
                Log.e(TAG, "Error creating PDF", e);
                if (getActivity() != null && isAdded()) {
                    getActivity().runOnUiThread(() -> {
                        if (isAdded()) {
                            Toast.makeText(getContext(),
                                    "Error creating PDF: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    /**
     * Set loading state
     */
    private void setLoading(boolean loading) {
        if (isAdded()) {
            progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            tvProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
            btnExport.setEnabled(!loading);
        }
    }
}