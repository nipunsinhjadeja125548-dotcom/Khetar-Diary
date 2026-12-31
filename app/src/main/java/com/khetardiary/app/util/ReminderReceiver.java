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

    @Override
    public void onReceive(Context context, Intent intent) {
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
}
