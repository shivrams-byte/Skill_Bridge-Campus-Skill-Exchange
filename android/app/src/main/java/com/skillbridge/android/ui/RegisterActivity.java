package com.skillbridge.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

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
 * Screen 3: Student Registration Screen with full input validation and 60-minute starter grant.
 */
public class RegisterActivity extends AppCompatActivity {
    private TextInputEditText etName;
    private TextInputEditText etEmail;
    private TextInputEditText etUsn;
    private TextInputEditText etDept;
    private TextInputEditText etSemester;
    private TextInputEditText etPassword;
    private TextInputEditText etConfirm;
    private TextView tvError;
    private ProgressBar pbRegister;
    private Button btnRegister;

    private SessionManager sessionManager;
    private SkillBridgeRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        sessionManager = new SessionManager(this);
        repository = new SkillBridgeRepository(this);

        etName = findViewById(R.id.etRegName);
        etEmail = findViewById(R.id.etRegEmail);
        etUsn = findViewById(R.id.etRegUsn);
        etDept = findViewById(R.id.etRegDept);
        etSemester = findViewById(R.id.etRegSemester);
        etPassword = findViewById(R.id.etRegPassword);
        etConfirm = findViewById(R.id.etRegConfirmPassword);
        tvError = findViewById(R.id.tvRegisterError);
        pbRegister = findViewById(R.id.pbRegister);
        btnRegister = findViewById(R.id.btnRegister);
        ImageButton btnBack = findViewById(R.id.btnBackLogin);

        btnBack.setOnClickListener(v -> finish());
        btnRegister.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        String name = getText(etName);
        String email = getText(etEmail);
        String usn = getText(etUsn);
        String dept = getText(etDept);
        String semStr = getText(etSemester);
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
        String confirm = etConfirm.getText() != null ? etConfirm.getText().toString() : "";

        if (name.length() < 2) {
            showError("Please enter your full name.");
            return;
        }
        if (!ValidationHelper.isValidEmail(email)) {
            showError("Please enter a valid college email.");
            return;
        }
        if (!usn.isEmpty() && !ValidationHelper.isValidUsn(usn)) {
            showError("USN must be 5 to 20 alphanumeric characters (e.g. 1DS24CS001).");
            return;
        }
        if (dept.length() < 2) {
            showError("Please enter your department (e.g. CSE, AIML, ISE).");
            return;
        }
        if (!ValidationHelper.isValidSemester(semStr)) {
            showError("Semester must be a number between 1 and 8.");
            return;
        }
        if (!ValidationHelper.isValidPassword(password)) {
            showError("Password must be at least 6 characters long.");
            return;
        }
        if (!password.equals(confirm)) {
            showError("Passwords do not match.");
            return;
        }

        int semester = Integer.parseInt(semStr);
        setLoading(true);
        repository.register(name, email, usn, dept, semester, password, "", new ApiCallback<AuthPayload>() {
            @Override
            public void onSuccess(AuthPayload data, String message) {
                setLoading(false);
                if (data == null || data.token == null || data.user == null) {
                    showError("Unexpected registration response.");
                    return;
                }
                int balance = data.wallet != null ? data.wallet.balance : 60;
                sessionManager.saveSession(data.token, data.user, balance);
                UiHelper.showToast(RegisterActivity.this, message);
                Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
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

    private String getText(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }

    private void setLoading(boolean loading) {
        pbRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!loading);
        if (loading) {
            tvError.setVisibility(View.GONE);
        }
    }

    private void showError(String msg) {
        tvError.setText(msg);
        tvError.setVisibility(View.VISIBLE);
    }
}
