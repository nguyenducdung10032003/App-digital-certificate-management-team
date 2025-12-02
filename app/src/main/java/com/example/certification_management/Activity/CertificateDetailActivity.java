package com.example.certification_management.Activity;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.Certificate;
import com.example.certification_management.Entity.CertificateTag;
import com.example.certification_management.Entity.Tag;
import com.example.certification_management.R;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CertificateDetailActivity extends AppCompatActivity {

    // UI Components
    private TextView tvName, tvIssuer, tvCredentialId, tvIssueDate, tvExpirationDate, tvArchivedStatus;
    private ImageView ivCertificateImage;
    private ChipGroup chipGroupTags;
    private Button btnShare, btnEdit, btnArchive, btnDelete, btnUnarchive, btnAddTag, btnSetReminder, btnExportReport;
    private Toolbar toolbar;

    // Database
    private AppDatabase db;
    private int certificateId;
    private Certificate currentCertificate;
    private List<Tag> currentCertificateTags;
    private List<Tag> allTags;
    private static final int EDIT_CERTIFICATE_REQUEST = 1001;

    // ⚡ Notification permission launcher
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    Log.d("CertificateDetail", "Notification permission granted!");
                    Toast.makeText(this, "Notification permission granted!", Toast.LENGTH_SHORT).show();
                } else {
                    Log.e("CertificateDetail", "Notification permission denied!");
                    Toast.makeText(this, "Notification permission required for reminders", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_certificate_detail);

        db = AppDatabase.getDatabase(getApplicationContext());
        currentCertificateTags = new ArrayList<>();
        allTags = new ArrayList<>();

        // ⚡ Request notification permission for Android 13+
        requestNotificationPermission();

        // Get the certificate ID from the intent
        certificateId = getIntent().getIntExtra("CERTIFICATE_ID", -1);
        if (certificateId == -1) {
            certificateId = getIntent().getIntExtra("certificate_id", -1);
        }
        
        if (certificateId == -1) {
            finish();
            return;
        }

        initViews();
        setupToolbar();
        setupListeners();
        loadCertificateDetails();
        loadAllTags();
    }
    @Override
    protected void onResume() {
        super.onResume();
        loadCertificateDetails();
    }
    /**
     * ⚡ Request notification permission for Android 13+
     */
    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                Log.d("CertificateDetail", "⚡ Requesting notification permission...");
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                Log.d("CertificateDetail", "Notification permission already granted");
            }
        }
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        tvName = findViewById(R.id.tvDetailName);
        tvIssuer = findViewById(R.id.tvDetailIssuer);
        tvCredentialId = findViewById(R.id.tvDetailCredentialId);
        tvIssueDate = findViewById(R.id.tvDetailIssueDate);
        tvExpirationDate = findViewById(R.id.tvDetailExpirationDate);
        tvArchivedStatus = findViewById(R.id.tvArchivedStatus);
        ivCertificateImage = findViewById(R.id.ivCertificateImage);
        chipGroupTags = findViewById(R.id.chipGroupTags);
        btnShare = findViewById(R.id.btnShare);
        btnEdit = findViewById(R.id.btnEdit);
        btnArchive = findViewById(R.id.btnArchive);
        btnDelete = findViewById(R.id.btnDelete);
        btnUnarchive = findViewById(R.id.btnUnarchive);
        btnAddTag = findViewById(R.id.btnAddTag);
        btnSetReminder = findViewById(R.id.btnSetReminder);
        btnExportReport = findViewById(R.id.btnExportReport);
    }

    /**
     * Thiết lập Toolbar, bật nút Up (Back button) và đặt tiêu đề cố định.
     */
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            // Thiết lập tiêu đề Toolbar là "Certificate Detail" cố định
            getSupportActionBar().setDisplayShowTitleEnabled(true);
            getSupportActionBar().setTitle("Certificate Detail"); // <-- Đặt tiêu đề cố định
        }
    }

    private void setupListeners() {
        // Share Certificate
        btnShare.setOnClickListener(v -> {
            if (currentCertificate != null) {
                ShareCertificateBottomSheet.newInstance(certificateId, currentCertificate.getCertificateName())
                        .show(getSupportFragmentManager(), "ShareBottomSheet");
            }
        });

        // Set Reminder
        btnSetReminder.setOnClickListener(v -> {
            if (currentCertificate != null) {
                ReminderBottomSheet.newInstance(certificateId, currentCertificate.getCertificateName(), currentCertificate.getExpirationDate())
                        .show(getSupportFragmentManager(), "ReminderBottomSheet");
            }
        });

        // Export Report
        btnExportReport.setOnClickListener(v -> {
            // Xuất CHỈ certificate đang xem
            ExportReportBottomSheet.newInstanceForCertificate(certificateId)
                    .show(getSupportFragmentManager(), "ExportBottomSheet");
        });

        // Set listener for the Edit button to show a Toast
        btnEdit.setOnClickListener(v -> {
            if (currentCertificate != null) {
                Intent intent = new Intent(CertificateDetailActivity.this, EditCertificateActivity.class);
                intent.putExtra("CERTIFICATE_ID", currentCertificate.getCertificateId());
                startActivityForResult(intent, EDIT_CERTIFICATE_REQUEST);
            }
        });

        btnArchive.setOnClickListener(v -> {
            showArchiveConfirmationDialog();
        });

        // Set listener for the Delete button
        btnDelete.setOnClickListener(v -> {
            showDeleteConfirmationDialog();
        });

        // Set listener for the Unarchive button
        btnUnarchive.setOnClickListener(v -> {
            showUnarchiveConfirmationDialog();
        });
        btnAddTag.setOnClickListener(v -> showAddTagDialog());
        // Set listener for the image to open in full screen
        ivCertificateImage.setOnClickListener(v -> {
            if (currentCertificate != null && currentCertificate.getFileUrl() != null && !currentCertificate.getFileUrl().isEmpty()) {
                Intent intent = new Intent(CertificateDetailActivity.this, FullScreenImageActivity.class);
                intent.putExtra("IMAGE_URL", currentCertificate.getFileUrl());
                startActivity(intent);
            }
        });
    }

    private void loadCertificateDetails() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            // Fetch certificate and its tags from the database
            currentCertificate = db.certificateDao().getCertificateById(certificateId);
            List<Tag> tags = db.tagDao().getTagsForCertificate(certificateId);

            runOnUiThread(() -> {
                if (currentCertificate != null) {
                    currentCertificateTags.clear();
                    currentCertificateTags.addAll(tags);
                    populateUI(currentCertificate, tags);
                }
            });
        });
    }

    private void loadAllTags(){
        AppDatabase.databaseWriteExecutor.execute(() -> {
            allTags = db.tagDao().getAllTags();
        });
    }
    private void showAddTagDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("");

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_tag, null);
        builder.setView(dialogView);

        EditText etTagInput = dialogView.findViewById(R.id.etTagInput);
        ChipGroup chipGroupExistingTags = dialogView.findViewById(R.id.chipGroupExistingTags);
        Button btnCreateNewTag = dialogView.findViewById(R.id.btnCreateNewTag);
        ImageButton btnClose = dialogView.findViewById(R.id.btnClose);
        populateExistingTagsChips(chipGroupExistingTags);

        AlertDialog dialog = builder.create();
        btnClose.setOnClickListener(v -> {
            dialog.dismiss();
        });
        btnCreateNewTag.setOnClickListener(v -> {
            String tagName = etTagInput.getText().toString().trim();
            if (!tagName.isEmpty()) {
                createOrAddTag(tagName);
                dialog.dismiss();
            } else {
                Toast.makeText(this, "Please enter a tag name", Toast.LENGTH_SHORT).show();
            }
        });

        etTagInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnCreateNewTag.setEnabled(!s.toString().trim().isEmpty());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
    }

    private void populateExistingTagsChips(ChipGroup chipGroup) {
        chipGroup.removeAllViews();

        for (Tag tag : allTags) {
            // Skip tags that are already added to this certificate
            if (currentCertificateTags.stream().anyMatch(t -> t.getTagId() == tag.getTagId())) {
                continue;
            }

            Chip chip = new Chip(this);
            chip.setText(tag.getTagName());
            chip.setOnClickListener(v -> {
                addTagToCertificate(tag);
                // Sau khi thêm tag, đóng dialog
                // Do dialog nằm trong hierarchy của view.getParent().getParent().getParent(), ta cần tìm cách đóng nó
                if (v.getParent().getParent().getParent() instanceof View) {
                    View parentView = (View) v.getParent().getParent().getParent();
                    if (parentView.getTag() instanceof AlertDialog) {
                        ((AlertDialog) parentView.getTag()).dismiss();
                    }
                }
            });
            chipGroup.addView(chip);
        }

        if (chipGroup.getChildCount() == 0) {
            TextView tvNoTags = new TextView(this);
            tvNoTags.setText("No existing tags available");
            tvNoTags.setPadding(32, 32, 32, 32);
            chipGroup.addView(tvNoTags);
        }
    }

    private void createOrAddTag(String tagName) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            Tag existingTag = db.tagDao().getTagByName(tagName);

            if (existingTag != null) {
                addTagToCertificate(existingTag);
            } else {
                Tag newTag = new Tag(tagName);
                long tagId = db.tagDao().insert(newTag);
                newTag.setTagId((int) tagId);
                addTagToCertificate(newTag);

                // Add to all tags list
                allTags.add(newTag);
            }
        });
    }

    private void addTagToCertificate(Tag tag) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            // Check if tag is already associated
            boolean isAlreadyAssociated = db.certificateTagDao().getCertificateTags(certificateId)
                    .stream().anyMatch(ct -> ct.getTagId() == tag.getTagId());

            if (!isAlreadyAssociated) {
                CertificateTag certificateTag = new CertificateTag(certificateId, tag.getTagId());
                db.certificateTagDao().insert(certificateTag);

                currentCertificateTags.add(tag);

                runOnUiThread(() -> {
                    Chip chip = createTagChip(tag);
                    chipGroupTags.addView(chip);
                    Toast.makeText(this, "Tag added: " + tag.getTagName(), Toast.LENGTH_SHORT).show();
                    updateTagsOnServer();
                });
            } else {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Tag '" + tag.getTagName() + "' is already added to this certificate", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void removeTagFromCertificate(Tag tag) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                // Xóa quan hệ giữa certificate và tag
                db.certificateTagDao().deleteCertificateTag(certificateId, tag.getTagId());

                // Cập nhật danh sách local
                currentCertificateTags.remove(tag);

                runOnUiThread(() -> {
                    Toast.makeText(this, "Removed tag: " + tag.getTagName(), Toast.LENGTH_SHORT).show();
                    updateTagsOnServer();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Error removing tag: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private Chip createTagChip(Tag tag) {
        Chip chip = new Chip(this);
        chip.setText(tag.getTagName());
        chip.setCloseIconVisible(true); // Hiển thị icon X
        chip.setCloseIconResource(R.drawable.ic_close); // Nếu có icon custom
        chip.setChipBackgroundColorResource(R.color.chip_background_color);

        // Thêm style
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            chip.setTextAppearance(R.style.ChipTextStyle);
        }

        chip.setChipStartPadding(12f);
        chip.setChipEndPadding(12f);

        chip.setCloseIconTintResource(android.R.color.black);

        // Xử lý sự kiện khi click close icon - xóa tag khỏi certificate
        chip.setOnCloseIconClickListener(v -> {
            showRemoveTagConfirmationDialog(tag, chip);
        });

        return chip;
    }

    private void showRemoveTagConfirmationDialog(Tag tag, Chip chip) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Remove Tag");
        builder.setMessage("Are you sure you want to remove '" + tag.getTagName() + "' from this certificate?");

        builder.setPositiveButton("Remove", (dialog, which) -> {
            removeTagFromCertificate(tag);
            chipGroupTags.removeView(chip);
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void updateTagsOnServer() {
        // Implement your API call here to sync tags with server
        new Thread(() -> {
            try {
                // Simulate API call
                // YourApiService.updateCertificateTags(certificateId, currentCertificateTags);
                Thread.sleep(500);

                runOnUiThread(() -> {
                    Log.d("TagUpdate", "Tags updated on server successfully");
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Failed to sync tags with server", Toast.LENGTH_SHORT).show();
                    Log.e("TagUpdate", "Error updating tags on server", e);
                });
            }
        }).start();
    }
    private void showArchiveConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Archive Certificate");
        builder.setMessage("Are you sure you want to archive this certificate? It will be moved to the archive section.");
        builder.setPositiveButton("Archive", (dialog, which) -> {
            archiveCertificate();
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showDeleteConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Delete Certificate");
        builder.setMessage("Are you sure you want to delete this certificate? This action cannot be undone.");
        builder.setPositiveButton("Delete", (dialog, which) -> {
            deleteCertificate();
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void archiveCertificate() {
        if (currentCertificate == null) return;

        AppDatabase.databaseWriteExecutor.execute(() -> {
            // Update the certificate to set isArchived flag to true
            currentCertificate.setArchived(true);
            db.certificateDao().update(currentCertificate);

            runOnUiThread(() -> {
                Toast.makeText(this, "Certificate archived successfully", Toast.LENGTH_SHORT).show();
                // Update UI to reflect archived status
                updateUIForArchivedCertificate();
                // Optionally, finish the activity or navigate back
                // finish();
            });
        });
    }

    private void deleteCertificate() {
        if (currentCertificate == null) return;

        AppDatabase.databaseWriteExecutor.execute(() -> {
            // Delete the certificate from database
            db.certificateDao().delete(currentCertificate);

            runOnUiThread(() -> {
                Toast.makeText(this, "Certificate deleted successfully", Toast.LENGTH_SHORT).show();
                // Navigate back to main activity
                finish();
            });
        });
    }

    private void updateUIForArchivedCertificate() {
        if (tvArchivedStatus != null) {
            tvArchivedStatus.setVisibility(View.VISIBLE);
        }

        if (btnArchive != null) {
            btnArchive.setVisibility(View.GONE);
        }

        if (btnUnarchive != null) {
            btnUnarchive.setVisibility(View.VISIBLE);
        }
    }

    private void populateUI(Certificate cert, List<Tag> tags) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault());

        // Set text information
        tvName.setText(cert.getCertificateName());
        tvIssuer.setText(cert.getIssuingOrganization());
        tvCredentialId.setText("ID: " + cert.getCredentialId());
        tvIssueDate.setText("Issued on: " + sdf.format(cert.getIssueDate()));

        // **QUAN TRỌNG: ĐÃ LOẠI BỎ CẬP NHẬT TIÊU ĐỀ TẠI ĐÂY ĐỂ GIỮ TIÊU ĐỀ CỐ ĐỊNH**
        /* if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(cert.getCertificateName());
        }
        */

        if (cert.getExpirationDate() != null) {
            tvExpirationDate.setText("Expires on: " + sdf.format(cert.getExpirationDate()));
        } else {
            tvExpirationDate.setText("No Expiration Date");
        }
        // Show/hide buttons based on archive status
        if (cert.isArchived()) {
            updateUIForArchivedCertificate();
        } else {
            updateUIForUnarchivedCertificate();
        }
        // Load image from URL using Glide
        Glide.with(this).load(cert.getFileUrl()).placeholder(R.drawable.edit_text_background) // A placeholder while loading
                .error(R.drawable.ic_launcher_foreground)      // An error image if loading fails
                .into(ivCertificateImage);

        // QUAN TRỌNG: Cập nhật currentCertificateTags và hiển thị chips với chức năng xóa
        currentCertificateTags.clear();
        currentCertificateTags.addAll(tags);

        // Dynamically create and add chips for each tag
        chipGroupTags.removeAllViews();
        for (Tag tag : tags) {
            Chip chip = createTagChip(tag);
            chipGroupTags.addView(chip);
        }
    }

    private void showUnarchiveConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Restore Certificate");
        builder.setMessage("Are you sure you want to restore this certificate to the main list?");
        builder.setPositiveButton("Restore", (dialog, which) -> {
            unarchiveCertificate();
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void unarchiveCertificate() {
        if (currentCertificate == null) return;

        AppDatabase.databaseWriteExecutor.execute(() -> {
            currentCertificate.setArchived(false);
            db.certificateDao().update(currentCertificate);

            runOnUiThread(() -> {
                Toast.makeText(this, "Certificate restored to main list", Toast.LENGTH_SHORT).show();
                // Update UI to reflect unarchived status
                updateUIForUnarchivedCertificate();
                // Optionally, finish the activity or navigate back
                // finish();
            });
        });
    }

    private void updateUIForUnarchivedCertificate() {
        if (tvArchivedStatus != null) {
            tvArchivedStatus.setVisibility(View.GONE);
        }

        if (btnArchive != null) {
            btnArchive.setVisibility(View.VISIBLE);
            btnArchive.setEnabled(true);
            btnArchive.setText("Archive");
            btnArchive.setAlpha(1.0f);
        }

        if (btnUnarchive != null) {
            btnUnarchive.setVisibility(View.GONE);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        // Xử lý sự kiện nhấn nút back (Up button) trên Toolbar
        onBackPressed();
        return true;
    }
}