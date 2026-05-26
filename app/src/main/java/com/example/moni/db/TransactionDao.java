package com.example.moni.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface TransactionDao {

    @Query("SELECT * FROM transactions WHERE syncStatus != :deleted ORDER BY updatedAtLocal DESC")
    List<TransactionEntity> getAllActive(String deleted);

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    TransactionEntity getById(String id);

    @Query("SELECT * FROM transactions WHERE syncStatus != :synced")
    List<TransactionEntity> getPending(String synced);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(TransactionEntity entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertAll(List<TransactionEntity> entities);

    @Query("DELETE FROM transactions WHERE id = :id")
    void deleteById(String id);

    @Query("DELETE FROM transactions")
    void deleteAll();

    @Query("SELECT * FROM transactions WHERE syncStatus = :synced")
    List<TransactionEntity> getSynced(String synced);
}
