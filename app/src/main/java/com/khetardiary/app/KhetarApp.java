package com.khetardiary.app;

import android.app.Activity;
import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

import com.khetardiary.app.ui.PinLockActivity;
import com.khetardiary.app.util.AutoBackup;
import com.khetardiary.app.util.DueScheduler;
import com.khetardiary.app.util.LocaleHelper;
import com.khetardiary.app.util.Prefs;
import com.khetardiary.app.util.ReminderReceiver;
import com.khetardiary.app.util.ThemeHelper;

public class KhetarApp extends Application {

    /** If the app was in the background longer than this, ask for the PIN again. */
    private static final long RELOCK_AFTER_MS = 60_000L;
    private int startedActivities = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        ThemeHelper.apply(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) {
                Context loc = LocaleHelper.wrap(this);
                NotificationChannel ch = new NotificationChannel(ReminderReceiver.CHANNEL_ID,
                        loc.getString(R.string.reminder_channel_name), NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription(loc.getString(R.string.reminder_channel_desc));
                nm.createNotificationChannel(ch);

                NotificationChannel dueCh = new NotificationChannel(ReminderReceiver.DUE_CHANNEL_ID,
                        loc.getString(R.string.due_channel_name), NotificationManager.IMPORTANCE_HIGH);
                dueCh.setDescription(loc.getString(R.string.due_channel_desc));
                nm.createNotificationChannel(dueCh);
            }
        }
        AutoBackup.schedule(this);
        DueScheduler.rescheduleAll(this);
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity a, Bundle b) {
            }

            @Override
            public void onActivityStarted(Activity a) {
                if (startedActivities == 0 && Prefs.hasPin(KhetarApp.this)
                        && !(a instanceof PinLockActivity)) {
                    long bg = Prefs.getBackgroundAt(KhetarApp.this);
                    if (bg > 0 && System.currentTimeMillis() - bg > RELOCK_AFTER_MS) {
                        // Overlay the lock screen; the current screen stays underneath and
                        // is revealed again after the correct PIN is entered.
                        Intent i = new Intent(KhetarApp.this, PinLockActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
                    }
                }
                startedActivities++;
            }

            @Override
            public void onActivityResumed(Activity a) {
                // Back in the foreground (or lock is now on top): clear the background mark.
                if (Prefs.hasPin(KhetarApp.this)) {
                    Prefs.setBackgroundAt(KhetarApp.this, 0);
                }
            }

            @Override
            public void onActivityStopped(Activity a) {
                startedActivities--;
                if (startedActivities <= 0) {
                    startedActivities = 0;
                    if (Prefs.hasPin(KhetarApp.this) && !a.isChangingConfigurations()) {
                        Prefs.setBackgroundAt(KhetarApp.this, System.currentTimeMillis());
                    }
                }
            }

            @Override
            public void onActivityPaused(Activity a) {
            }

            @Override
            public void onActivitySaveInstanceState(Activity a, Bundle b) {
            }

            @Override
            public void onActivityDestroyed(Activity a) {
            }
        });
    }
}
