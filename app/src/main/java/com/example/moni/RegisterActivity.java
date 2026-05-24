package com.example.moni;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class RegisterActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private TextInputLayout tilName;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputLayout tilConfirmPassword;
    private TextInputEditText edtFullName;
    private TextInputEditText edtEmail;
    private TextInputEditText edtPassword;
    private TextInputEditText edtConfirmPassword;
    private GoogleAuthHelper googleAuthHelper;
    private GoogleAuthHelper.GoogleAuthListener googleAuthListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        bindViews();
        setupGoogle();
        setupActions();
    }

    private void bindViews() {
        tilName = findViewById(R.id.tilName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        edtFullName = findViewById(R.id.edtFullName);
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);
    }

    private void setupGoogle() {
        googleAuthHelper = new GoogleAuthHelper(this);
        googleAuthListener = new GoogleAuthHelper.GoogleAuthListener() {
            @Override
            public void onSuccess() {
                onAuthSuccess();
            }

            @Override
            public void onError(String message) {
                onAuthFailed(message);
            }

            @Override
            public void onCancelled() {
                setLoading(false);
                Toast.makeText(RegisterActivity.this, R.string.auth_google_cancelled, Toast.LENGTH_SHORT).show();
            }
        };
        if (!googleAuthHelper.isConfigured()) {
            MaterialButton btnGoogle = findViewById(R.id.btnGoogle);
            btnGoogle.setEnabled(false);
            btnGoogle.setAlpha(0.6f);
            Toast.makeText(this, R.string.auth_google_config_missing, Toast.LENGTH_LONG).show();
        }
    }

    private void setupActions() {
        ImageButton btnBack = findViewById(R.id.btnBack);
        MaterialButton btnRegister = findViewById(R.id.btnRegister);
        MaterialButton btnGoogle = findViewById(R.id.btnGoogle);
        TextView txtLogin = findViewById(R.id.txtLogin);

        btnBack.setOnClickListener(v -> finish());
        btnRegister.setOnClickListener(v -> registerWithEmail());
        btnGoogle.setOnClickListener(v -> registerWithGoogle());
        txtLogin.setOnClickListener(v -> finish());
    }

    private void registerWithEmail() {
        AuthUiHelper.hideError(this);
        AuthUiHelper.clearFieldErrors(tilName, tilEmail, tilPassword, tilConfirmPassword);

        String name = textOf(edtFullName);
        String email = textOf(edtEmail);
        String password = textOf(edtPassword);
        String confirm = textOf(edtConfirmPassword);
        boolean valid = true;

        if (AuthValidator.isEmpty(name)) {
            tilName.setError(getString(R.string.auth_error_empty_name));
            valid = false;
        }
        if (AuthValidator.isEmpty(email)) {
            tilEmail.setError(getString(R.string.auth_error_empty_email));
            valid = false;
        } else if ("INVALID".equals(AuthValidator.validateEmail(email))) {
            tilEmail.setError(getString(R.string.auth_error_invalid_email));
            valid = false;
        }
        if (AuthValidator.isEmpty(password)) {
            tilPassword.setError(getString(R.string.auth_error_empty_password));
            valid = false;
        } else if (!AuthValidator.isPasswordStrongEnough(password)) {
            tilPassword.setError(getString(R.string.auth_error_short_password));
            valid = false;
        }
        if (!password.equals(confirm)) {
            tilConfirmPassword.setError(getString(R.string.auth_error_password_mismatch));
            valid = false;
        }
        if (!valid) return;

        setLoading(true);
        mAuth.createUserWithEmailAndPassword(email.trim(), password)
                .addOnCompleteListener(this, task -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (task.isSuccessful()) {
                        updateDisplayName(name.trim());
                    } else {
                        onAuthFailed(FirebaseErrorMapper.toMessage(task.getException()));
                    }
                });
    }

    private void updateDisplayName(String name) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            onAuthFailed("Không tạo được tài khoản");
            return;
        }
        UserProfileChangeRequest profile = new UserProfileChangeRequest.Builder()
                .setDisplayName(name)
                .build();
        user.updateProfile(profile).addOnCompleteListener(task -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            user.sendEmailVerification();
            onAuthSuccess();
        });
    }

    private void registerWithGoogle() {
        AuthUiHelper.hideError(this);
        setLoading(true);
        googleAuthHelper.launchSignIn(googleAuthListener);
    }

    private void onAuthSuccess() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        AuthSession.completeSignIn(this, new AuthSession.AuthCallback() {
            @Override
            public void onSuccess() {
                setLoading(false);
                Toast.makeText(RegisterActivity.this, R.string.auth_register_success, Toast.LENGTH_SHORT).show();
                AuthSession.navigateToHome(RegisterActivity.this);
            }

            @Override
            public void onError(String message) {
                onAuthFailed(message);
            }
        });
    }

    private void onAuthFailed(String message) {
        setLoading(false);
        AuthUiHelper.showError(this, message);
    }

    private void setLoading(boolean loading) {
        AuthUiHelper.showLoading(this, loading);
        AuthUiHelper.setEnabled(this, !loading);
    }

    private static String textOf(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString() : "";
    }
}
