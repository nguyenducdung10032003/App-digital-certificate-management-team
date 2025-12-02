package com.example.certification_management.Activity;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.certification_management.Adapter.ShowcaseAdapter;
import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.Certificate;
import com.example.certification_management.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ShowcaseActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ShowcaseAdapter adapter;
    private AppDatabase db;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private Button btnGenerate;
    private EditText etCustomSlug, etPortfolioTitle, etPortfolioDescription;
    private Toolbar toolbar;
    private BottomNavigationView bottomNavigation;
    private List<Certificate> certificateList;
    private List<Integer> selectedCertificateIds;
    private OkHttpClient httpClient;

    private static final String BASE_URL = "http://10.0.2.2:3000"; // For emulator
    // private static final String BASE_URL = "http://your-server-ip:3000"; // For real device

    // Option 2: Nếu Option 1 không hoạt động
//    private static final String BASE_URL = "http://localhost:3000";

//    // Option 3: Cho Genymotion hoặc máy ảo khác
//    private static final String BASE_URL = "http://10.0.3.2:3000";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_showcase);

        db = AppDatabase.getDatabase(getApplicationContext());
        certificateList = new ArrayList<>();
        selectedCertificateIds = new ArrayList<>();
        httpClient = new OkHttpClient();

        initViews();
        setupToolbar();
        loadCertificates();
        setupBottomNavigation();
        setupListeners();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        recyclerView = findViewById(R.id.recyclerViewShowcase);
        btnGenerate = findViewById(R.id.btnGenerate);
        etCustomSlug = findViewById(R.id.etCustomSlug);
        etPortfolioTitle = findViewById(R.id.etPortfolioTitle);
        etPortfolioDescription = findViewById(R.id.etPortfolioDescription);
        bottomNavigation = findViewById(R.id.bottom_navigation);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_dashboard) {
                startActivity(new Intent(this, CertificateListActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_archive) {
                startActivity(new Intent(this, ArchiveActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_add_cert) {
                startActivity(new Intent(this, UploadCertificateActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_manage_tags) {
                startActivity(new Intent(this, TagManagementActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_showcase) {
                return true;
            } else if (itemId == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                finish();
                return true;
            }
            return false;
        });

        // Đặt item được chọn là "Showcase"
        bottomNavigation.setSelectedItemId(R.id.nav_showcase);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void loadCertificates() {
        progressBar.setVisibility(View.VISIBLE);
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        int userId = prefs.getInt("userId", -1);

        if (userId == -1) {
            finish();
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Certificate> certificates = db.certificateDao().getUserCertificates(userId);
            certificateList.clear();
            certificateList.addAll(certificates);

            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                if (certificateList.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                    btnGenerate.setEnabled(false);
                } else {
                    tvEmpty.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                    adapter = new ShowcaseAdapter(certificateList, new ShowcaseAdapter.OnCertificateCheckListener() {
                        @Override
                        public void onCertificateChecked(int certificateId, boolean isChecked) {
                            if (isChecked) {
                                if (!selectedCertificateIds.contains(certificateId)) {
                                    selectedCertificateIds.add(certificateId);
                                }
                            } else {
                                selectedCertificateIds.remove(Integer.valueOf(certificateId));
                            }
                            updateGenerateButtonState();
                        }
                    });
                    recyclerView.setAdapter(adapter);
                    updateGenerateButtonState();
                }
            });
        });
    }

    private void updateGenerateButtonState() {
        btnGenerate.setEnabled(!selectedCertificateIds.isEmpty());
    }

    private void setupListeners() {
        btnGenerate.setOnClickListener(v -> generatePublicPortfolio());
    }

    private void generatePublicPortfolio() {
        if (selectedCertificateIds.isEmpty()) {
            Toast.makeText(this, "Please select at least one certificate", Toast.LENGTH_SHORT).show();
            return;
        }

        // Tạo các biến final
        final String customSlug = etCustomSlug.getText().toString().trim();
        final String title = etPortfolioTitle.getText().toString().trim();
        final String description = etPortfolioDescription.getText().toString().trim();

        final String finalTitle = title.isEmpty() ? "My Certificates" : title;

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        final int userId = prefs.getInt("userId", -1);

        progressBar.setVisibility(View.VISIBLE);
        btnGenerate.setEnabled(false);

        // Lấy thông tin chi tiết certificates từ database
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                List<Certificate> detailedCertificates = new ArrayList<>();

                // Lấy thông tin chi tiết cho từng certificate được chọn
                for (Integer certId : selectedCertificateIds) {
                    Certificate cert = db.certificateDao().getCertificateById(certId);
                    if (cert != null) {
                        detailedCertificates.add(cert);
                    }
                }

                // Tạo JSON request với thông tin chi tiết certificates
                JSONObject requestBody = new JSONObject();
                requestBody.put("userId", userId);
                requestBody.put("customSlug", customSlug);
                requestBody.put("title", finalTitle);
                requestBody.put("description", description);

                // Tạo mảng certificates với thông tin chi tiết
                JSONArray certificatesArray = new JSONArray();
                SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

                for (Certificate cert : detailedCertificates) {
                    JSONObject certObject = new JSONObject();
                    certObject.put("certificateId", cert.getCertificateId());
                    certObject.put("certificateName", cert.getCertificateName());
                    certObject.put("issuingOrganization", cert.getIssuingOrganization());
                    certObject.put("credentialId", cert.getCredentialId() != null ? cert.getCredentialId() : "");

                    // Format dates
                    certObject.put("issueDate", cert.getIssueDate() != null ?
                            dateFormat.format(cert.getIssueDate()) : "");
                    certObject.put("expirationDate", cert.getExpirationDate() != null ?
                            dateFormat.format(cert.getExpirationDate()) : "");

                    certObject.put("fileUrl", cert.getFileUrl() != null ? cert.getFileUrl() : "");

                    certificatesArray.put(certObject);
                }

                requestBody.put("certificates", certificatesArray);

                Request request = new Request.Builder()
                        .url(BASE_URL + "/api/portfolios")
                        .post(RequestBody.create(
                                MediaType.parse("application/json"),
                                requestBody.toString()
                        ))
                        .build();

                httpClient.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        runOnUiThread(() -> {
                            progressBar.setVisibility(View.GONE);
                            btnGenerate.setEnabled(true);
                            Toast.makeText(ShowcaseActivity.this, "Network error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        });
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        final String responseBody = response.body().string();

                        runOnUiThread(() -> {
                            progressBar.setVisibility(View.GONE);
                            btnGenerate.setEnabled(true);

                            try {
                                JSONObject jsonResponse = new JSONObject(responseBody);

                                if (jsonResponse.getBoolean("success")) {
                                    String publicUrl = jsonResponse.getString("publicUrl");
                                    showSuccessDialog(publicUrl);
                                } else {
                                    String message = jsonResponse.getString("message");
                                    Toast.makeText(ShowcaseActivity.this, "Error: " + message, Toast.LENGTH_SHORT).show();
                                }
                            } catch (JSONException e) {
                                Toast.makeText(ShowcaseActivity.this, "Error parsing response", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnGenerate.setEnabled(true);
                    Toast.makeText(ShowcaseActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void showSuccessDialog(String publicUrl) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Portfolio Created Successfully!");
        builder.setMessage("Your public portfolio is available at:\n\n" + publicUrl);

        builder.setPositiveButton("Copy Link", (dialog, which) -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Portfolio URL", publicUrl);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "Link copied to clipboard", Toast.LENGTH_SHORT).show();
        });

        builder.setNegativeButton("Open in Browser", (dialog, which) -> {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(publicUrl));
            startActivity(browserIntent);
        });

        builder.setNeutralButton("Close", null);
        builder.show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}