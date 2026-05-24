package com.example.moni;

import android.content.Context;

public final class AmountRange {

    public static final String ALL = "all";
    public static final String UNDER_100K = "under_100k";
    public static final String FROM_100K_500K = "100k_500k";
    public static final String OVER_1M = "over_1m";

    private AmountRange() {}

    public static boolean matches(Context context, String range, NoteItem item) {
        if (range == null || ALL.equals(range)) {
            return true;
        }
        double amount = CurrencyHelper.toDisplayAmount(
                item.getAmount() != null ? item.getAmount() : 0,
                item.getCurrency(),
                context);
        switch (range) {
            case UNDER_100K:
                return amount < 100_000;
            case FROM_100K_500K:
                return amount >= 100_000 && amount <= 500_000;
            case OVER_1M:
                return amount > 1_000_000;
            default:
                return true;
        }
    }
}
