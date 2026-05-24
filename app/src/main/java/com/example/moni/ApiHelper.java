package com.example.moni;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public final class ApiHelper {

    public interface ReadyCallback {
        void onReady();
    }

    public interface ErrorCallback {
        void onError(String message);
    }

    private ApiHelper() {}

    public static void withToken(ReadyCallback onReady, ErrorCallback onError) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            onError.onError("Chưa đăng nhập");
            return;
        }
        boolean forceRefresh = TokenHolder.idToken == null || TokenHolder.idToken.isEmpty();
        user.getIdToken(forceRefresh).addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                TokenHolder.idToken = task.getResult().getToken();
                onReady.onReady();
            } else if (!forceRefresh) {
                user.getIdToken(true).addOnCompleteListener(retry -> {
                    if (retry.isSuccessful() && retry.getResult() != null) {
                        TokenHolder.idToken = retry.getResult().getToken();
                        onReady.onReady();
                    } else {
                        onError.onError("Không lấy được token");
                    }
                });
            } else {
                onError.onError("Không lấy được token");
            }
        });
    }
}
