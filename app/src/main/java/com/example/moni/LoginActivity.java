package com.example.moni;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText edtEmail;
    private TextInputEditText edtPassword;
    private GoogleAuthHelper googleAuthHelper;
    private GoogleAuthHelper.GoogleAuthListener googleAuthListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        bindViews();
        setupGoogle();
        setupActions();
    }

    @Override
    protected void onStart() {
        super.onStart();
        AuthSession.checkExistingSession(this);
    }

    private void bindViews() {
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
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
                AuthUiHelper.showLoading(LoginActivity.this, false);
                AuthUiHelper.setEnabled(LoginActivity.this, true);
                Toast.makeText(LoginActivity.this, R.string.auth_google_cancelled, Toast.LENGTH_SHORT).show();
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
        MaterialButton btnLogin = findViewById(R.id.btnLogin);
        MaterialButton btnGoogle = findViewById(R.id.btnGoogle);
        TextView txtRegister = findViewById(R.id.txtRegister);
        TextView txtForgot = findViewById(R.id.txtForgot);

        btnLogin.setOnClickListener(v -> loginWithEmail());
        btnGoogle.setOnClickListener(v -> loginWithGoogle());
        txtRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        txtForgot.setOnClickListener(v -> showForgotPasswordDialog());
    }

    private void loginWithEmail() {
        AuthUiHelper.hideError(this);
        AuthUiHelper.clearFieldErrors(tilEmail, tilPassword);

        String email = textOf(edtEmail);
        String password = textOf(edtPassword);
        boolean valid = true;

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
        }
        if (!valid) return;

        setLoading(true);
        mAuth.signInWithEmailAndPassword(email.trim(), password)
                .addOnCompleteListener(this, task -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (task.isSuccessful()) {
                        onAuthSuccess();
                    } else {
                        onAuthFailed(FirebaseErrorMapper.toMessage(task.getException()));
                    }
                });
    }

    private void loginWithGoogle() {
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
                Toast.makeText(LoginActivity.this, R.string.auth_login_success, Toast.LENGTH_SHORT).show();
                AuthSession.navigateToHome(LoginActivity.this);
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

    private void showForgotPasswordDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_forgot_password, null);
        EditText edtForgotEmail = dialogView.findViewById(R.id.edtForgotEmail);
        if (!TextUtils.isEmpty(textOf(edtEmail))) {
            edtForgotEmail.setText(textOf(edtEmail));
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.forgot_title)
                .setView(dialogView)
                .setPositiveButton(R.string.forgot_send, (d, w) -> {
                    String email = edtForgotEmail.getText().toString().trim();
                    if (AuthValidator.isEmpty(email) || "INVALID".equals(AuthValidator.validateEmail(email))) {
                        Toast.makeText(this, R.string.auth_error_invalid_email, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    setLoading(true);
                    mAuth.sendPasswordResetEmail(email).addOnCompleteListener(task -> {
                        setLoading(false);
                        if (task.isSuccessful()) {
                            Toast.makeText(this, R.string.forgot_sent, Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, FirebaseErrorMapper.toMessage(task.getException()),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static String textOf(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString() : "";
    }
}
