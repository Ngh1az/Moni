package com.example.moni;

import android.content.Context;

import java.util.List;

/**
 * @deprecated Use {@link TransactionRepositoryImpl#getInstance()} instead.
 */
@Deprecated
public final class NoteRepository {

    private static final TransactionRepository DELEGATE = TransactionRepositoryImpl.getInstance();

    private NoteRepository() {}

    public static List<NoteItem> loadOffline(Context context) {
        return DELEGATE.loadOffline(context);
    }

    public static void cacheFromApi(Context context, List<NoteItem> items) {
        DELEGATE.cacheFromApi(context, items);
    }

    public static void saveLocal(Context context, List<NoteItem> items) {
        DELEGATE.saveLocal(context, items);
    }

    public static boolean isFresh(long maxAgeMs) {
        return DELEGATE.isFresh(maxAgeMs);
    }

    public static boolean isSameData(List<NoteItem> left, List<NoteItem> right) {
        return DELEGATE.isSameData(left, right);
    }
}
