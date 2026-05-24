package com.example.moni;

import android.text.TextUtils;
import android.util.Patterns;

public final class AuthValidator {

    private AuthValidator() {}

    public static String validateEmail(String email) {
        if (TextUtils.isEmpty(email.trim())) {
            return null; // caller uses empty string resource
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            return "INVALID";
        }
        return null;
    }

    public static boolean isEmpty(String value) {
        return TextUtils.isEmpty(value == null ? "" : value.trim());
    }

    public static boolean isPasswordStrongEnough(String password) {
        return password != null && password.length() >= 6;
    }
}
