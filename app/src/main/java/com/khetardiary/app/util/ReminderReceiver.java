package com.khetardiary.app.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.khetardiary.app.R;
import com.khetardiary.app.ui.RemindersActivity;

/** Shows the notification when a reminder alarm fires. */
public class ReminderReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "khetar_reminders";

    public static final String DUE_CHANNEL_ID = "khetar_due";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent.getBooleanExtra("due", false)) {
            handleDue(context, intent);
            return;
        }
        int id = intent.getIntExtra("id", 0);
        String title = intent.getStringExtra("title");
        String crop = intent.getStringExtra("crop");
        // Resolve strings with the language chosen inside the app.
        Context loc = LocaleHelper.wrap(context);
        if (title == null || title.isEmpty()) title = loc.getString(R.string.reminders_title);

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID,
                    loc.getString(R.string.reminder_channel_name), NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription(loc.getString(R.string.reminder_channel_desc));
            nm.createNotificationChannel(ch);
        }

        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent open = new Intent(context, RemindersActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String text = (crop == null || crop.isEmpty())
                ? loc.getString(R.string.reminder_notification_text_general)
                : loc.getString(R.string.reminder_notification_text_crop, crop);

        NotificationCompat.Builder b = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pi);

        try {
            NotificationManagerCompat.from(context).notify(id, b.build());
        } catch (SecurityException ignored) {
            // Notification permission revoked between the check and notify().
        }
    }

    private void handleDue(Context context, Intent intent) {
        boolean expense = intent.getBooleanExtra("expense", true);
        int rowId = intent.getIntExtra("rowId", 0);
        String cropName = intent.getStringExtra("crop");
        double amount = intent.getDoubleExtra("amount", 0);
        long date = intent.getLongExtra("date", 0);
        Context loc = LocaleHelper.wrap(context);

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(DUE_CHANNEL_ID,
                    loc.getString(R.string.due_channel_name), NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription(loc.getString(R.string.due_channel_desc));
            nm.createNotificationChannel(ch);
        }
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        String title = loc.getString(R.string.due_notif_title);
        String text;
        if (cropName == null || cropName.isEmpty()) cropName = "—";
        if (expense) {
            text = loc.getString(R.string.due_notif_expense, cropName, Fmt.num(amount), Fmt.date(date));
        } else {
            text = loc.getString(R.string.due_notif_income, cropName, Fmt.num(amount), Fmt.date(date));
        }

        Intent open = new Intent(context, com.khetardiary.app.ui.TransactionListActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra(com.khetardiary.app.ui.TransactionListActivity.EXTRA_MODE,
                expense ? com.khetardiary.app.ui.TransactionListActivity.MODE_EXPENSE
                        : com.khetardiary.app.ui.TransactionListActivity.MODE_INCOME);
        PendingIntent pi = PendingIntent.getActivity(context, 800000 + rowId, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(context, DUE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pi);

        try {
            NotificationManagerCompat.from(context).notify(800000 + rowId * 2 + (expense ? 0 : 1), b.build());
        } catch (SecurityException ignored) {
        }
    }
}
