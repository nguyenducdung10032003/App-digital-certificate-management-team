package com.example.certification_management.Activity;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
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
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.Certificate;
import com.example.certification_management.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class EditCertificateActivity extends AppCompatActivity {

    private static final int PICK_FILE_REQUEST = 1001;
    private static final int PICK_IMAGE_REQUEST = 1002;
    private static final int CAPTURE_IMAGE_REQUEST = 1003;
    private static final String TAG = "EditCertificate";

    // UI Components
    private EditText etCertificateName, etIssuingOrganization, etCredentialId;
    private Button btnIssueDate, btnExpirationDate, btnUploadFile, btnUpdate;
    private ImageView ivFileThumbnail;
    private TextView tvFileName;
    private ProgressBar progressBar;

    // Data
    private Uri fileUri;
    private Uri cameraImageUri;
    private Date issueDate, expirationDate;
    private Calendar calendar;
    private SimpleDateFormat dateFormatter;

    // Database & Services
    private AppDatabase db;
    private int currentUserId;
    private int certificateId;
    private Certificate currentCertificate;
    private String currentFilePath;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_certificate);

        // Nhận certificateId từ Intent
        certificateId = getIntent().getIntExtra("CERTIFICATE_ID", -1);
        if (certificateId == -1) {
            showToast("Error: Certificate ID not found");
            finish();
            return;
        }

        initializeComponents();
        setupListeners();
        loadCertificateData();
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
        etCertificateName = findViewById(R.id.etCertificateName);
        etIssuingOrganization = findViewById(R.id.etIssuingOrganization);
        etCredentialId = findViewById(R.id.etCredentialId);
        btnIssueDate = findViewById(R.id.btnIssueDate);
        btnExpirationDate = findViewById(R.id.btnExpirationDate);
        btnUploadFile = findViewById(R.id.btnUploadFile);
        btnUpdate = findViewById(R.id.btnSave);
        ivFileThumbnail = findViewById(R.id.ivFileThumbnail);
        tvFileName = findViewById(R.id.tvFileName);
        progressBar = findViewById(R.id.progressBar);

        calendar = Calendar.getInstance();
        dateFormatter = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

        btnUpdate.setText("Update Certificate");
    }

    private void setupListeners() {
        btnIssueDate.setOnClickListener(v -> showDatePicker(true));
        btnExpirationDate.setOnClickListener(v -> showDatePicker(false));
        btnUploadFile.setOnClickListener(v -> showFilePickerOptions());
        btnUpdate.setOnClickListener(v -> validateAndUpdateCertificate());

        // Click để xem file hiện tại
        ivFileThumbnail.setOnClickListener(v -> showFilePreview());
        tvFileName.setOnClickListener(v -> showFilePreview());
    }

    private void loadCertificateData() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            currentCertificate = db.certificateDao().getCertificateById(certificateId);
            if (currentCertificate != null) {
                runOnUiThread(() -> {
                    populateCertificateData();
                });
            }
        });
    }

    private void populateCertificateData() {
        if (currentCertificate == null) return;

        // Pre-populate data
        etCertificateName.setText(currentCertificate.getCertificateName());
        etIssuingOrganization.setText(currentCertificate.getIssuingOrganization());
        etCredentialId.setText(currentCertificate.getCredentialId());

        // Set dates
        issueDate = currentCertificate.getIssueDate();
        if (issueDate != null) {
            btnIssueDate.setText(dateFormatter.format(issueDate));
        }

        expirationDate = currentCertificate.getExpirationDate();
        if (expirationDate != null) {
            btnExpirationDate.setText(dateFormatter.format(expirationDate));
        }

        // Set file if exists
        currentFilePath = currentCertificate.getFileUrl();
        if (currentFilePath != null && !currentFilePath.isEmpty()) {
            displayCurrentFile(currentFilePath);
        }
    }

    private void displayCurrentFile(String filePath) {
        String fileName = getFileNameFromPath(filePath);
        tvFileName.setText(fileName);

        if (isImageFile(fileName)) {
            try {
                File file = getFileFromPath(filePath);
                if (file != null && file.exists()) {
                    Glide.with(this)
                            .load(file)
                            .placeholder(R.drawable.edit_text_background)
                            .error(R.drawable.ic_launcher_foreground)
                            .into(ivFileThumbnail);
                } else {
                    // Fallback: try loading from URI directly
                    Glide.with(this)
                            .load(filePath)
                            .placeholder(R.drawable.edit_text_background)
                            .error(R.drawable.ic_launcher_foreground)
                            .into(ivFileThumbnail);
                }
                ivFileThumbnail.setVisibility(View.VISIBLE);
            } catch (Exception e) {
                Log.e(TAG, "Error loading current file", e);
                ivFileThumbnail.setImageResource(R.drawable.ic_launcher_foreground);
                ivFileThumbnail.setVisibility(View.VISIBLE);
            }
        } else {
            ivFileThumbnail.setImageResource(R.drawable.ic_pdf);
            ivFileThumbnail.setVisibility(View.VISIBLE);
        }
    }

    private String getFileNameFromPath(String path) {
        if (path == null) return "unknown_file";
        int cut = path.lastIndexOf('/');
        if (cut != -1) {
            return path.substring(cut + 1);
        }
        return path;
    }

    private File getFileFromPath(String filePath) {
        try {
            if (filePath.startsWith("content://")) {
                Uri uri = Uri.parse(filePath);
                return getFileFromContentUri(uri);
            } else if (filePath.startsWith("file://")) {
                return new File(Uri.parse(filePath).getPath());
            } else {
                return new File(filePath);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting file from path: " + filePath, e);
            return null;
        }
    }

    private File getFileFromContentUri(Uri contentUri) {
        try {
            String path = contentUri.getPath();
            if (path != null && path.contains("/files/")) {
                String relativePath = path.substring(path.indexOf("/files/") + 7);
                return new File(getFilesDir(), relativePath);
            }
            return null;
        } catch (Exception e) {
            Log.e(TAG, "Error getting file from content URI", e);
            return null;
        }
    }

    private void showFilePreview() {
        if (currentFilePath != null && !currentFilePath.isEmpty()) {
            openFile(currentFilePath);
        } else if (fileUri != null) {
            openFile(fileUri);
        } else {
            showToast("No file available to view");
        }
    }

    private void openFile(String filePath) {
        try {
            Uri uri;
            if (filePath.startsWith("content://")) {
                uri = Uri.parse(filePath);
            } else {
                File file = new File(filePath);
                uri = FileProvider.getUriForFile(this, "com.example.certification_management.fileprovider", file);
            }
            openFile(uri);
        } catch (Exception e) {
            Log.e(TAG, "Error opening file from path", e);
            showToast("Cannot open file");
        }
    }

    private void openFile(Uri uri) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            String mimeType = getMimeTypeFromUri(uri);
            intent.setDataAndType(uri, mimeType);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Open File"));
        } catch (Exception e) {
            Log.e(TAG, "Error opening file", e);
            showToast("No application available to open this file");
        }
    }

    private String getMimeTypeFromUri(Uri uri) {
        String fileName = getFileNameFromUri(uri);
        if (isImageFile(fileName)) {
            return "image/*";
        } else if (fileName != null && fileName.toLowerCase().endsWith(".pdf")) {
            return "application/pdf";
        } else {
            return "*/*";
        }
    }

    private void showDatePicker(boolean isIssueDate) {
        DatePickerDialog datePicker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(year, month, dayOfMonth);
                    Date selectedDate = calendar.getTime();

                    if (isIssueDate) {
                        issueDate = selectedDate;
                        btnIssueDate.setText(dateFormatter.format(selectedDate));

                        // Reset expiration date if it's before new issue date
                        if (expirationDate != null && expirationDate.before(issueDate)) {
                            expirationDate = null;
                            btnExpirationDate.setText("Select Expiration Date");
                            showToast("Expiration date was reset");
                        }
                    } else {
                        expirationDate = selectedDate;
                        btnExpirationDate.setText(dateFormatter.format(selectedDate));
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        if (isIssueDate) {
            datePicker.getDatePicker().setMaxDate(System.currentTimeMillis());
        } else {
            if (issueDate != null) {
                datePicker.getDatePicker().setMinDate(issueDate.getTime());
            }
        }

        datePicker.show();
    }

    private void showFilePickerOptions() {
        String[] options = {"Take Photo", "Choose from Gallery", "Choose PDF File", "Remove Current File"};

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select File Type");
        builder.setItems(options, (dialog, which) -> {
            switch (which) {
                case 0: // Take Photo
                    captureImage();
                    break;
                case 1: // Choose from Gallery
                    chooseFromGallery();
                    break;
                case 2: // Choose PDF File
                    choosePdfFile();
                    break;
                case 3: // Remove Current File
                    removeCurrentFile();
                    break;
            }
        });
        builder.show();
    }

    private void captureImage() {
        try {
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            if (intent.resolveActivity(getPackageManager()) != null) {
                // Create temporary file for camera photo
                File photoFile = createImageFile();
                if (photoFile != null) {
                    cameraImageUri = FileProvider.getUriForFile(
                            this,
                            "com.example.certification_management.fileprovider",
                            photoFile
                    );
                    intent.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri);
                    startActivityForResult(intent, CAPTURE_IMAGE_REQUEST);
                }
            } else {
                showToast("Camera not available");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error capturing image", e);
            showToast("Error accessing camera");
        }
    }

    private File createImageFile() {
        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String imageFileName = "JPEG_" + timeStamp + "_";
            File storageDir = getExternalFilesDir(null);
            return File.createTempFile(imageFileName, ".jpg", storageDir);
        } catch (Exception e) {
            Log.e(TAG, "Error creating image file", e);
            return null;
        }
    }

    private void chooseFromGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(Intent.createChooser(intent, "Select Image"), PICK_IMAGE_REQUEST);
    }

    private void choosePdfFile() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("application/pdf");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "Select PDF"), PICK_FILE_REQUEST);
    }

    private void removeCurrentFile() {
        if (currentFilePath == null && fileUri == null) {
            showToast("No file to remove");
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Remove File")
                .setMessage("Are you sure you want to remove the current file?")
                .setPositiveButton("Remove", (dialog, which) -> {
                    currentFilePath = null;
                    fileUri = null;
                    tvFileName.setText("No file selected");
                    ivFileThumbnail.setVisibility(View.GONE);
                    showToast("File removed");
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            switch (requestCode) {
                case PICK_FILE_REQUEST:
                case PICK_IMAGE_REQUEST:
                    if (data != null && data.getData() != null) {
                        fileUri = data.getData();
                        displaySelectedFile(fileUri);
                    }
                    break;
                case CAPTURE_IMAGE_REQUEST:
                    if (cameraImageUri != null) {
                        fileUri = cameraImageUri;
                        displaySelectedFile(cameraImageUri);
                    }
                    break;
            }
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
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex);
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting file name from URI", e);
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

    private void validateAndUpdateCertificate() {
        if (!validateInput()) {
            return;
        }

        setLoadingState(true);

        if (fileUri != null) {
            saveNewFileAndUpdate();
        } else {
            updateCertificate(currentFilePath);
        }
    }

    private boolean validateInput() {
        String certificateName = etCertificateName.getText().toString().trim();
        String issuingOrganization = etIssuingOrganization.getText().toString().trim();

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
            btnIssueDate.requestFocus();
            return false;
        }

        if (expirationDate != null && expirationDate.before(issueDate)) {
            showToast("Expiration date cannot be before issue date");
            btnExpirationDate.requestFocus();
            return false;
        }

        return true;
    }

    private void setLoadingState(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnUpdate.setEnabled(!isLoading);
        btnUpdate.setText(isLoading ? "Updating..." : "Update Certificate");
    }

    private void saveNewFileAndUpdate() {
        new Thread(() -> {
            InputStream inputStream = null;
            FileOutputStream outputStream = null;

            try {
                Log.d(TAG, "Starting to save new file...");

                inputStream = getContentResolver().openInputStream(fileUri);
                if (inputStream == null) {
                    Log.e(TAG, "Cannot open input stream from fileUri: " + fileUri);
                    runOnUiThread(() -> {
                        handleUploadFailure("Cannot read selected file");
                    });
                    return;
                }

                // Create directories
                File certificatesDir = new File(getFilesDir(), "certificates");
                File userDir = new File(certificatesDir, "user_" + currentUserId);

                if (!userDir.exists()) {
                    boolean created = userDir.mkdirs();
                    if (!created) {
                        Log.e(TAG, "Failed to create directory: " + userDir.getAbsolutePath());
                        runOnUiThread(() -> {
                            handleUploadFailure("Failed to create storage directory");
                        });
                        return;
                    }
                }

                // Create unique file name
                String originalFileName = getFileNameFromUri(fileUri);
                String fileExtension = getFileExtension(originalFileName);
                String uniqueFileName = UUID.randomUUID().toString() + fileExtension;
                File outputFile = new File(userDir, uniqueFileName);

                Log.d(TAG, "Saving file to: " + outputFile.getAbsolutePath());

                // Copy file
                outputStream = new FileOutputStream(outputFile);
                byte[] buffer = new byte[8192];
                int bytesRead;
                long totalBytes = 0;

                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                    totalBytes += bytesRead;
                }

                Log.d(TAG, "File copied successfully. Total bytes: " + totalBytes);

                // Create content URI
                Uri contentUri = FileProvider.getUriForFile(
                        EditCertificateActivity.this,
                        "com.example.certification_management.fileprovider",
                        outputFile
                );

                String savedFileUri = contentUri.toString();
                Log.d(TAG, "File saved successfully with URI: " + savedFileUri);

                runOnUiThread(() -> {
                    // Delete old file if exists and we have a new one
                    if (currentFilePath != null && !currentFilePath.isEmpty()) {
                        deleteOldFile(currentFilePath);
                    }
                    updateCertificate(savedFileUri);
                });

            } catch (Exception e) {
                Log.e(TAG, "Error saving new file", e);
                runOnUiThread(() -> {
                    handleUploadFailure("Error saving new file: " + e.getMessage());
                });
            } finally {
                try {
                    if (inputStream != null) inputStream.close();
                    if (outputStream != null) outputStream.close();
                } catch (Exception e) {
                    Log.e(TAG, "Error closing streams", e);
                }
            }
        }).start();
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) return "";
        return fileName.substring(fileName.lastIndexOf("."));
    }

    private void deleteOldFile(String filePath) {
        try {
            if (filePath.startsWith("content://")) {
                File file = getFileFromPath(filePath);
                if (file != null && file.exists()) {
                    boolean deleted = file.delete();
                    Log.d(TAG, "Old file deleted: " + deleted);
                }
            } else {
                File file = new File(filePath);
                if (file.exists()) {
                    boolean deleted = file.delete();
                    Log.d(TAG, "Old file deleted: " + deleted);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error deleting old file", e);
        }
    }

    private void updateCertificate(String fileUrl) {
        String certificateName = etCertificateName.getText().toString().trim();
        String issuingOrganization = etIssuingOrganization.getText().toString().trim();
        String credentialId = etCredentialId.getText().toString().trim();

        // Update certificate object
        currentCertificate.setCertificateName(certificateName);
        currentCertificate.setIssuingOrganization(issuingOrganization);
        currentCertificate.setCredentialId(credentialId);
        currentCertificate.setIssueDate(issueDate);
        currentCertificate.setExpirationDate(expirationDate);
        currentCertificate.setFileUrl(fileUrl);
        currentCertificate.setUpdatedAt(new Date());

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                db.certificateDao().update(currentCertificate);

                runOnUiThread(() -> {
                    setLoadingState(false);
                    showUpdateSuccessAndFinish();
                });
            } catch (Exception e) {
                Log.e(TAG, "Error updating certificate", e);
                runOnUiThread(() -> {
                    setLoadingState(false);
                    showToast("Database error: " + e.getMessage());
                });
            }
        });
    }

    private void handleUploadFailure(String errorMessage) {
        setLoadingState(false);
        showToast(errorMessage);
        Log.e(TAG, errorMessage);
    }

    private void showUpdateSuccessAndFinish() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Success")
                .setMessage("Certificate updated successfully!")
                .setPositiveButton("OK", (dialog, which) -> {
                    setResult(RESULT_OK);
                    finish();
                })
                .setCancelable(false)
                .show();
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up temporary camera file if exists
        if (cameraImageUri != null) {
            try {
                File file = getFileFromPath(cameraImageUri.toString());
                if (file != null && file.exists()) {
                    file.delete();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error cleaning up camera file", e);
            }
        }
    }
}