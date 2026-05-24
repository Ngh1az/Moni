package com.example.moni.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "transactions")
public class TransactionEntity {

    @PrimaryKey
    @NonNull
    public String id;

    public String title;
    public String content;
    public Double amount;
    public String currency;
    public String type;
    public String imageUrl;
    public String recurringId;
    public String userId;
    public String createdAt;
    public String updatedAt;
    public String syncStatus;
    public long updatedAtLocal;

    public TransactionEntity(@NonNull String id, String title, String content, Double amount,
                             String currency, String type, String imageUrl, String recurringId,
                             String userId, String createdAt, String updatedAt,
                             String syncStatus, long updatedAtLocal) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.amount = amount;
        this.currency = currency;
        this.type = type;
        this.imageUrl = imageUrl;
        this.recurringId = recurringId;
        this.userId = userId;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.syncStatus = syncStatus;
        this.updatedAtLocal = updatedAtLocal;
    }
}
