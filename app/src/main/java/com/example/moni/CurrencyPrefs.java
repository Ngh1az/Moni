package com.example.moni;

import android.content.Context;
import android.content.SharedPreferences;

public final class CurrencyPrefs {

    private static final String PREFS = "moni_currency";
    private static final String KEY_DISPLAY = "display_currency";
    private static final String KEY_USD_RATE = "usd_rate";

    private CurrencyPrefs() {}

    public static String getDisplayCurrency(Context context) {
        return CurrencyHelper.normalize(
                prefs(context).getString(KEY_DISPLAY, CurrencyHelper.VND));
    }

    public static void setDisplayCurrency(Context context, String currency) {
        prefs(context).edit()
                .putString(KEY_DISPLAY, CurrencyHelper.normalize(currency))
                .apply();
    }

    public static double getUsdRate(Context context) {
        float rate = prefs(context).getFloat(KEY_USD_RATE, (float) CurrencyHelper.DEFAULT_USD_RATE);
        return rate > 0 ? rate : CurrencyHelper.DEFAULT_USD_RATE;
    }

    public static void setUsdRate(Context context, double rate) {
        prefs(context).edit().putFloat(KEY_USD_RATE, (float) rate).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
