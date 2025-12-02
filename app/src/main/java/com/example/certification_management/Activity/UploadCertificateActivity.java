package com.example.certification_management.Activity;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.*;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.Certificate;
import com.example.certification_management.Entity.CertificateTag;
import com.example.certification_management.Entity.Tag;
import com.example.certification_management.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class UploadCertificateActivity extends AppCompatActivity {

    private static final int PICK_FILE_REQUEST = 1001;
    private static final int PICK_IMAGE_REQUEST = 1002;

    // UI Components
    private EditText etCertificateName, etIssuingOrganization, etCredentialId;
    private Button btnIssueDate, btnExpirationDate, btnUploadFile, btnSave, btnSelectTags;
    private ImageView ivFileThumbnail;
    private TextView tvFileName;
    private ProgressBar progressBar;
    private ChipGroup chipGroupSelectedTags;

    // Data
    private Uri fileUri;
    private Date issueDate, expirationDate;
    private Calendar calendar;
    private SimpleDateFormat dateFormatter;
    private List<Tag> selectedTags = new ArrayList<>();
    private List<Tag> availableTags = new ArrayList<>();

    // Database & Services
    private AppDatabase db;
    private int currentUserId;
    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload_certificate);

        initializeComponents();
        setupListeners();
        loadAvailableTags();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ensureDatabaseOpen();
    }

    private void ensureDatabaseOpen() {
        if (db == null || !db.isOpen()) {
            db = AppDatabase.getDatabase(this);
        }
    }

    private void initializeComponents() {
        initializeDatabase();
        initializeViews();
    }

    private void initializeDatabase() {
        db = AppDatabase.getDatabase(this);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        currentUserId = prefs.getInt("userId", -1);

        if (currentUserId == -1) {
            showToast("User not logged in");
            finish();
        }
    }

    private void initializeViews() {
        // Initialize EditTexts
        etCertificateName = findViewById(R.id.etCertificateName);
        etIssuingOrganization = findViewById(R.id.etIssuingOrganization);
        etCredentialId = findViewById(R.id.etCredentialId);

        // Initialize Buttons
        btnIssueDate = findViewById(R.id.btnIssueDate);
        btnExpirationDate = findViewById(R.id.btnExpirationDate);
        btnUploadFile = findViewById(R.id.btnUploadFile);
        btnSave = findViewById(R.id.btnSave);
        btnSelectTags = findViewById(R.id.btnSelectTags);

        // Initialize other views
        ivFileThumbnail = findViewById(R.id.ivFileThumbnail);
        tvFileName = findViewById(R.id.tvFileName);
        progressBar = findViewById(R.id.progressBar);
        chipGroupSelectedTags = findViewById(R.id.chipGroupSelectedTags);

        // Date formatting
        calendar = Calendar.getInstance();
        dateFormatter = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        bottomNavigation = findViewById(R.id.bottom_navigation);

        // Set default dates
        setDefaultDates();

        // ⭐️ KHẮC PHỤC LỖI BOTTOM NAV: Đặt item "Add Cert" là item được chọn hiện tại
        bottomNavigation.setSelectedItemId(R.id.nav_add_cert);
    }

    private void setDefaultDates() {
        // Set issue date to today
        issueDate = calendar.getTime();
        btnIssueDate.setText(dateFormatter.format(issueDate));

        // Set expiration date to 1 year from now (optional)
        Calendar expCalendar = Calendar.getInstance();
        expCalendar.add(Calendar.YEAR, 1);
        expirationDate = expCalendar.getTime();
        btnExpirationDate.setText(dateFormatter.format(expirationDate));
    }

    private void setupListeners() {
        setupBottomNavigation();
        btnIssueDate.setOnClickListener(v -> showDatePicker(true));
        btnExpirationDate.setOnClickListener(v -> showDatePicker(false));
        btnUploadFile.setOnClickListener(v -> showFilePickerOptions());
        btnSave.setOnClickListener(v -> validateAndSaveCertificate());
        btnSelectTags.setOnClickListener(v -> showTagSelectionDialog());
    }

    private void loadAvailableTags() {
        new Thread(() -> {
            try {
                List<Tag> tags = db.tagDao().getAllTags();
                availableTags.clear();
                availableTags.addAll(tags);
            } catch (Exception e) {
                Log.e("TagLoad", "Error loading tags", e);
            }
        }).start();
    }

    private void showTagSelectionDialog() {
        if (availableTags.isEmpty()) {
            showToast("No tags available. Please create tags first.");
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select Tags");

        // Create boolean array for selected states
        boolean[] checkedItems = new boolean[availableTags.size()];
        String[] tagNames = new String[availableTags.size()];

        for (int i = 0; i < availableTags.size(); i++) {
            tagNames[i] = availableTags.get(i).getTagName();
            // Check if this tag is already selected
            checkedItems[i] = selectedTags.contains(availableTags.get(i));
        }

        builder.setMultiChoiceItems(tagNames, checkedItems, (dialog, which, isChecked) -> {
            // Update the checked items array
            checkedItems[which] = isChecked;
        });

        builder.setPositiveButton("OK", (dialog, which) -> {
            // Update selected tags based on user selection
            selectedTags.clear();
            for (int i = 0; i < checkedItems.length; i++) {
                if (checkedItems[i]) {
                    selectedTags.add(availableTags.get(i));
                }
            }
            updateSelectedTagsDisplay();
        });

        builder.setNegativeButton("Cancel", null);
        builder.setNeutralButton("Manage Tags", (dialog, which) -> {
            // Navigate to TagManagementActivity
            startActivity(new Intent(this, TagManagementActivity.class));
        });

        builder.show();
    }

    private void updateSelectedTagsDisplay() {
        chipGroupSelectedTags.removeAllViews();

        for (Tag tag : selectedTags) {
            Chip chip = new Chip(this);
            chip.setText(tag.getTagName());
            chip.setCloseIconVisible(true);
            chip.setOnCloseIconClickListener(v -> {
                selectedTags.remove(tag);
                updateSelectedTagsDisplay();
            });
            chipGroupSelectedTags.addView(chip);
        }

        // Show hint if no tags selected
        if (selectedTags.isEmpty()) {
            Chip hintChip = new Chip(this);
            hintChip.setText("No tags selected");
            hintChip.setEnabled(false);
            hintChip.setClickable(false);
            chipGroupSelectedTags.addView(hintChip);
        }
    }

    private void showDatePicker(boolean isIssueDate) {
        DatePickerDialog datePicker = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            calendar.set(year, month, dayOfMonth);
            Date selectedDate = calendar.getTime();

            if (isIssueDate) {
                issueDate = selectedDate;
                btnIssueDate.setText(dateFormatter.format(selectedDate));
            } else {
                expirationDate = selectedDate;
                btnExpirationDate.setText(dateFormatter.format(selectedDate));
            }
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));

        // Set max date to today for issue date
        if (isIssueDate) {
            datePicker.getDatePicker().setMaxDate(System.currentTimeMillis());
        }

        datePicker.show();
    }

    private void showFilePickerOptions() {
        String[] options = {"Take Photo", "Choose from Gallery", "Choose PDF File"};

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select File Type");
        builder.setItems(options, (dialog, which) -> {
            Intent intent;
            switch (which) {
                case 0: // Take Photo
                    intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                    if (intent.resolveActivity(getPackageManager()) != null) {
                        startActivityForResult(intent, PICK_IMAGE_REQUEST);
                    } else {
                        showToast("Camera not available");
                    }
                    break;
                case 1: // Choose from Gallery
                    intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                    intent.setType("image/*");
                    startActivityForResult(Intent.createChooser(intent, "Select Image"), PICK_IMAGE_REQUEST);
                    break;
                case 2: // Choose PDF File
                    intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.setType("application/pdf");
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    startActivityForResult(Intent.createChooser(intent, "Select PDF"), PICK_FILE_REQUEST);
                    break;
            }
        });
        builder.show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null) {
            if (requestCode == PICK_FILE_REQUEST || requestCode == PICK_IMAGE_REQUEST) {
                fileUri = data.getData();
                if (fileUri != null) {
                    displaySelectedFile(fileUri);
                } else if (requestCode == PICK_IMAGE_REQUEST && data.getExtras() != null) {
                    // Handle camera photo
                    handleCameraPhoto(data);
                }
            }
        }
    }

    private void handleCameraPhoto(Intent data) {
        try {
            Bundle extras = data.getExtras();
            if (extras != null && extras.get("data") instanceof android.graphics.Bitmap) {
                // For now, we'll just show a message that camera capture needs file storage
                showToast("Please use gallery option for camera photos or save to file first");
                // In a production app, you'd save the bitmap to a file and get its URI
            }
        } catch (Exception e) {
            Log.e("Camera", "Error handling camera photo", e);
            showToast("Error processing camera photo");
        }
    }

    private void displaySelectedFile(Uri uri) {
        String fileName = getFileNameFromUri(uri);
        tvFileName.setText(fileName);

        if (isImageFile(fileName)) {
            ivFileThumbnail.setImageURI(uri);
            ivFileThumbnail.setVisibility(View.VISIBLE);
        } else {
            ivFileThumbnail.setImageResource(R.drawable.ic_pdf);
            ivFileThumbnail.setVisibility(View.VISIBLE);
        }
    }

    private String getFileNameFromUri(Uri uri) {
        String fileName = null;

        if (uri.getScheme() != null && uri.getScheme().equals("content")) {
            try (android.database.Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex);
                    }
                }
            } catch (Exception e) {
                Log.e("FileUtils", "Error getting file name", e);
            }
        }

        if (fileName == null) {
            String path = uri.getPath();
            if (path != null) {
                int cut = path.lastIndexOf('/');
                if (cut != -1) {
                    fileName = path.substring(cut + 1);
                } else {
                    fileName = path;
                }
            }
        }

        return fileName != null ? fileName : "unknown_file";
    }

    private boolean isImageFile(String fileName) {
        if (fileName == null) return false;

        String[] imageExtensions = {".jpg", ".jpeg", ".png", ".gif", ".bmp", ".webp"};
        String lowerCaseFileName = fileName.toLowerCase();

        for (String extension : imageExtensions) {
            if (lowerCaseFileName.endsWith(extension)) {
                return true;
            }
        }
        return false;
    }

    private void validateAndSaveCertificate() {
        if (!validateInput()) {
            return;
        }

        setLoadingState(true);

        if (fileUri != null) {
            saveFileToInternalStorage();
        } else {
            saveCertificateToDatabase(null);
        }
    }

    private boolean validateInput() {
        String certificateName = etCertificateName.getText().toString().trim();
        String issuingOrganization = etIssuingOrganization.getText().toString().trim();

        // Clear previous errors
        etCertificateName.setError(null);
        etIssuingOrganization.setError(null);

        if (TextUtils.isEmpty(certificateName)) {
            etCertificateName.setError("Certificate name is required");
            etCertificateName.requestFocus();
            return false;
        }

        if (TextUtils.isEmpty(issuingOrganization)) {
            etIssuingOrganization.setError("Issuing organization is required");
            etIssuingOrganization.requestFocus();
            return false;
        }

        if (issueDate == null) {
            showToast("Please select issue date");
            return false;
        }

        // Validate date logic
        if (expirationDate != null && expirationDate.before(issueDate)) {
            showToast("Expiration date cannot be before issue date");
            return false;
        }

        return true;
    }

    private void setLoadingState(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!isLoading);
        btnSave.setText(isLoading ? "Saving..." : "Save Certificate");
    }

    private void saveFileToInternalStorage() {
        if (fileUri == null) {
            showToast("No file selected");
            setLoadingState(false);
            return;
        }

        new Thread(() -> {
            try {
                InputStream inputStream = getContentResolver().openInputStream(fileUri);
                if (inputStream == null) {
                    runOnUiThread(() -> {
                        handleUploadFailure("Cannot read selected file");
                    });
                    return;
                }

                // Tạo thư mục certificates trong internal storage
                File certificatesDir = new File(getFilesDir(), "certificates");
                if (!certificatesDir.exists()) {
                    certificatesDir.mkdirs();
                }

                // Tạo thư mục cho user cụ thể
                File userDir = new File(certificatesDir, "user_" + currentUserId);
                if (!userDir.exists()) {
                    userDir.mkdirs();
                }

                // Tạo tên file unique
                String originalFileName = getFileNameFromUri(fileUri);
                String fileExtension = getFileExtension(originalFileName);
                String uniqueFileName = UUID.randomUUID().toString() + fileExtension;
                File outputFile = new File(userDir, uniqueFileName);

                // Sao chép file vào internal storage
                FileOutputStream outputStream = new FileOutputStream(outputFile);
                byte[] buffer = new byte[1024];
                int length;
                while ((length = inputStream.read(buffer)) > 0) {
                    outputStream.write(buffer, 0, length);
                }

                outputStream.close();
                inputStream.close();

                // Tạo URI từ file đã lưu (giống cách CertificateDetailActivity xử lý)
                Uri savedFileUri = Uri.fromFile(outputFile);

                // Lưu đường dẫn đầy đủ vào database để CertificateDetailActivity có thể sử dụng
                String filePath = savedFileUri.toString();

                Log.d("FileSave", "File saved successfully: " + filePath);
                Log.d("FileSave", "Absolute path: " + outputFile.getAbsolutePath());

                runOnUiThread(() -> {
                    saveCertificateToDatabase(filePath);
                });

            } catch (Exception e) {
                Log.e("FileSave", "Error saving file to internal storage", e);
                runOnUiThread(() -> {
                    handleUploadFailure("Error saving file: " + e.getMessage());
                });
            }
        }).start();
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf("."));
    }

    private void handleUploadFailure(String errorMessage) {
        setLoadingState(false);
        showToast(errorMessage);
        Log.e("Upload", errorMessage);
    }

    private void saveCertificateToDatabase(String filePath) {
        String certificateName = etCertificateName.getText().toString().trim();
        String issuingOrganization = etIssuingOrganization.getText().toString().trim();
        String credentialId = etCredentialId.getText().toString().trim();

        Certificate certificate = new Certificate(currentUserId, certificateName, issuingOrganization, credentialId, issueDate, expirationDate, filePath);

        new Thread(() -> {
            try {
                // Đảm bảo database instance vẫn valid
                if (db == null || !db.isOpen()) {
                    db = AppDatabase.getDatabase(UploadCertificateActivity.this);
                }

                // Bắt đầu transaction để đảm bảo cả certificate và tags đều được lưu
                db.runInTransaction(() -> {
                    long certificateId = db.certificateDao().insert(certificate);

                    // Lưu các tag được chọn - SỬ DỤNG PHƯƠNG THỨC INSERT CÓ SẴN
                    if (certificateId != -1 && !selectedTags.isEmpty()) {
                        for (Tag tag : selectedTags) {
                            try {
                                // Tạo object CertificateTag và sử dụng insert thông thường
                                CertificateTag certificateTag = new CertificateTag((int) certificateId, tag.getTagId());
                                db.certificateTagDao().insert(certificateTag);
                                Log.d("TagSave", "Saved tag: " + tag.getTagName() + " for certificate: " + certificateId);
                            } catch (Exception e) {
                                Log.e("TagSave", "Error saving tag: " + tag.getTagName(), e);
                            }
                        }
                    }
                });

                runOnUiThread(() -> {
                    setLoadingState(false);
                    showSuccessAndFinish();
                });

            } catch (Exception e) {
                Log.e("Database", "Error saving certificate with tags", e);
                runOnUiThread(() -> {
                    setLoadingState(false);
                    showToast("Database error: " + e.getMessage());
                });
            }
        }).start();
    }

    private void showSuccessAndFinish() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Success").setMessage("Certificate saved successfully!").setPositiveButton("Add another", (dialog, which) -> {
            // Reset form để thêm certificate mới
            resetForm();
        }).setCancelable(false).show();
    }

    private void resetForm() {
        etCertificateName.setText("");
        etIssuingOrganization.setText("");
        etCredentialId.setText("");
        setDefaultDates();
        tvFileName.setText("No file selected"); // Reset text
        ivFileThumbnail.setVisibility(View.GONE);
        fileUri = null;
        selectedTags.clear();
        updateSelectedTagsDisplay();
        setLoadingState(false);
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_dashboard) {
                startActivity(new Intent(this, CertificateListActivity.class));
                // Không cần finish() nếu bạn muốn giữ Activity hiện tại trong stack
                // Nếu finish(), cần lưu ý về hiệu ứng chuyển đổi.
                finish();
                return true;
            } else if (itemId == R.id.nav_archive) {
                startActivity(new Intent(this, ArchiveActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_add_cert) {
                // Bạn đã ở màn hình này, chỉ cần Toast và không làm gì khác
                showToast("You are already in Add Certificate");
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