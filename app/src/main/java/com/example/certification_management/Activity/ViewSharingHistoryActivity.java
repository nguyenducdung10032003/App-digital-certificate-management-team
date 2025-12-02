package com.example.certification_management.Activity;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.certification_management.Adapter.SharingHistoryAdapter;
import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.ShareHistory;
import com.example.certification_management.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ViewSharingHistoryActivity extends AppCompatActivity implements SharingHistoryAdapter.OnSharingEventListener {

    private RecyclerView recyclerView;
    private SharingHistoryAdapter adapter;
    private ProgressBar progressBar;
    private TextView tvEmptyState;
    private LinearLayout llErrorState;
    private TextView tvError;
    private Button btnRetry, btnRefresh;
    private Spinner spinnerFilter;
    private BottomNavigationView bottomNavigation;

    private List<ShareHistory> allShareHistories = new ArrayList<>();
    private AppDatabase db;
    private int currentUserId;
    private int certificateId = -1; // -1 means all certificates

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_sharing_history);

        // Get certificate ID if provided (optional)
        if (getIntent().hasExtra("CERTIFICATE_ID")) {
            certificateId = getIntent().getIntExtra("CERTIFICATE_ID", -1);
        }

        initializeComponents();
        setupListeners();
        setupBottomNavigation();
        loadSharingHistory();
    }

    private void initializeComponents() {
        // Initialize database
        db = AppDatabase.getDatabase(this);

        // Get current user ID
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        currentUserId = prefs.getInt("userId", -1);

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewSharingHistory);
        progressBar = findViewById(R.id.progressBar);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        llErrorState = findViewById(R.id.llErrorState);
        tvError = findViewById(R.id.tvError);
        btnRetry = findViewById(R.id.btnRetry);
        btnRefresh = findViewById(R.id.btnRefresh);
        spinnerFilter = findViewById(R.id.spinnerFilter);
        bottomNavigation = findViewById(R.id.bottom_navigation);

        // Setup RecyclerView
        adapter = new SharingHistoryAdapter(new ArrayList<>(), this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Setup filter spinner
        setupFilterSpinner();
    }

    private void setupFilterSpinner() {
        String[] filterOptions = {"All", "Active", "Expired", "Revoked"};
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, filterOptions);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilter.setAdapter(spinnerAdapter);
    }

    private void setupListeners() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnRefresh.setOnClickListener(v -> loadSharingHistory());
        btnRetry.setOnClickListener(v -> loadSharingHistory());

        spinnerFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedFilter = parent.getItemAtPosition(position).toString();
                filterSharingEvents(selectedFilter);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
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
                startActivity(new Intent(this, ShowcaseActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_profile) {
                return true;
            }
            return false;
        });
    }

    private void loadSharingHistory() {
        showLoadingState();

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                List<ShareHistory> histories;
                if (certificateId == -1) {
                    // Load all sharing events for user
                    histories = db.shareHistoryDao().getShareHistoryByUserId(currentUserId);
                } else {
                    // Load sharing events for specific certificate
                    histories = db.shareHistoryDao().getShareHistoryByCertificateId(certificateId);
                }

                runOnUiThread(() -> {
                    allShareHistories = histories;
                    applyCurrentFilter();
                    showContentState();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    showErrorState("Database error: " + e.getMessage());
                });
            }
        });
    }

    private void filterSharingEvents(String filter) {
        List<ShareHistory> filteredList = new ArrayList<>();

        for (ShareHistory history : allShareHistories) {
            boolean matchesFilter = false;

            switch (filter) {
                case "All":
                    matchesFilter = true;
                    break;
                case "Active":
                    matchesFilter = history.isActive() &&
                            (history.getExpirationDate() == null ||
                                    history.getExpirationDate().after(new Date()));
                    break;
                case "Expired":
                    matchesFilter = history.getExpirationDate() != null &&
                            history.getExpirationDate().before(new Date());
                    break;
                case "Revoked":
                    matchesFilter = !history.isActive();
                    break;
            }

            if (matchesFilter) {
                filteredList.add(history);
            }
        }

        adapter.updateData(filteredList);
        updateEmptyState(filteredList.isEmpty());
    }

    private void applyCurrentFilter() {
        String currentFilter = spinnerFilter.getSelectedItem().toString();
        filterSharingEvents(currentFilter);
    }

    private void updateEmptyState(boolean isEmpty) {
        tvEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    // UI State Management
    private void showLoadingState() {
        progressBar.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        tvEmptyState.setVisibility(View.GONE);
        llErrorState.setVisibility(View.GONE);
    }

    private void showContentState() {
        progressBar.setVisibility(View.GONE);
        llErrorState.setVisibility(View.GONE);
        updateEmptyState(allShareHistories.isEmpty());
    }

    private void showErrorState(String errorMessage) {
        progressBar.setVisibility(View.GONE);
        recyclerView.setVisibility(View.GONE);
        tvEmptyState.setVisibility(View.GONE);
        llErrorState.setVisibility(View.VISIBLE);
        tvError.setText(errorMessage);
    }

    // Adapter Event Listeners
    @Override
    public void onViewDetails(ShareHistory event) {
        showSharingDetailsDialog(event);
    }

    @Override
    public void onRevokeAccess(ShareHistory event) {
        revokeSharingAccess(event);
    }

    @Override
    public void onCopyLink(ShareHistory event) {
        copyShareLinkToClipboard(event);
    }

    private void showSharingDetailsDialog(ShareHistory event) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Sharing Details")
                .setMessage(
                        "Recipient: " + event.getRecipientEmail() + "\n" +
                                "Shared: " + (event.getCreatedAt() != null ?
                                new SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault()).format(event.getCreatedAt()) : "Unknown") + "\n" +
                                "Expires: " + (event.getExpirationDate() != null ?
                                new SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault()).format(event.getExpirationDate()) : "Never") + "\n" +
                                "Access Count: " + event.getAccessCount() + "\n" +
                                "Last Accessed: " + (event.getAccessedAt() != null ?
                                new SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault()).format(event.getAccessedAt()) : "Never")
                )
                .setPositiveButton("Close", null)
                .show();
    }

    private void revokeSharingAccess(ShareHistory event) {
        new AlertDialog.Builder(this)
                .setTitle("Revoke Access")
                .setMessage("Are you sure you want to revoke access for " + event.getRecipientEmail() + "?")
                .setPositiveButton("Revoke", (dialog, which) -> {
                    performRevokeAccess(event);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performRevokeAccess(ShareHistory event) {
        showLoadingState();

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                db.shareHistoryDao().revokeShareAccess(event.getShareId());

                runOnUiThread(() -> {
                    showContentState();
                    Toast.makeText(this, "Access revoked successfully", Toast.LENGTH_SHORT).show();
                    loadSharingHistory(); // Refresh list
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    showErrorState("Failed to revoke access: " + e.getMessage());
                });
            }
        });
    }

    private void copyShareLinkToClipboard(ShareHistory event) {
        if (event.getShareUrl() != null && !event.getShareUrl().isEmpty()) {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Share Link", event.getShareUrl());
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "Share link copied to clipboard", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "No share link available", Toast.LENGTH_SHORT).show();
        }
    }
}