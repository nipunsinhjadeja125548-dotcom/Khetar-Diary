package com.khetardiary.app.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.khetardiary.app.R;
import com.khetardiary.app.ui.ShortcutActivity;
import com.khetardiary.app.util.LocaleHelper;

/** Home-screen widget with quick shortcuts for expense, income and report. */
public class KhetarWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        Context loc = LocaleHelper.wrap(context);
        for (int id : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_khetar);
            views.setTextViewText(R.id.widgetExpense, loc.getString(R.string.widget_expense));
            views.setTextViewText(R.id.widgetIncome, loc.getString(R.string.widget_income));
            views.setTextViewText(R.id.widgetReport, loc.getString(R.string.widget_report));
            views.setOnClickPendingIntent(R.id.widgetExpense, pending(context, "expense", 1));
            views.setOnClickPendingIntent(R.id.widgetIncome, pending(context, "income", 2));
            views.setOnClickPendingIntent(R.id.widgetReport, pending(context, "report", 3));
            appWidgetManager.updateAppWidget(id, views);
        }
    }

    private static PendingIntent pending(Context context, String dest, int requestCode) {
        Intent i = new Intent(context, ShortcutActivity.class);
        i.putExtra(ShortcutActivity.EXTRA_DEST, dest);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(context, requestCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
