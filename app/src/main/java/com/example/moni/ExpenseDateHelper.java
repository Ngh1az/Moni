package com.example.moni;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public final class ExpenseDateHelper {

    private static final SimpleDateFormat ISO_FORMAT =
            new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
    private static final SimpleDateFormat DAY_FORMAT =
            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    static {
        ISO_FORMAT.setTimeZone(TimeZone.getTimeZone("UTC"));
    }

    private ExpenseDateHelper() {}

    public static long parseMillis(@Nullable String iso) {
        if (iso == null || iso.isEmpty()) {
            return System.currentTimeMillis();
        }
        try {
            return ISO_FORMAT.parse(iso).getTime();
        } catch (Exception e) {
            try {
                return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).parse(iso).getTime();
            } catch (Exception ignored) {
                return System.currentTimeMillis();
            }
        }
    }

    @NonNull
    public static String headerLabel(@NonNull Context context, long millis) {
        Calendar today = startOfDay(Calendar.getInstance());
        Calendar target = startOfDay(Calendar.getInstance());
        target.setTimeInMillis(millis);

        if (isSameDay(today, target)) {
            return context.getString(R.string.date_today);
        }

        Calendar yesterday = (Calendar) today.clone();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (isSameDay(yesterday, target)) {
            return context.getString(R.string.date_yesterday);
        }

        return DAY_FORMAT.format(new Date(millis));
    }

    @NonNull
    public static List<ExpenseListAdapter.Row> buildGroupedRows(
            @NonNull Context context,
            @NonNull List<NoteItem> items) {
        List<NoteItem> sorted = new ArrayList<>(items);
        sorted.sort((a, b) -> Long.compare(parseMillis(b.getCreatedAt()), parseMillis(a.getCreatedAt())));

        Map<Long, List<NoteItem>> groups = new LinkedHashMap<>();
        for (NoteItem item : sorted) {
            long dayKey = dayKey(parseMillis(item.getCreatedAt()));
            List<NoteItem> bucket = groups.get(dayKey);
            if (bucket == null) {
                bucket = new ArrayList<>();
                groups.put(dayKey, bucket);
            }
            bucket.add(item);
        }

        List<ExpenseListAdapter.Row> rows = new ArrayList<>();
        for (Map.Entry<Long, List<NoteItem>> entry : groups.entrySet()) {
            rows.add(ExpenseListAdapter.Row.header(headerLabel(context, entry.getKey())));
            for (NoteItem item : entry.getValue()) {
                rows.add(ExpenseListAdapter.Row.item(item));
            }
        }
        return rows;
    }

    private static long dayKey(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        return startOfDay(cal).getTimeInMillis();
    }

    private static Calendar startOfDay(Calendar cal) {
        Calendar copy = (Calendar) cal.clone();
        copy.set(Calendar.HOUR_OF_DAY, 0);
        copy.set(Calendar.MINUTE, 0);
        copy.set(Calendar.SECOND, 0);
        copy.set(Calendar.MILLISECOND, 0);
        return copy;
    }

    private static boolean isSameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    @NonNull
    public static String formatDay(long millis) {
        return DAY_FORMAT.format(new Date(millis));
    }
}
