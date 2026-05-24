package com.example.moni;

import android.content.Context;
import android.net.Uri;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

import java.util.Objects;

public final class AvatarLoader {

    private static final int TAG_LOADED_URI = R.id.imgAvatar;
    private static String lastProfileSyncUid;
    private static long lastProfileSyncMs;
    private static boolean profileSyncInFlight;

    private AvatarLoader() {}

    @Nullable
    public static Uri resolvePhotoUri(@NonNull Context context, @Nullable FirebaseUser user) {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(context);
        if (user != null && user.getPhotoUrl() != null) {
            return user.getPhotoUrl();
        }
        if (account != null && account.getPhotoUrl() != null) {
            return account.getPhotoUrl();
        }
        return null;
    }

    public static void load(@NonNull ShapeableImageView imageView, @Nullable FirebaseUser user) {
        Context context = imageView.getContext();
        Uri photoUri = resolvePhotoUri(context, user);
        imageView.setPadding(0, 0, 0, 0);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

        if (photoUri != null) {
            String uriString = photoUri.toString();
            Object loadedTag = imageView.getTag(TAG_LOADED_URI);
            if (Objects.equals(loadedTag, uriString)) {
                return;
            }
            imageView.setTag(TAG_LOADED_URI, uriString);
            imageView.setImageTintList(null);
            Glide.with(imageView)
                    .load(photoUri)
                    .circleCrop()
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.ic_person)
                    .error(R.drawable.ic_person)
                    .into(imageView);
            return;
        }

        imageView.setTag(TAG_LOADED_URI, null);
        showPlaceholder(imageView);

        if (user != null && user.getPhotoUrl() == null) {
            GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(context);
            if (account != null && account.getPhotoUrl() != null && shouldSyncProfile(user)) {
                profileSyncInFlight = true;
                syncGoogleProfile(account, user, () -> {
                    markSyncFinished(user);
                    FirebaseUser refreshed = FirebaseAuth.getInstance().getCurrentUser();
                    if (refreshed != null && refreshed.getPhotoUrl() != null) {
                        load(imageView, refreshed);
                    }
                });
            }
        }
    }

    public static void syncGoogleProfile(@NonNull GoogleSignInAccount account,
                                         @NonNull FirebaseUser user,
                                         @NonNull Runnable onComplete) {
        UserProfileChangeRequest.Builder builder = new UserProfileChangeRequest.Builder();
        if (account.getDisplayName() != null && !account.getDisplayName().trim().isEmpty()) {
            builder.setDisplayName(account.getDisplayName().trim());
        }
        if (account.getPhotoUrl() != null) {
            builder.setPhotoUri(account.getPhotoUrl());
        }
        user.updateProfile(builder.build())
                .addOnCompleteListener(task -> user.reload().addOnCompleteListener(r -> onComplete.run()));
    }

    private static synchronized boolean shouldSyncProfile(@NonNull FirebaseUser user) {
        long now = System.currentTimeMillis();
        if (profileSyncInFlight) {
            return false;
        }
        if (user.getUid() != null && user.getUid().equals(lastProfileSyncUid)
                && now - lastProfileSyncMs < 5 * 60 * 1000L) {
            return false;
        }
        return true;
    }

    private static synchronized void markSyncFinished(@NonNull FirebaseUser user) {
        profileSyncInFlight = false;
        lastProfileSyncUid = user.getUid();
        lastProfileSyncMs = System.currentTimeMillis();
    }

    private static void showPlaceholder(@NonNull ShapeableImageView imageView) {
        imageView.setImageResource(R.drawable.ic_person);
        imageView.setImageTintList(
                ContextCompat.getColorStateList(imageView.getContext(), R.color.primary));
        int pad = (int) (8 * imageView.getResources().getDisplayMetrics().density);
        imageView.setPadding(pad, pad, pad, pad);
    }
}
