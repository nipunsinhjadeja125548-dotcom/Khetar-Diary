package com.khetardiary.app.util;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.khetardiary.app.data.AppDatabase;
import com.khetardiary.app.data.Reminder;
import com.khetardiary.app.data.ReminderItem;

import java.util.List;

/** Schedules exact-ish reminder alarms with AlarmManager. */
public final class ReminderScheduler {

    private ReminderScheduler() {
    }

    private static PendingIntent intentFor(Context ctx, int id, String title, String crop, boolean create) {
        Intent i = new Intent(ctx, ReminderReceiver.class);
        i.putExtra("id", id);
        i.putExtra("title", title == null ? "" : title);
        i.putExtra("crop", crop == null ? "" : crop);
        int flags = PendingIntent.FLAG_IMMUTABLE | (create ? PendingIntent.FLAG_UPDATE_CURRENT : PendingIntent.FLAG_NO_CREATE);
        return PendingIntent.getBroadcast(ctx, id, i, flags);
    }

    public static void schedule(Context ctx, Reminder r, String cropName) {
        if (r.dateTime <= System.currentTimeMillis()) return;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = intentFor(ctx, r.id, r.title, cropName, true);
        if (pi == null) return;
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.dateTime, pi);
    }

    public static void cancel(Context ctx, int id) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = intentFor(ctx, id, null, null, false);
        if (pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    /** Re-schedules all future reminders (used after boot and after a restore). */
    public static void rescheduleAll(Context ctx) {
        final Context app = ctx.getApplicationContext();
        Bg.io(() -> {
            List<ReminderItem> items = AppDatabase.get(app).dao().getAllReminderItems();
            long now = System.currentTimeMillis();
            for (ReminderItem it : items) {
                if (it.reminder.dateTime > now) {
                    schedule(app, it.reminder, it.cropName);
                }
            }
        });
    }
}
