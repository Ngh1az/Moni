package com.example.moni;

import android.content.Context;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseUser;

public final class UserDisplay {

    private UserDisplay() {}

    @NonNull
    public static String name(FirebaseUser user, @NonNull Context context) {
        if (user == null) {
            return context.getString(R.string.default_user_name);
        }
        if (user.getDisplayName() != null && !user.getDisplayName().trim().isEmpty()) {
            return user.getDisplayName().trim();
        }
        String email = user.getEmail();
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf('@'));
        }
        return context.getString(R.string.default_user_name);
    }
}
