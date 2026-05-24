package com.example.moni;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public class MoniWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_moni);
            views.setTextViewText(R.id.txtWidgetAmount, WidgetPrefs.getMonthExpenseText(context));
            Intent add = new Intent(context, HomeActivity.class);
            add.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            add.putExtra(HomeActivity.EXTRA_OPEN_QUICK_ADD, true);
            views.setOnClickPendingIntent(R.id.btnWidgetAdd,
                    android.app.PendingIntent.getActivity(context, 0, add,
                            android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE));
            Intent open = new Intent(context, HomeActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            views.setOnClickPendingIntent(R.id.widgetRoot,
                    android.app.PendingIntent.getActivity(context, 1, open,
                            android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE));
            manager.updateAppWidget(id, views);
        }
    }

    public static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new android.content.ComponentName(context, MoniWidgetProvider.class));
        if (ids.length > 0) {
            new MoniWidgetProvider().onUpdate(context, manager, ids);
        }
    }
}
