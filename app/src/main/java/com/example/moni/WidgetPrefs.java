package com.example.moni;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Objects;

public final class WidgetPrefs {

    private static final String PREFS = "moni_widget";
    private static final String KEY_AMOUNT = "month_expense_text";

    private WidgetPrefs() {}

    public static void setMonthExpenseText(Context context, String text) {
        SharedPreferences prefs = prefs(context);
        String previous = prefs.getString(KEY_AMOUNT, null);
        if (Objects.equals(previous, text)) {
            return;
        }
        prefs.edit().putString(KEY_AMOUNT, text).apply();
        MoniWidgetProvider.refreshAll(context);
    }

    public static String getMonthExpenseText(Context context) {
        return prefs(context).getString(KEY_AMOUNT, "0 đ");
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
