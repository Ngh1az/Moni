package com.example.moni;

import android.net.Uri;
import android.os.CancellationSignal;
import android.util.Log;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

public class GoogleAuthHelper {

    private static final String TAG = "GoogleAuthHelper";

    public interface GoogleAuthListener {
        void onSuccess();
        void onError(String message);
        void onCancelled();
    }

    private final AppCompatActivity activity;
    private final FirebaseAuth auth;
    private final CredentialManager credentialManager;
    private final String webClientId;
    private final boolean configured;

    public GoogleAuthHelper(@NonNull AppCompatActivity activity) {
        this.activity = activity;
        this.auth = FirebaseAuth.getInstance();
        this.webClientId = activity.getString(R.string.default_web_client_id);
        this.credentialManager = CredentialManager.create(activity);
        if (TextUtils.isEmpty(this.webClientId)) {
            configured = false;
            Log.e(TAG, "Missing default_web_client_id. Google Sign-In disabled.");
            return;
        }
        configured = true;
    }

    public boolean isConfigured() {
        return configured;
    }

    public void launchSignIn(@NonNull GoogleAuthListener listener) {
        if (!configured) {
            listener.onError(activity.getString(R.string.auth_google_config_missing));
            return;
        }
        GetGoogleIdOption googleIdOption = new GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build();

        credentialManager.getCredentialAsync(
                activity,
                request,
                new CancellationSignal(),
                ContextCompat.getMainExecutor(activity),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse result) {
                        handleCredential(result, listener);
                    }

                    @Override
                    public void onError(GetCredentialException e) {
                        Log.w(TAG, "Credential Manager Google sign in failed", e);
                        String errorClass = e.getClass().getSimpleName();
                        if ("GetCredentialCancellationException".equals(errorClass)
                                || "GetCredentialInterruptedException".equals(errorClass)) {
                            listener.onCancelled();
                            return;
                        }
                        listener.onError(activity.getString(R.string.auth_google_failed));
                    }
                }
        );
    }

    private void handleCredential(GetCredentialResponse result, GoogleAuthListener listener) {
        Credential credential = result.getCredential();
        if (!(credential instanceof CustomCredential)) {
            listener.onCancelled();
            return;
        }
        CustomCredential customCredential = (CustomCredential) credential;
        if (!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(customCredential.getType())) {
            listener.onCancelled();
            return;
        }

        try {
            GoogleIdTokenCredential googleCredential = GoogleIdTokenCredential.createFrom(customCredential.getData());
            String idToken = googleCredential.getIdToken();
            if (TextUtils.isEmpty(idToken)) {
                listener.onError(activity.getString(R.string.auth_google_failed));
                return;
            }
            signInFirebase(
                    idToken,
                    googleCredential.getDisplayName(),
                    googleCredential.getProfilePictureUri(),
                    listener
            );
        } catch (Exception e) {
            Log.w(TAG, "Google token parse failed", e);
            listener.onError(FirebaseErrorMapper.toMessage(e));
        }
    }

    private void signInFirebase(
            String idToken,
            String displayName,
            Uri photoUri,
            GoogleAuthListener listener
    ) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        auth.signInWithCredential(credential).addOnCompleteListener(activity, task -> {
            if (activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            if (task.isSuccessful()) {
                FirebaseUser user = auth.getCurrentUser();
                if (user != null) {
                    listener.onSuccess();
                    maybeUpdateProfile(user, displayName, photoUri);
                } else {
                    listener.onSuccess();
                }
            } else {
                listener.onError(FirebaseErrorMapper.toMessage(task.getException()));
            }
        });
    }

    private void maybeUpdateProfile(FirebaseUser user, String displayName, Uri photoUri) {
        boolean shouldUpdateName = !TextUtils.isEmpty(displayName) && TextUtils.isEmpty(user.getDisplayName());
        boolean shouldUpdatePhoto = photoUri != null && user.getPhotoUrl() == null;
        if (!shouldUpdateName && !shouldUpdatePhoto) {
            return;
        }
        UserProfileChangeRequest.Builder builder = new UserProfileChangeRequest.Builder();
        if (shouldUpdateName) {
            builder.setDisplayName(displayName.trim());
        }
        if (shouldUpdatePhoto) {
            builder.setPhotoUri(photoUri);
        }
        user.updateProfile(builder.build());
    }
}
