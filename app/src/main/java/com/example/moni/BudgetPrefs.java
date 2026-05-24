package com.example.moni;

import android.content.Context;
import android.content.SharedPreferences;

public final class BudgetPrefs {

    private static final String PREFS = "moni_budget";
    private static final String KEY_MONTHLY = "monthly_budget";

    private BudgetPrefs() {}

    public static long getMonthlyBudget(Context context) {
        return prefs(context).getLong(KEY_MONTHLY, 0L);
    }

    public static void setMonthlyBudget(Context context, long amount) {
        prefs(context).edit().putLong(KEY_MONTHLY, Math.max(0L, amount)).apply();
        BudgetAlertHelper.resetAlertForCurrentMonth(context);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
