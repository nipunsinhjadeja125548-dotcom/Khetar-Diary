package com.khetardiary.app.util;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;

import com.khetardiary.app.data.AppDatabase;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Daily automatic backup: one JSON backup is kept on the phone and, when a folder is chosen
 * through the system picker (including Google Drive), a copy is written to that folder.
 */
public final class AutoBackup {

    private AutoBackup() {
    }

    public static final String ACTION_RUN = "com.khetardiary.app.action.AUTO_BACKUP";

    public static void schedule(Context ctx) {
        Context app = ctx.getApplicationContext();
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(app, AutoBackupReceiver.class);
        i.setAction(ACTION_RUN);
        PendingIntent pi = PendingIntent.getBroadcast(app, 950001, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        if (!Prefs.isAutoBackupEnabled(app)) return;
        long first = System.currentTimeMillis() + 6L * 60 * 60 * 1000L;
        long interval = AlarmManager.INTERVAL_DAY;
        try {
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP, first, interval, pi);
        } catch (Exception ignored) {
        }
    }

    /** Creates a backup if auto backup is enabled and none was made today. */
    public static File runIfDue(Context ctx) {
        Context app = ctx.getApplicationContext();
        if (!Prefs.isAutoBackupEnabled(app)) return null;
        String today = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        if (today.equals(Prefs.getLastAutoBackupDay(app))) return null;
        try {
            AppDatabase db = AppDatabase.get(app);
            File f = BackupManager.createBackup(app, db);
            copyToChosenFolder(app, f);
            Prefs.setLastAutoBackupDay(app, today);
            return f;
        } catch (Exception e) {
            return null;
        }
    }

    /** Copies the backup file into the SAF folder chosen in the backup screen, if any. */
    public static boolean copyToChosenFolder(Context ctx, File file) {
        String tree = Prefs.getBackupTreeUri(ctx);
        if (tree == null || tree.isEmpty()) return false;
        try {
            Uri treeUri = Uri.parse(tree);
            Uri parent = DocumentsContract.buildDocumentUriUsingTree(treeUri,
                    DocumentsContract.getTreeDocumentId(treeUri));
            Uri doc = DocumentsContract.createDocument(ctx.getContentResolver(), parent,
                    "application/json", file.getName());
            if (doc == null) return false;
            try (InputStream in = new FileInputStream(file);
                 OutputStream out = ctx.getContentResolver().openOutputStream(doc)) {
                if (out == null) return false;
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
