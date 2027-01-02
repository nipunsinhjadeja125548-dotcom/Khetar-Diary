package com.khetardiary.app.util;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Runs the daily automatic backup alarm. */
public class AutoBackupReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        final Context app = context.getApplicationContext();
        Bg.io(() -> {
            AutoBackup.runIfDue(app);
            AutoBackup.schedule(app);
        });
    }
}
