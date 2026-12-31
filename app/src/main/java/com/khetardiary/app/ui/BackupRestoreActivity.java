package com.khetardiary.app.ui;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.khetardiary.app.R;
import com.khetardiary.app.util.BackupManager;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Create JSON backups, restore from a file or a saved backup, and share backup files. */
public class BackupRestoreActivity extends BaseActivity {

    private static final int REQ_OPEN = 401;

    private MaterialButton btnCreateBackup, btnRestoreFile;
    private TextView tvBackupsEmpty;
    private SimpleAdapter<File> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_backup_restore);
        setupToolbar();

        btnCreateBackup = findViewById(R.id.btnCreateBackup);
        btnRestoreFile = findViewById(R.id.btnRestoreFile);
        tvBackupsEmpty = findViewById(R.id.tvBackupsEmpty);
        RecyclerView rvBackups = findViewById(R.id.rvBackups);

        rvBackups.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter<>(R.layout.item_backup, this::bindRow);
        rvBackups.setAdapter(adapter);

        btnCreateBackup.setOnClickListener(v -> createBackup());
        btnRestoreFile.setOnClickListener(v -> pickFile());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadList();
    }

    private void loadList() {
        Bg.io(() -> {
            File[] files = BackupManager.backupDir(getApplicationContext()).listFiles();
            List<File> list = new ArrayList<>();
            if (files != null) {
                for (File f : files) {
                    if (f.isFile() && f.getName().endsWith(".json")) list.add(f);
                }
            }
            Collections.sort(list, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.submit(list);
                tvBackupsEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    private void bindRow(View v, File f, int position) {
        ((TextView) v.findViewById(R.id.tvBackupName)).setText(f.getName());
        ((TextView) v.findViewById(R.id.tvBackupMeta)).setText(getString(R.string.backup_item_meta,
                Fmt.dateTime(f.lastModified()), formatSize(f.length())));

        v.findViewById(R.id.btnRestore).setOnClickListener(x ->
                confirm(R.string.backup_restore_title, R.string.backup_restore_msg, R.string.restore,
                        () -> restoreFromLocal(f)));
        v.findViewById(R.id.btnShareBackup).setOnClickListener(x -> shareBackup(f));
        v.findViewById(R.id.btnDeleteBackup).setOnClickListener(x ->
                confirm(R.string.backup_delete_title, R.string.cannot_undo, R.string.delete, () -> {
                    if (f.exists() && f.delete()) {
                        toast(R.string.deleted);
                    }
                    loadList();
                }));
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb);
        return String.format(Locale.US, "%.2f MB", kb / 1024.0);
    }

    private void createBackup() {
        btnCreateBackup.setEnabled(false);
        Bg.io(() -> {
            try {
                File f = BackupManager.createBackup(getApplicationContext(), db);
                Bg.ui(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    btnCreateBackup.setEnabled(true);
                    toast(getString(R.string.backup_created, f.getName()));
                    loadList();
                });
            } catch (Exception e) {
                Bg.ui(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    btnCreateBackup.setEnabled(true);
                    toast(R.string.backup_create_error);
                });
            }
        });
    }

    private void pickFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, REQ_OPEN);
        } catch (Exception e) {
            toast(R.string.backup_read_error);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_OPEN || resultCode != Activity.RESULT_OK
                || data == null || data.getData() == null) return;

        final Uri uri = data.getData();
        Bg.io(() -> {
            String json = null;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in != null) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                    json = new String(bos.toByteArray(), StandardCharsets.UTF_8);
                }
            } catch (Exception e) {
                json = null;
            }
            final String fJson = json;
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (fJson == null) {
                    toast(R.string.backup_read_error);
                    return;
                }
                confirm(R.string.backup_restore_title, R.string.backup_restore_msg, R.string.restore,
                        () -> doRestore(fJson));
            });
        });
    }

    private void restoreFromLocal(File f) {
        Bg.io(() -> {
            String json;
            try {
                json = BackupManager.readFile(f);
            } catch (Exception e) {
                Bg.ui(() -> {
                    if (!isFinishing() && !isDestroyed()) toast(R.string.backup_read_error);
                });
                return;
            }
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                confirm(R.string.backup_restore_title, R.string.backup_restore_msg, R.string.restore,
                        () -> doRestore(json));
            });
        });
    }

    private void doRestore(String json) {
        Bg.io(() -> {
            try {
                BackupManager.restore(getApplicationContext(), db, json);
                Bg.ui(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    toast(R.string.backup_restored);
                    loadList();
                });
            } catch (Exception e) {
                Bg.ui(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    toast(R.string.backup_restore_error);
                });
            }
        });
    }

    private void shareBackup(File file) {
        try {
            Uri uri = FileProvider.getUriForFile(this, FILE_PROVIDER_AUTHORITY, file);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("application/json");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, getString(R.string.backup_share)));
        } catch (Exception e) {
            toast(R.string.error_generic);
        }
    }
}
