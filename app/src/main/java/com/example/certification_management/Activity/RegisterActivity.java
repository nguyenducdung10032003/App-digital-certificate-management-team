package com.example.certification_management.Activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.certification_management.DataHelper.AppDatabase;
import com.example.certification_management.Entity.User;
import com.example.certification_management.R;
import com.example.certification_management.Utils.PasswordHasher;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterActivity extends AppCompatActivity {
    private EditText etFullName, etEmail, etPassword, etConfirmPassword;
    private TextInputLayout layoutFullName, layoutEmail, layoutPassword, layoutConfirmPassword;
    private Button btnRegister;
    private TextView tvGoToLogin;
    private ProgressBar progressBar;
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = AppDatabase.getDatabase(getApplicationContext());

        initViews();
        setupListeners();
    }

    private void initViews() {
        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        layoutFullName = findViewById(R.id.layoutFullName);
        layoutEmail = findViewById(R.id.layoutEmail);
        layoutPassword = findViewById(R.id.layoutPassword);
        layoutConfirmPassword = findViewById(R.id.layoutConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvGoToLogin = findViewById(R.id.tvGoToLogin);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupListeners() {
        btnRegister.setOnClickListener(v -> handleRegister());
        tvGoToLogin.setOnClickListener(v -> finish());

        // --- SET LISTENERS FOR REAL-TIME VALIDATION ---
        etFullName.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) { // When the user moves focus away from this field
                validateFullName();
            }
        });

        etEmail.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                validateEmail();
            }
        });

        etPassword.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                validatePassword();
            }
        });

        etConfirmPassword.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                validateConfirmPassword();
            }
        });
    }

    private void handleRegister() {
        // On Register button click, validate all fields one last time
        boolean isFullNameValid = validateFullName();
        boolean isEmailValid = validateEmail();
        boolean isPasswordValid = validatePassword();
        boolean isConfirmPasswordValid = validateConfirmPassword();

        if (!isFullNameValid || !isEmailValid || !isPasswordValid || !isConfirmPasswordValid) {
            // If any field is invalid, stop
            return;
        }

        setLoading(true);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            String email = etEmail.getText().toString().trim();
            if (db.userDao().getUserByEmail(email) != null) {
                runOnUiThread(() -> {
                    layoutEmail.setError("This email is already in use");
                    setLoading(false);
                });
                return;
            }

            String fullName = etFullName.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            String hashedPassword = PasswordHasher.hashPassword(password);
            User newUser = new User(email, fullName, hashedPassword);

            long newUserId = db.userDao().insert(newUser);
            newUser.setUserId((int) newUserId);

            saveUserSession(newUser);

            runOnUiThread(() -> {
                Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(RegisterActivity.this, CertificateListActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        });
    }

    // --- INDIVIDUAL VALIDATION METHODS ---
    private boolean validateFullName() {
        String fullName = etFullName.getText().toString().trim();
        if (fullName.isEmpty()) {
            layoutFullName.setError("Full name cannot be empty");
            return false;
        } else {
            layoutFullName.setError(null);
            return true;
        }
    }

    private boolean validateEmail() {
        String email = etEmail.getText().toString().trim();
        if (email.isEmpty()) {
            layoutEmail.setError("Email cannot be empty");
            return false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            layoutEmail.setError("Invalid email format");
            return false;
        } else {
            layoutEmail.setError(null);
            return true;
        }
    }

    private boolean validatePassword() {
        String password = etPassword.getText().toString().trim();
        if (password.isEmpty()) {
            layoutPassword.setError("Password cannot be empty");
            return false;
        } else if (password.length() < 6) {
            layoutPassword.setError("Password must be at least 6 characters");
            return false;
        } else {
            layoutPassword.setError(null);
            // Re-validate the confirm password field if the password changes
            if(etConfirmPassword.getText().length() > 0) {
                validateConfirmPassword();
            }
            return true;
        }
    }

    private boolean validateConfirmPassword() {
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();
        if (confirmPassword.isEmpty()) {
            layoutConfirmPassword.setError("Please confirm your password");
            return false;
        } else if (!password.equals(confirmPassword)) {
            layoutConfirmPassword.setError("Passwords do not match");
            return false;
        } else {
            layoutConfirmPassword.setError(null);
            return true;
        }
    }

    private void saveUserSession(User user) {
        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putInt("userId", user.getUserId());
        editor.putString("userEmail", user.getEmail());
        editor.putString("userName", user.getFullName());
        editor.apply();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!loading);
    }
}