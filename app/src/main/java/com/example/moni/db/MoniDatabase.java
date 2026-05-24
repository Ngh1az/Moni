package com.example.moni.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {TransactionEntity.class}, version = 1, exportSchema = false)
public abstract class MoniDatabase extends RoomDatabase {

    private static volatile MoniDatabase instance;

    public abstract TransactionDao transactionDao();

    public static MoniDatabase get(Context context) {
        if (instance == null) {
            synchronized (MoniDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    MoniDatabase.class,
                                    "moni.db")
                            .allowMainThreadQueries()
                            .build();
                }
            }
        }
        return instance;
    }
}
