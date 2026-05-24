package com.example.moni;

import android.content.Context;
import android.content.SharedPreferences;

public final class SessionPrefs {

    private static final String PREFS = "moni_session";
    private static final String KEY_ONBOARDING_DONE = "onboarding_done";

    private SessionPrefs() {}

    public static boolean isOnboardingDone(Context context) {
        return prefs(context).getBoolean(KEY_ONBOARDING_DONE, false);
    }

    public static void setOnboardingDone(Context context) {
        prefs(context).edit().putBoolean(KEY_ONBOARDING_DONE, true).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
