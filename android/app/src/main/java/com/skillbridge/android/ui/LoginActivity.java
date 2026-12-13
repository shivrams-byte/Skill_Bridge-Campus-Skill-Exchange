package com.skillbridge.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.skillbridge.android.R;
import com.skillbridge.android.model.AuthPayload;
import com.skillbridge.android.network.ApiCallback;
import com.skillbridge.android.network.SessionManager;
import com.skillbridge.android.service.SkillBridgeRepository;
import com.skillbridge.android.util.UiHelper;
import com.skillbridge.android.util.ValidationHelper;

/**
 * Screen 2: Student Login Screen (Java Lab 9 event handling + SharedPreferences token storage).
 */
public class LoginActivity extends AppCompatActivity {
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextView tvError;
    private ProgressBar pbLogin;
    private Button btnLogin;

    private SessionManager sessionManager;
    private SkillBridgeRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        sessionManager = new SessionManager(this);
        repository = new SkillBridgeRepository(this);

        etEmail = findViewById(R.id.etLoginEmail);
        etPassword = findViewById(R.id.etLoginPassword);
        tvError = findViewById(R.id.tvLoginError);
        pbLogin = findViewById(R.id.pbLogin);
        btnLogin = findViewById(R.id.btnLogin);
        Button btnDemoFill = findViewById(R.id.btnDemoFill);
        TextView tvGoRegister = findViewById(R.id.tvGoRegister);
        ImageButton btnServerSettings = findViewById(R.id.btnServerSettings);

        btnLogin.setOnClickListener(v -> attemptLogin());
        btnDemoFill.setOnClickListener(v -> {
            etEmail.setText("shivrams@campus.edu");
            etPassword.setText("Student@123");
            tvError.setVisibility(View.GONE);
        });
        tvGoRegister.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
        btnServerSettings.setOnClickListener(v -> showServerUrlDialog());
    }

    private void attemptLogin() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (!ValidationHelper.isValidEmail(email)) {
            showError("Please enter a valid college email address.");
            return;
        }
        if (!ValidationHelper.isValidPassword(password)) {
            showError("Password must be at least 6 characters.");
            return;
        }

        setLoading(true);
        repository.login(email, password, new ApiCallback<AuthPayload>() {
            @Override
            public void onSuccess(AuthPayload data, String message) {
                setLoading(false);
                if (data == null || data.token == null || data.user == null) {
                    showError("Unexpected response from server.");
                    return;
                }
                int balance = data.wallet != null ? data.wallet.balance : 60;
                sessionManager.saveSession(data.token, data.user, balance);
                UiHelper.showToast(LoginActivity.this, "Welcome back, " + data.user.fullName + "!");
                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            }

            @Override
            public void onError(String message, int httpStatus) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void showServerUrlDialog() {
        EditText input = new EditText(this);
        input.setText(sessionManager.getBaseUrl());
        input.setHint("http://10.0.2.2:8080");
        new AlertDialog.Builder(this)
                .setTitle("Backend Server URL")
                .setMessage("Use http://10.0.2.2:8080 for Android Emulator or your PC's Wi-Fi IP for a physical phone.")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    sessionManager.setBaseUrl(input.getText().toString());
                    UiHelper.showToast(this, "Server URL updated: " + sessionManager.getBaseUrl());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void setLoading(boolean loading) {
        pbLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
        if (loading) {
            tvError.setVisibility(View.GONE);
        }
    }

    private void showError(String msg) {
        tvError.setText(msg);
        tvError.setVisibility(View.VISIBLE);
    }
}
