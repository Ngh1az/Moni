package com.example.moni;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public final class NoteLocalCache {

    private static final String PREFS = "moni_note_cache";
    private static final String KEY_JSON = "notes_json";
    private static final Gson GSON = new Gson();

    private NoteLocalCache() {}

    public static void save(Context context, List<NoteItem> notes) {
        prefs(context).edit().putString(KEY_JSON, GSON.toJson(notes)).apply();
    }

    public static List<NoteItem> load(Context context) {
        String json = prefs(context).getString(KEY_JSON, "[]");
        Type type = new TypeToken<List<NoteItem>>() {}.getType();
        List<NoteItem> list = GSON.fromJson(json, type);
        return list != null ? list : new ArrayList<>();
    }

    public static void clear(Context context) {
        prefs(context).edit().remove(KEY_JSON).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
