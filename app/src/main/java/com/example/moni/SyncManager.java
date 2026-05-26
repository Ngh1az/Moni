package com.example.moni;

import android.content.Context;

import com.example.moni.db.MoniDatabase;
import com.example.moni.db.SyncStatus;
import com.example.moni.db.TransactionDao;
import com.example.moni.db.TransactionEntity;
import com.example.moni.db.TransactionMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

public final class SyncManager {

    private static final int PAGE_SIZE = 100;
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();

    private SyncManager() {}

    public static void syncIfOnline(Context context) {
        if (!NetworkMonitor.isOnline(context)) {
            return;
        }
        ApiHelper.withToken(
                () -> EXEC.execute(() -> {
                    try {
                        pushPendingInternal(context.getApplicationContext());
                        pullFromServerInternal(context.getApplicationContext());
                        TransactionRepositoryImpl.getInstance().invalidateCache();
                    } catch (Exception ignored) {
                        // Best-effort background sync
                    }
                }),
                msg -> { });
    }

    public static void pushPending(Context context, Runnable onComplete) {
        EXEC.execute(() -> {
            try {
                pushPendingInternal(context.getApplicationContext());
                TransactionRepositoryImpl.getInstance().invalidateCache();
            } finally {
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });
    }

    static void pushPendingInternal(Context context) {
        if (!NetworkMonitor.isOnline(context)) {
            return;
        }
        String token = TokenHolder.idToken;
        if (token == null || token.isEmpty()) {
            return;
        }

        TransactionDao dao = MoniDatabase.get(context).transactionDao();
        List<TransactionEntity> pending = new ArrayList<>(dao.getPending(SyncStatus.SYNCED));

        for (TransactionEntity entity : pending) {
            try {
                syncOnePending(dao, entity);
            } catch (IOException ignored) {
                // Retry on next sync
            }
        }
    }

    private static void syncOnePending(TransactionDao dao, TransactionEntity entity) throws IOException {
        if (SyncStatus.PENDING_DELETE.equals(entity.syncStatus)) {
            if (!TransactionMapper.isLocalId(entity.id)) {
                Response<DeleteResponse> response = RetrofitClient.INSTANCE.getInstance()
                        .deleteTransaction(entity.id)
                        .execute();
                if (!response.isSuccessful()) {
                    return;
                }
            }
            dao.deleteById(entity.id);
            return;
        }

        NoteRequest request = new NoteRequest(
                entity.title,
                entity.content,
                entity.amount != null ? entity.amount : 0,
                entity.currency,
                entity.type,
                entity.imageUrl,
                entity.recurringId
        );

        if (SyncStatus.PENDING_CREATE.equals(entity.syncStatus)
                || TransactionMapper.isLocalId(entity.id)) {
            Response<NoteItem> response = RetrofitClient.INSTANCE.getInstance()
                    .createTransaction(request)
                    .execute();
            if (response.isSuccessful() && response.body() != null) {
                dao.deleteById(entity.id);
                dao.upsert(TransactionMapper.fromNoteItem(response.body(), SyncStatus.SYNCED));
            }
            return;
        }

        if (SyncStatus.PENDING_UPDATE.equals(entity.syncStatus)) {
            Response<NoteItem> response = RetrofitClient.INSTANCE.getInstance()
                    .updateTransaction(entity.id, request)
                    .execute();
            if (response.isSuccessful() && response.body() != null) {
                dao.upsert(TransactionMapper.fromNoteItem(response.body(), SyncStatus.SYNCED));
            }
        }
    }

    static List<NoteItem> pullFromServerInternal(Context context) {
        if (!NetworkMonitor.isOnline(context)) {
            return TransactionRepositoryImpl.getInstance().loadOffline(context);
        }
        String token = TokenHolder.idToken;
        if (token == null || token.isEmpty()) {
            return TransactionRepositoryImpl.getInstance().loadOffline(context);
        }

        try {
            List<NoteItem> serverItems = fetchAllPages();
            TransactionDao dao = MoniDatabase.get(context).transactionDao();
            Set<String> pendingLocalIds = new HashSet<>();
            for (TransactionEntity pending : dao.getPending(SyncStatus.SYNCED)) {
                pendingLocalIds.add(pending.id);
            }

            Set<String> serverIds = new HashSet<>();
            for (NoteItem item : serverItems) {
                if (item.getId() != null) {
                    serverIds.add(item.getId());
                }
            }
            for (TransactionEntity synced : dao.getSynced(SyncStatus.SYNCED)) {
                if (!serverIds.contains(synced.id) && !pendingLocalIds.contains(synced.id)) {
                    dao.deleteById(synced.id);
                }
            }

            for (NoteItem item : serverItems) {
                if (item.getId() == null) {
                    continue;
                }
                TransactionEntity existing = dao.getById(item.getId());
                if (existing != null && pendingLocalIds.contains(existing.id)) {
                    continue;
                }
                dao.upsert(TransactionMapper.fromNoteItem(item, SyncStatus.SYNCED));
            }
        } catch (IOException ignored) {
            // Keep local data
        }
        return TransactionRepositoryImpl.getInstance().loadOffline(context);
    }

    private static List<NoteItem> fetchAllPages() throws IOException {
        List<NoteItem> all = new ArrayList<>();
        int page = 1;
        int totalPages = 1;
        while (page <= totalPages) {
            Response<TransactionPageResponse> response = RetrofitClient.INSTANCE.getInstance()
                    .getTransactions(page, PAGE_SIZE)
                    .execute();
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("Server error: " + response.code());
            }
            TransactionPageResponse body = response.body();
            all.addAll(body.getItems());
            totalPages = body.getTotalPages();
            page++;
        }
        return all;
    }
}
