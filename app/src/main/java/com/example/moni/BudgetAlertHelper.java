package com.example.moni;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.util.Calendar;

public final class BudgetAlertHelper {

    private static final String PREFS = "moni_budget_alert";
    private static final String KEY_ALERT_MONTH = "alert_month";
    private static final int NOTIFICATION_ID = 9001;

    private BudgetAlertHelper() {}

    public static void checkAndNotify(Context context, double monthTotal, long budget) {
        if (budget <= 0 || monthTotal <= budget) {
            return;
        }

        String monthKey = currentMonthKey();
        if (monthKey.equals(getAlertedMonth(context))) {
            return;
        }

        markAlerted(context, monthKey);
        addInAppNotification(context, monthTotal, budget);
        showSystemNotification(context, monthTotal, budget);
    }

    /** Cho phép cảnh báo lại khi đổi ngân sách thấp hơn mức đang chi. */
    public static void resetAlertForCurrentMonth(Context context) {
        prefs(context).edit().remove(KEY_ALERT_MONTH).apply();
    }

    private static void addInAppNotification(Context context, double monthTotal, long budget) {
        double over = monthTotal - budget;
        NotificationStore.INSTANCE.add(
                new AppNotification(
                        context.getString(R.string.budget_alert_title),
                        context.getString(
                                R.string.budget_alert_body,
                                CurrencyHelper.formatDisplay(context, monthTotal),
                                CurrencyHelper.formatDisplay(context, budget),
                                CurrencyHelper.formatDisplay(context, over)
                        ),
                        null,
                        System.currentTimeMillis()
                )
        );
    }

    private static void showSystemNotification(Context context, double monthTotal, long budget) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                        context, android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }

        double over = monthTotal - budget;
        String body = context.getString(
                R.string.budget_alert_body,
                CurrencyHelper.formatDisplay(context, monthTotal),
                CurrencyHelper.formatDisplay(context, budget),
                CurrencyHelper.formatDisplay(context, over)
        );

        Intent intent = new Intent(context, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, FcmHelper.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle(context.getString(R.string.budget_alert_title))
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pending);

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build());
    }

    private static String currentMonthKey() {
        Calendar cal = Calendar.getInstance();
        return cal.get(Calendar.YEAR) + "-" + (cal.get(Calendar.MONTH) + 1);
    }

    private static String getAlertedMonth(Context context) {
        return prefs(context).getString(KEY_ALERT_MONTH, "");
    }

    private static void markAlerted(Context context, String monthKey) {
        prefs(context).edit().putString(KEY_ALERT_MONTH, monthKey).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
