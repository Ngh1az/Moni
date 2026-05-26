package com.example.moni;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Objects;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AuthSession {

    private static final String TAG = "AuthSession";

    public interface AuthCallback {
        void onSuccess();
        void onError(String message);
    }

    private AuthSession() {}

    public static void completeSignIn(@NonNull Activity activity, @NonNull AuthCallback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            safeCallback(activity, callback, false, "Không có phiên đăng nhập");
            return;
        }

        String uid = user.getUid();
        String lastUid = SessionPrefs.getLastUserId(activity);
        if (lastUid != null && !lastUid.equals(uid)) {
            TransactionRepositoryImpl.getInstance().clearLocalDataSync(activity);
        }
        SessionPrefs.setLastUserId(activity, uid);

        user.getIdToken(false).addOnCompleteListener(cachedTask -> {
            if (activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            if (cachedTask.isSuccessful() && cachedTask.getResult() != null) {
                TokenHolder.idToken = Objects.requireNonNull(cachedTask.getResult().getToken());
                syncBackendInBackground(activity, callback);
                return;
            }
            if (NetworkMonitor.isOnline(activity)) {
                user.getIdToken(true).addOnCompleteListener(refreshTask -> {
                    if (activity.isFinishing() || activity.isDestroyed()) {
                        return;
                    }
                    if (refreshTask.isSuccessful() && refreshTask.getResult() != null) {
                        TokenHolder.idToken = Objects.requireNonNull(refreshTask.getResult().getToken());
                        syncBackendInBackground(activity, callback);
                    } else {
                        Log.w(TAG, "Token refresh failed, continuing offline");
                        safeCallback(activity, callback, true, null);
                    }
                });
            } else {
                Log.w(TAG, "Offline cold start, continuing with local session");
                safeCallback(activity, callback, true, null);
            }
        });
    }

    private static void syncBackendInBackground(@NonNull Activity activity, @NonNull AuthCallback callback) {
        safeCallback(activity, callback, true, null);
        if (!NetworkMonitor.isOnline(activity)) {
            return;
        }
        RetrofitClient.INSTANCE.getInstance().login().enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                if (response.isSuccessful()) {
                    FcmHelper.INSTANCE.registerToken(activity.getApplicationContext());
                } else {
                    Log.w(TAG, "Backend login HTTP " + response.code() + ", continuing offline");
                }
            }

            @Override
            public void onFailure(Call<LoginResponse> call, Throwable t) {
                Log.w(TAG, "Backend login failed, continuing offline", t);
            }
        });
    }

    private static void safeCallback(Activity activity, AuthCallback callback, boolean success, String error) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            if (success) {
                callback.onSuccess();
            } else {
                callback.onError(error);
            }
        });
    }

    public static void navigateToHome(Context context) {
        Intent intent = new Intent(context, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
        if (context instanceof Activity) {
            ((Activity) context).finish();
        }
    }

    public static void checkExistingSession(Activity activity) {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }
        AuthUiHelper.showLoading(activity, true);
        completeSignIn(activity, new AuthCallback() {
            @Override
            public void onSuccess() {
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                AuthUiHelper.showLoading(activity, false);
                navigateToHome(activity);
            }

            @Override
            public void onError(String message) {
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                AuthUiHelper.showLoading(activity, false);
                if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                    navigateToHome(activity);
                    return;
                }
                if (message != null && !message.isEmpty()) {
                    Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
                }
            }
        });
    }
}
