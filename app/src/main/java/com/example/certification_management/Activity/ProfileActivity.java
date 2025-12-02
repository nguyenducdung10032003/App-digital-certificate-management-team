package com.example.certification_management.Activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.User;
import com.example.certification_management.R;
import com.example.certification_management.Utils.PasswordHasher;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import de.hdodenhof.circleimageview.CircleImageView;

public class ProfileActivity extends AppCompatActivity {

    // UI Components
    private EditText etFullName;
    private TextView tvEmail;
    private Button btnUpdateProfile, btnChangePassword, btnLogout, btnSharingHistory;
    private BottomNavigationView bottomNavigation;
    private CircleImageView profileImage;

    // Database & Session
    private AppDatabase db;
    private SharedPreferences sharedPreferences;
    private int currentUserId;
    private User currentUser;

    // Activity Result Launcher for picking an image
    private ActivityResultLauncher<String> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        db = AppDatabase.getDatabase(getApplicationContext());
        sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        currentUserId = sharedPreferences.getInt("userId", -1);

        initViews();
        initImagePickerLauncher();
        loadUserProfile();
        setupListeners();
        setupBottomNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Set the correct item to be selected every time the activity becomes visible
        bottomNavigation.setSelectedItemId(R.id.nav_profile);
    }

    private void initViews() {
        etFullName = findViewById(R.id.etFullName);
        tvEmail = findViewById(R.id.tvEmail);
        btnUpdateProfile = findViewById(R.id.btnUpdateProfile);
        btnChangePassword = findViewById(R.id.btnChangePassword);
        btnLogout = findViewById(R.id.btnLogout);
        btnSharingHistory = findViewById(R.id.btnSharingHistory);
        bottomNavigation = findViewById(R.id.bottom_navigation);
        profileImage = findViewById(R.id.profileImage);
    }

    private void initImagePickerLauncher() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        Glide.with(this).load(uri).into(profileImage);
                        saveProfileImage(uri);
                    }
                }
        );
    }

    private void loadUserProfile() {
        if (currentUserId == -1) {
            goToLogin();
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            currentUser = db.userDao().getUserById(currentUserId);
            if (currentUser != null) {
                runOnUiThread(() -> {
                    etFullName.setText(currentUser.getFullName());
                    tvEmail.setText(currentUser.getEmail());

                    if (currentUser.getProfilePictureUrl() != null && !currentUser.getProfilePictureUrl().isEmpty()) {
                        Glide.with(this).load(Uri.parse(currentUser.getProfilePictureUrl())).into(profileImage);
                    }
                });
            }
        });
    }

    private void setupListeners() {
        btnLogout.setOnClickListener(v -> {
            sharedPreferences.edit().clear().apply();
            goToLogin();
        });

        btnUpdateProfile.setOnClickListener(v -> {
            String newFullName = etFullName.getText().toString().trim();
            if (newFullName.isEmpty()) {
                Toast.makeText(this, "Full name cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            if (currentUser != null) {
                currentUser.setFullName(newFullName);
                AppDatabase.databaseWriteExecutor.execute(() -> {
                    db.userDao().update(currentUser);
                    sharedPreferences.edit().putString("userName", newFullName).apply();
                    runOnUiThread(() -> Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show());
                });
            }
        });
        btnSharingHistory.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, ViewSharingHistoryActivity.class);
            startActivity(intent);
        });
        btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());
        profileImage.setOnClickListener(v -> imagePickerLauncher.launch("image/*"));
    }

    private void showChangePasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_change_password, null);
        builder.setView(dialogView);

        final TextInputEditText etCurrentPassword = dialogView.findViewById(R.id.etCurrentPassword);
        final TextInputEditText etNewPassword = dialogView.findViewById(R.id.etNewPassword);
        final TextInputEditText etConfirmNewPassword = dialogView.findViewById(R.id.etConfirmNewPassword);
        final TextInputLayout layoutCurrentPassword = dialogView.findViewById(R.id.layoutCurrentPassword);
        final TextInputLayout layoutNewPassword = dialogView.findViewById(R.id.layoutNewPassword);
        final TextInputLayout layoutConfirmPassword = dialogView.findViewById(R.id.layoutConfirmPassword);

        etCurrentPassword.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                validateCurrentPassword(etCurrentPassword, layoutCurrentPassword);
            }
        });
        etNewPassword.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                validateNewPassword(etNewPassword, layoutNewPassword);
            }
        });
        etConfirmNewPassword.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                validateConfirmPassword(etNewPassword, etConfirmNewPassword, layoutConfirmPassword);
            }
        });

        builder.setTitle("Change Password");
        builder.setPositiveButton("Save", null);
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            boolean isCurrentPassValid = validateCurrentPassword(etCurrentPassword, layoutCurrentPassword);
            boolean isNewPassValid = validateNewPassword(etNewPassword, layoutNewPassword);
            boolean isConfirmPassValid = validateConfirmPassword(etNewPassword, etConfirmNewPassword, layoutConfirmPassword);

            if (!isCurrentPassValid || !isNewPassValid || !isConfirmPassValid) {
                return;
            }

            String currentPass = etCurrentPassword.getText().toString().trim();
            String newPass = etNewPassword.getText().toString().trim();

            AppDatabase.databaseWriteExecutor.execute(() -> {
                User user = db.userDao().getUserById(currentUserId);

                if (PasswordHasher.verifyPassword(currentPass, user.getPassword())) {
                    String hashedNewPassword = PasswordHasher.hashPassword(newPass);
                    user.setPassword(hashedNewPassword);
                    db.userDao().update(user);

                    runOnUiThread(() -> {
                        Toast.makeText(this, "Password changed successfully!", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    });
                } else {
                    runOnUiThread(() -> layoutCurrentPassword.setError("Incorrect current password"));
                }
            });
        });
    }

    private boolean validateCurrentPassword(TextInputEditText editText, TextInputLayout layout) {
        if (editText.getText().toString().trim().isEmpty()) {
            layout.setError("Current password cannot be empty");
            return false;
        } else {
            layout.setError(null);
            return true;
        }
    }

    private boolean validateNewPassword(TextInputEditText editText, TextInputLayout layout) {
        String newPass = editText.getText().toString().trim();
        if (newPass.isEmpty()) {
            layout.setError("New password cannot be empty");
            return false;
        } else if (newPass.length() < 6) {
            layout.setError("Password must be at least 6 characters");
            return false;
        } else {
            layout.setError(null);
            return true;
        }
    }

    private boolean validateConfirmPassword(TextInputEditText newPassword, TextInputEditText confirmPassword, TextInputLayout confirmLayout) {
        String newPass = newPassword.getText().toString().trim();
        String confirmPass = confirmPassword.getText().toString().trim();
        if (confirmPass.isEmpty()) {
            confirmLayout.setError("Please confirm your password");
            return false;
        } else if (!newPass.equals(confirmPass)) {
            confirmLayout.setError("Passwords do not match");
            return false;
        } else {
            confirmLayout.setError(null);
            return true;
        }
    }

    private void saveProfileImage(Uri imageUri) {
        if (currentUser != null) {
            currentUser.setProfilePictureUrl(imageUri.toString());
            AppDatabase.databaseWriteExecutor.execute(() -> {
                db.userDao().update(currentUser);
                runOnUiThread(() -> Toast.makeText(this, "Profile image updated", Toast.LENGTH_SHORT).show());
            });
        }
    }

    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_dashboard) {
                startActivity(new Intent(this, CertificateListActivity.class));
                finish(); // Sau đó đóng Activity Profile
                return true;
            } else if (itemId == R.id.nav_archive) {
                startActivity(new Intent(this, ArchiveActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_profile) {
                // Đã ở màn hình này
                return true;
            } else if (itemId == R.id.nav_manage_tags) {
                startActivity(new Intent(this, TagManagementActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_showcase) {
                startActivity(new Intent(this, ShowcaseActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.nav_add_cert) {
                startActivity(new Intent(this, UploadCertificateActivity.class));
                finish();
                return true;
            }
            return false;
        });
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}