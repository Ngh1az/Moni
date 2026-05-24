package com.example.moni;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ExpenseFilterHelper {

    public static final class FilterOptions {
        public String category = ExpenseCategories.ALL_LABEL;
        public String searchQuery = "";
        public String amountRange = AmountRange.ALL;
        public String transactionType = "all";
        public String currencyFilter = "all";
        public long dateFromMillis = 0;
        public long dateToMillis = 0;
    }

    private ExpenseFilterHelper() {}

    @NonNull
    public static List<NoteItem> filter(
            @NonNull Context context,
            @Nullable List<NoteItem> source,
            @Nullable FilterOptions options) {
        List<NoteItem> result = new ArrayList<>();
        if (source == null || options == null) {
            return result;
        }
        String q = options.searchQuery == null
                ? ""
                : options.searchQuery.trim().toLowerCase(Locale.getDefault());
        boolean allCategories = options.category == null
                || options.category.isEmpty()
                || ExpenseCategories.ALL_LABEL.equals(options.category);

        for (NoteItem item : source) {
            String cat = ExpenseCategories.normalize(item.getTitle());
            if (!allCategories && !cat.equals(options.category)) {
                continue;
            }
            if (!"all".equals(options.transactionType)) {
                String type = TransactionType.normalize(item.getType());
                if (!type.equalsIgnoreCase(options.transactionType)) {
                    continue;
                }
            }
            if (!"all".equals(options.currencyFilter)) {
                if (!CurrencyHelper.normalize(item.getCurrency()).equals(options.currencyFilter)) {
                    continue;
                }
            }
            if (!AmountRange.matches(context, options.amountRange, item)) {
                continue;
            }
            long millis = ExpenseDateHelper.parseMillis(item.getCreatedAt());
            if (options.dateFromMillis > 0 && millis < options.dateFromMillis) {
                continue;
            }
            if (options.dateToMillis > 0 && millis > options.dateToMillis) {
                continue;
            }
            if (!q.isEmpty()) {
                String title = item.getTitle() != null
                        ? item.getTitle().toLowerCase(Locale.getDefault()) : "";
                String content = item.getContent() != null
                        ? item.getContent().toLowerCase(Locale.getDefault()) : "";
                if (!title.contains(q) && !content.contains(q)) {
                    continue;
                }
            }
            result.add(item);
        }
        return result;
    }

    public static boolean hasAdvancedFilters(@NonNull FilterOptions options) {
        return !"all".equals(options.transactionType)
                || !"all".equals(options.currencyFilter)
                || options.dateFromMillis > 0
                || options.dateToMillis > 0;
    }
}
