package com.example.moni;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.example.moni.db.MoniDatabase;
import com.example.moni.db.SyncStatus;
import com.example.moni.db.TransactionDao;
import com.example.moni.db.TransactionEntity;
import com.example.moni.db.TransactionMapper;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class TransactionRepositoryImpl implements TransactionRepository {

    private static final int PAGE_SIZE = 100;
    private static final TransactionRepositoryImpl INSTANCE = new TransactionRepositoryImpl();

    private final ExecutorService diskExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile List<NoteItem> memoryCache = new ArrayList<>();
    private volatile long lastUpdatedMs;
    private volatile boolean memoryWarm;

    private TransactionRepositoryImpl() {}

    public static TransactionRepository getInstance() {
        return INSTANCE;
    }

    @Override
    public void invalidateCache() {
        memoryWarm = false;
    }

    @Override
    public void clearLocalDataSync(Context context) {
        Context appContext = context.getApplicationContext();
        try {
            diskExecutor.submit(() -> {
                MoniDatabase.get(appContext).transactionDao().deleteAll();
                NoteLocalCache.clear(appContext);
            }).get();
        } catch (Exception ignored) {
            // Best-effort wipe before account switch
        }
        memoryCache = new ArrayList<>();
        memoryWarm = false;
        lastUpdatedMs = 0;
    }

    @Override
    public List<NoteItem> loadOffline(Context context) {
        ensureMigrated(context);
        String currentUid = currentUserId();
        if (currentUid == null) {
            return new ArrayList<>();
        }
        if (memoryWarm) {
            return filterForUser(copy(memoryCache), currentUid);
        }
        List<NoteItem> loaded = TransactionMapper.toNoteItems(
                MoniDatabase.get(context).transactionDao()
                        .getAllActive(SyncStatus.PENDING_DELETE));
        List<NoteItem> filtered = filterForUser(loaded, currentUid);
        memoryCache = copy(filtered);
        memoryWarm = true;
        return copy(filtered);
    }

    @Override
    public void fetchAll(FetchCallback callback) {
        postError(callback, "Use syncAndFetch(Context, callback)");
    }

    @Override
    public void syncAndFetch(Context context, FetchCallback callback) {
        if (context == null) {
            callback.onError("Context required");
            return;
        }
        Context appContext = context.getApplicationContext();
        List<NoteItem> local = loadOffline(appContext);
        if (!local.isEmpty()) {
            postSuccess(callback, local);
            syncInBackground(appContext);
            return;
        }
        if (!NetworkMonitor.isOnline(appContext)) {
            postSuccess(callback, local);
            return;
        }
        ApiHelper.withToken(
                () -> diskExecutor.execute(() -> {
                    try {
                        SyncManager.pushPendingInternal(appContext);
                        SyncManager.pullFromServerInternal(appContext);
                        lastUpdatedMs = System.currentTimeMillis();
                    } catch (Exception ignored) {
                        // Best-effort sync
                    }
                    memoryWarm = false;
                    postSuccess(callback, loadOffline(appContext));
                }),
                msg -> postSuccess(callback, loadOffline(appContext)));
    }

    private void syncInBackground(Context appContext) {
        if (!NetworkMonitor.isOnline(appContext)) {
            return;
        }
        ApiHelper.withToken(
                () -> diskExecutor.execute(() -> {
                    try {
                        SyncManager.pushPendingInternal(appContext);
                        SyncManager.pullFromServerInternal(appContext);
                        lastUpdatedMs = System.currentTimeMillis();
                        memoryWarm = false;
                    } catch (Exception ignored) {
                        // Best-effort background sync
                    }
                }),
                msg -> { });
    }

    @Override
    public void create(Context context, NoteRequest request, ItemCallback callback) {
        diskExecutor.execute(() -> {
            String id = TransactionMapper.localId();
            TransactionEntity entity = TransactionMapper.fromRequest(
                    request, id, SyncStatus.PENDING_CREATE);
            MoniDatabase.get(context).transactionDao().upsert(entity);
            invalidateCache();
            NoteItem item = TransactionMapper.toNoteItem(entity);
            postItemSuccess(callback, item);
            SyncManager.syncIfOnline(context);
        });
    }

    @Override
    public void update(Context context, String id, NoteRequest request, ItemCallback callback) {
        diskExecutor.execute(() -> {
            TransactionDao dao = MoniDatabase.get(context).transactionDao();
            TransactionEntity existing = dao.getById(id);
            if (existing == null) {
                postItemError(callback, "Không tìm thấy giao dịch");
                return;
            }
            String syncStatus = SyncStatus.PENDING_CREATE.equals(existing.syncStatus)
                    || TransactionMapper.isLocalId(existing.id)
                    ? SyncStatus.PENDING_CREATE
                    : SyncStatus.PENDING_UPDATE;
            TransactionEntity updated = TransactionMapper.applyRequest(existing, request, syncStatus);
            dao.upsert(updated);
            invalidateCache();
            postItemSuccess(callback, TransactionMapper.toNoteItem(updated));
            SyncManager.syncIfOnline(context);
        });
    }

    @Override
    public void delete(Context context, String id, VoidCallback callback) {
        diskExecutor.execute(() -> {
            TransactionDao dao = MoniDatabase.get(context).transactionDao();
            TransactionEntity existing = dao.getById(id);
            if (existing == null) {
                postVoidSuccess(callback);
                return;
            }
            if (SyncStatus.PENDING_CREATE.equals(existing.syncStatus)
                    || TransactionMapper.isLocalId(existing.id)) {
                dao.deleteById(id);
            } else {
                existing.syncStatus = SyncStatus.PENDING_DELETE;
                existing.updatedAtLocal = System.currentTimeMillis();
                dao.upsert(existing);
            }
            invalidateCache();
            postVoidSuccess(callback);
            SyncManager.syncIfOnline(context);
        });
    }

    @Override
    public NoteItem getById(Context context, String id) {
        ensureMigrated(context);
        TransactionEntity entity = MoniDatabase.get(context).transactionDao().getById(id);
        return TransactionMapper.toNoteItem(entity);
    }

    @Override
    public void cacheFromApi(Context context, List<NoteItem> items) {
        if (items == null) {
            return;
        }
        diskExecutor.execute(() -> {
            TransactionDao dao = MoniDatabase.get(context).transactionDao();
            for (NoteItem item : items) {
                dao.upsert(TransactionMapper.fromNoteItem(item, SyncStatus.SYNCED));
            }
            lastUpdatedMs = System.currentTimeMillis();
            invalidateCache();
        });
    }

    @Override
    public void saveLocal(Context context, List<NoteItem> items) {
        cacheFromApi(context, items);
    }

    @Override
    public boolean isFresh(long maxAgeMs) {
        return memoryWarm && lastUpdatedMs > 0
                && System.currentTimeMillis() - lastUpdatedMs < maxAgeMs;
    }

    @Override
    public boolean isSameData(List<NoteItem> left, List<NoteItem> right) {
        if (left == null || right == null || left.size() != right.size()) {
            return false;
        }
        for (int i = 0; i < left.size(); i++) {
            NoteItem a = left.get(i);
            NoteItem b = right.get(i);
            if (!Objects.equals(a.getId(), b.getId())) {
                return false;
            }
            if (!Objects.equals(a.getTitle(), b.getTitle())
                    || !Objects.equals(a.getContent(), b.getContent())
                    || !Objects.equals(a.getAmount(), b.getAmount())
                    || !Objects.equals(a.getType(), b.getType())) {
                return false;
            }
        }
        return true;
    }

    private void ensureMigrated(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences("moni_db", Context.MODE_PRIVATE);
        if (prefs.getBoolean("migrated_room", false)) {
            return;
        }
        List<NoteItem> legacy = NoteLocalCache.load(context);
        if (!legacy.isEmpty()) {
            TransactionDao dao = MoniDatabase.get(context).transactionDao();
            List<TransactionEntity> entities = new ArrayList<>();
            for (NoteItem item : legacy) {
                if (item.getId() != null) {
                    entities.add(TransactionMapper.fromNoteItem(item, SyncStatus.SYNCED));
                }
            }
            dao.upsertAll(entities);
        }
        prefs.edit().putBoolean("migrated_room", true).apply();
    }

    private void postSuccess(FetchCallback callback, List<NoteItem> items) {
        mainHandler.post(() -> callback.onSuccess(items));
    }

    private void postError(FetchCallback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }

    private void postItemSuccess(ItemCallback callback, NoteItem item) {
        mainHandler.post(() -> callback.onSuccess(item));
    }

    private void postItemError(ItemCallback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }

    private void postVoidSuccess(VoidCallback callback) {
        mainHandler.post(callback::onSuccess);
    }

    private static List<NoteItem> copy(List<NoteItem> source) {
        return source != null ? new ArrayList<>(source) : new ArrayList<>();
    }

    private static String currentUserId() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    private static List<NoteItem> filterForUser(List<NoteItem> items, String currentUid) {
        List<NoteItem> filtered = new ArrayList<>();
        if (items == null) {
            return filtered;
        }
        for (NoteItem item : items) {
            String ownerId = item.getUserId();
            if (ownerId == null || ownerId.isEmpty() || currentUid.equals(ownerId)) {
                filtered.add(item);
            }
        }
        return filtered;
    }
}
