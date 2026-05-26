package com.example.moni;

import android.content.Context;

import java.util.List;

public interface TransactionRepository {

    interface FetchCallback {
        void onSuccess(List<NoteItem> items);

        void onError(String message);
    }

    interface ItemCallback {
        void onSuccess(NoteItem item);

        void onError(String message);
    }

    interface VoidCallback {
        void onSuccess();

        void onError(String message);
    }

    List<NoteItem> loadOffline(Context context);

    void fetchAll(FetchCallback callback);

    void syncAndFetch(Context context, FetchCallback callback);

    void create(Context context, NoteRequest request, ItemCallback callback);

    void update(Context context, String id, NoteRequest request, ItemCallback callback);

    void delete(Context context, String id, VoidCallback callback);

    NoteItem getById(Context context, String id);

    void cacheFromApi(Context context, List<NoteItem> items);

    void saveLocal(Context context, List<NoteItem> items);

    boolean isFresh(long maxAgeMs);

    boolean isSameData(List<NoteItem> left, List<NoteItem> right);

    void invalidateCache();

    void clearLocalDataSync(Context context);
}
