package com.example.moni;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.SystemClock;
import androidx.appcompat.app.AppCompatDelegate;

public final class ThemeHelper {

    private static final String PREFS = "moni_theme";
    private static final String KEY_NIGHT_MODE = "night_mode";
    private static final String KEY_THEME_TRANSITION = "theme_transition";
    private static long lastThemeChangeMs = 0L;

    private ThemeHelper() {}

    public static void init(Context context) {
        AppCompatDelegate.setDefaultNightMode(getSavedMode(context));
    }

    public static void registerTransitionCallback(Application application) {
        application.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                applyPendingTransition(activity);
            }

            @Override public void onActivityStarted(Activity activity) {}
            @Override public void onActivityResumed(Activity activity) {}
            @Override public void onActivityPaused(Activity activity) {}
            @Override public void onActivityStopped(Activity activity) {}
            @Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}
            @Override public void onActivityDestroyed(Activity activity) {}
        });
    }

    public static boolean isDarkMode(Context context) {
        int night = context.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return night == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    public static synchronized void setDarkMode(Activity activity, boolean dark) {
        int newMode = dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
        int savedMode = getSavedMode(activity);
        int defaultMode = AppCompatDelegate.getDefaultNightMode();
        if (savedMode == newMode && defaultMode == newMode && isDarkMode(activity) == dark) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (now - lastThemeChangeMs < 700L) {
            return;
        }
        lastThemeChangeMs = now;
        saveMode(activity, newMode);
        // Always apply target mode to recover from any stale delegate state.
        AppCompatDelegate.setDefaultNightMode(newMode);
        prefs(activity).edit().putBoolean(KEY_THEME_TRANSITION, true).commit();
    }

    public static void toggle(Activity activity) {
        setDarkMode(activity, !isDarkMode(activity));
    }

    public static void applyPendingTransition(Activity activity) {
        if (prefs(activity).getBoolean(KEY_THEME_TRANSITION, false)) {
            prefs(activity).edit().putBoolean(KEY_THEME_TRANSITION, false).commit();
            activity.overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        }
    }

    private static int getSavedMode(Context context) {
        return prefs(context).getInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    private static void saveMode(Context context, int mode) {
        prefs(context).edit().putInt(KEY_NIGHT_MODE, mode).commit();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
