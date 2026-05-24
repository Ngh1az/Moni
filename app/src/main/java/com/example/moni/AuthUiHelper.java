package com.example.moni;

import android.app.Activity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputLayout;

public final class AuthUiHelper {

    private AuthUiHelper() {}

    public static void showLoading(Activity activity, boolean show) {
        View overlay = activity.findViewById(R.id.authLoadingOverlay);
        if (overlay != null) {
            overlay.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }

    public static void showError(Activity activity, String message) {
        LinearLayout layoutError = activity.findViewById(R.id.layoutError);
        TextView txtError = activity.findViewById(R.id.txtErrorMessage);
        if (layoutError != null && txtError != null) {
            txtError.setText(message);
            layoutError.setVisibility(View.VISIBLE);
        }
    }

    public static void hideError(Activity activity) {
        LinearLayout layoutError = activity.findViewById(R.id.layoutError);
        if (layoutError != null) {
            layoutError.setVisibility(View.GONE);
        }
    }

    public static void setFieldError(TextInputLayout layout, String error) {
        if (layout != null) {
            layout.setError(error);
        }
    }

    public static void clearFieldErrors(TextInputLayout... layouts) {
        for (TextInputLayout layout : layouts) {
            if (layout != null) {
                layout.setError(null);
            }
        }
    }

    public static void setEnabled(Activity activity, boolean enabled) {
        int[] ids = {
                R.id.btnLogin, R.id.btnRegister, R.id.btnGoogle,
                R.id.edtEmail, R.id.edtPassword, R.id.edtFullName,
                R.id.edtConfirmPassword, R.id.txtForgot, R.id.txtRegister, R.id.txtLogin
        };
        for (int id : ids) {
            View v = activity.findViewById(id);
            if (v != null) {
                v.setEnabled(enabled);
            }
        }
    }
}
