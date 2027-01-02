package com.khetardiary.app.util;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.khetardiary.app.data.AppDatabase;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Expense;
import com.khetardiary.app.data.Income;
import com.khetardiary.app.data.KhetarDao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Schedules notifications for unpaid expenses and pending income with a due date. */
public final class DueScheduler {

    private DueScheduler() {
    }

    private static int requestCode(boolean expense, int id) {
        return 700000 + (id % 100000) * 2 + (expense ? 0 : 1);
    }

    private static PendingIntent intentFor(Context ctx, boolean expense, int id,
                                           long dueDate, String cropName, double amount, boolean create) {
        Intent i = new Intent(ctx, ReminderReceiver.class);
        i.putExtra("due", true);
        i.putExtra("expense", expense);
        i.putExtra("rowId", id);
        i.putExtra("crop", cropName == null ? "" : cropName);
        i.putExtra("amount", amount);
        i.putExtra("date", dueDate);
        int flags = PendingIntent.FLAG_IMMUTABLE | (create ? PendingIntent.FLAG_UPDATE_CURRENT : PendingIntent.FLAG_NO_CREATE);
        return PendingIntent.getBroadcast(ctx, requestCode(expense, id), i, flags);
    }

    public static void schedule(Context ctx, boolean expense, int id, long dueDate,
                                String cropName, double amount) {
        if (id <= 0 || dueDate <= 0) return;
        long when = Dates.combine(dueDate, 9, 0);
        long now = System.currentTimeMillis();
        if (when <= now) {
            // Entry saved on the due date itself after 9 AM: notify shortly instead of silently skipping.
            if (dueDate == Dates.today()) when = now + 5000;
            else return;
        }
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = intentFor(ctx, expense, id, dueDate, cropName, amount, true);
        if (pi != null) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
    }

    public static void cancel(Context ctx, boolean expense, int id) {
        if (id <= 0) return;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = intentFor(ctx, expense, id, 0, null, 0, false);
        if (pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    /** Re-schedules all future due reminders (used after boot, restore and app update). */
    public static void rescheduleAll(Context ctx) {
        final Context app = ctx.getApplicationContext();
        Bg.io(() -> {
            KhetarDao dao = AppDatabase.get(app).dao();
            Map<Integer, String> crops = new HashMap<>();
            for (Crop c : dao.getAllCropsPlain()) crops.put(c.id, c.name);
            long now = System.currentTimeMillis();
            for (Expense e : dao.getAllExpenses()) {
                if (Fmt.isUnpaid(e.paymentStatus) && e.dueDate > 0
                        && Dates.combine(e.dueDate, 9, 0) > now) {
                    schedule(app, true, e.id, e.dueDate, crops.get(e.cropId), e.amount);
                }
            }
            for (Income i : dao.getAllIncomes()) {
                if (Fmt.isUnpaid(i.paymentStatus) && i.dueDate > 0
                        && Dates.combine(i.dueDate, 9, 0) > now) {
                    schedule(app, false, i.id, i.dueDate, crops.get(i.cropId), i.amount);
                }
            }
        });
    }
}
