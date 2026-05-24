package com.example.moni;

import android.content.Context;
import android.net.Uri;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

public final class ReceiptImageHelper {

    public interface UploadCallback {
        void onSuccess(String downloadUrl);
        void onError(String message);
    }

    private ReceiptImageHelper() {}

    public static void upload(Context context, Uri imageUri, UploadCallback callback) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            callback.onError("Chưa đăng nhập");
            return;
        }
        String uid = auth.getCurrentUser().getUid();
        String name = "receipt_" + System.currentTimeMillis() + ".jpg";
        StorageReference ref = FirebaseStorage.getInstance()
                .getReference("receipts/" + uid + "/" + name);
        ref.putFile(imageUri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) throw task.getException();
                    return ref.getDownloadUrl();
                })
                .addOnSuccessListener(uri -> callback.onSuccess(uri.toString()))
                .addOnFailureListener(e -> {
                    Toast.makeText(context, R.string.receipt_upload_failed, Toast.LENGTH_SHORT).show();
                    callback.onError(e.getMessage() != null ? e.getMessage() : "Upload failed");
                });
    }
}
