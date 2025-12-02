package com.example.certification_management.Activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.certification_management.Adapter.CertificateAdapter;
import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.Certificate;
import com.example.certification_management.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;

public class ArchiveActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private CertificateAdapter adapter;
    private AppDatabase db;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private Button btnClearArchive;
    private BottomNavigationView bottomNavigation;

    private List<Certificate> originalCertificates = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_archive);

        db = AppDatabase.getDatabase(getApplicationContext());

        // Chỉ khởi tạo các view cần thiết
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        btnClearArchive = findViewById(R.id.btnClearArchive);
        recyclerView = findViewById(R.id.recyclerViewCertificates);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        bottomNavigation = findViewById(R.id.bottom_navigation);

        loadArchivedCertificates();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNavigation.setSelectedItemId(R.id.nav_archive);
        loadArchivedCertificates();
    }

    private void setupListeners() {
        setupBottomNavigation();

        // Chỉ giữ listener cho nút Clear Archive
        btnClearArchive.setOnClickListener(v -> {
            showClearArchiveConfirmationDialog();
        });
    }

    private void showClearArchiveConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Clear All Archived Certificates");
        builder.setMessage("Are you sure you want to permanently delete all archived certificates? This action cannot be undone.");
        builder.setPositiveButton("Delete All", (dialog, which) -> clearAllArchivedCertificates());
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    public void unarchiveCertificate(int certificateId) {
        progressBar.setVisibility(View.VISIBLE);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            Certificate certificate = db.certificateDao().getCertificateById(certificateId);
            if (certificate != null) {
                certificate.setArchived(false);
                db.certificateDao().update(certificate);
            }

            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Certificate has been restored to main list", Toast.LENGTH_SHORT).show();
                loadArchivedCertificates();
            });
        });
    }

    public void unarchiveMultipleCertificates(List<Integer> certificateIds) {
        progressBar.setVisibility(View.VISIBLE);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            for (int certificateId : certificateIds) {
                Certificate certificate = db.certificateDao().getCertificateById(certificateId);
                if (certificate != null) {
                    certificate.setArchived(false);
                    db.certificateDao().update(certificate);
                }
            }

            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, certificateIds.size() + " certificates restored to main list", Toast.LENGTH_SHORT).show();
                loadArchivedCertificates();
            });
        });
    }

    private void clearAllArchivedCertificates() {
        progressBar.setVisibility(View.VISIBLE);
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        int userId = prefs.getInt("userId", -1);

        if (userId == -1) {
            progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show();
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Certificate> archivedCertificates = db.certificateDao().getArchivedCertificatesByUser(userId);
            for (Certificate cert : archivedCertificates) {
                db.certificateDao().delete(cert);
            }

            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "All archived certificates have been deleted", Toast.LENGTH_SHORT).show();
                loadArchivedCertificates();
            });
        });
    }

    private void loadArchivedCertificates() {
        progressBar.setVisibility(View.VISIBLE);
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        int userId = prefs.getInt("userId", -1);

        if (userId == -1) {
            finish();
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Certificate> certificates = db.certificateDao().getArchivedCertificatesByUser(userId);
            originalCertificates.clear();
            originalCertificates.addAll(certificates);

            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                if (originalCertificates.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                    btnClearArchive.setVisibility(View.GONE);
                } else {
                    tvEmpty.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                    btnClearArchive.setVisibility(View.VISIBLE);
                    adapter = new CertificateAdapter(this, new ArrayList<>(originalCertificates), true, db);
                    adapter.setOnUnarchiveClickListener(new CertificateAdapter.OnUnarchiveClickListener() {
                        @Override
                        public void onUnarchiveClick(int certificateId) {
                            showUnarchiveConfirmationDialog(certificateId);
                        }
                    });
                    recyclerView.setAdapter(adapter);
                }
            });
        });
    }

    private void showUnarchiveConfirmationDialog(int certificateId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Restore Certificate");
        builder.setMessage("Are you sure you want to restore this certificate to the main list?");
        builder.setPositiveButton("Restore", (dialog, which) -> {
            unarchiveCertificate(certificateId);
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_dashboard) {
                startActivity(new Intent(this, CertificateListActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_archive) {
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
                startActivity(new Intent(this, ProfileActivity.class));
                finish();
                return true;
            }
            return false;
        });
    }
}