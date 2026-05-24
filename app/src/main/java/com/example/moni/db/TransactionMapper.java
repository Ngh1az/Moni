package com.example.moni.db;

import com.example.moni.NoteItem;
import com.example.moni.NoteRequest;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class TransactionMapper {

    private TransactionMapper() {}

    public static NoteItem toNoteItem(TransactionEntity entity) {
        if (entity == null) {
            return null;
        }
        return new NoteItem(
                entity.id,
                entity.title,
                entity.content,
                entity.amount,
                entity.currency,
                entity.type,
                entity.imageUrl,
                entity.recurringId,
                entity.userId,
                entity.createdAt,
                entity.updatedAt
        );
    }

    public static List<NoteItem> toNoteItems(List<TransactionEntity> entities) {
        List<NoteItem> items = new ArrayList<>();
        if (entities == null) {
            return items;
        }
        for (TransactionEntity entity : entities) {
            items.add(toNoteItem(entity));
        }
        return items;
    }

    public static TransactionEntity fromNoteItem(NoteItem item, String syncStatus) {
        String id = item.getId() != null ? item.getId() : localId();
        return new TransactionEntity(
                id,
                item.getTitle(),
                item.getContent(),
                item.getAmount(),
                item.getCurrency(),
                item.getType(),
                item.getImageUrl(),
                item.getRecurringId(),
                item.getUserId(),
                item.getCreatedAt() != null ? item.getCreatedAt() : nowIso(),
                item.getUpdatedAt() != null ? item.getUpdatedAt() : nowIso(),
                syncStatus,
                System.currentTimeMillis()
        );
    }

    public static TransactionEntity fromRequest(NoteRequest request, String id, String syncStatus) {
        String now = nowIso();
        return new TransactionEntity(
                id,
                request.getTitle(),
                request.getContent(),
                request.getAmount(),
                request.getCurrency(),
                request.getType(),
                request.getImageUrl(),
                request.getRecurringId(),
                null,
                now,
                now,
                syncStatus,
                System.currentTimeMillis()
        );
    }

    public static TransactionEntity applyRequest(TransactionEntity existing, NoteRequest request,
                                                 String syncStatus) {
        existing.title = request.getTitle();
        existing.content = request.getContent();
        existing.amount = request.getAmount();
        existing.currency = request.getCurrency();
        existing.type = request.getType();
        existing.imageUrl = request.getImageUrl();
        existing.recurringId = request.getRecurringId();
        existing.updatedAt = nowIso();
        existing.syncStatus = syncStatus;
        existing.updatedAtLocal = System.currentTimeMillis();
        return existing;
    }

    public static String localId() {
        return "local-" + UUID.randomUUID();
    }

    public static boolean isLocalId(String id) {
        return id != null && id.startsWith("local-");
    }

    public static String nowIso() {
        return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).format(new Date());
    }
}
