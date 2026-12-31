package com.khetardiary.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.khetardiary.app.R;
import com.khetardiary.app.data.Reminder;
import com.khetardiary.app.data.ReminderItem;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.ReminderScheduler;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.List;

/** List of all farm reminders (upcoming and past). */
public class RemindersActivity extends BaseActivity {

    private SimpleAdapter<ReminderItem> adapter;
    private RecyclerView rvList;
    private View emptyView;
    private boolean warnedNotifications;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reminders);
        setupToolbar();

        rvList = findViewById(R.id.rvList);
        emptyView = findViewById(R.id.emptyView);
        rvList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter<>(R.layout.item_reminder, this::bindRow);
        rvList.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v ->
                startActivity(new Intent(this, AddReminderActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
        if (Build.VERSION.SDK_INT >= 33 && !warnedNotifications
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            warnedNotifications = true;
            toastLong(R.string.reminder_notifications_blocked);
        }
    }

    private void load() {
        Bg.io(() -> {
            List<ReminderItem> items = dao.getAllReminderItems();
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.submit(items);
                boolean empty = items.isEmpty();
                emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
                rvList.setVisibility(empty ? View.GONE : View.VISIBLE);
            });
        });
    }

    private void bindRow(View v, ReminderItem it, int position) {
        TextView title = v.findViewById(R.id.tvTitle);
        TextView meta = v.findViewById(R.id.tvMeta);
        TextView past = v.findViewById(R.id.tvPastBadge);
        View btnDelete = v.findViewById(R.id.btnDelete);

        final Reminder r = it.reminder;
        title.setText(r.title);
        String m = Fmt.dateTime(r.dateTime);
        if (!Fmt.isBlank(it.cropName)) {
            m += " · " + getString(R.string.reminder_crop_prefix, it.cropName);
        }
        meta.setText(m);
        past.setVisibility(r.dateTime < System.currentTimeMillis() ? View.VISIBLE : View.GONE);

        v.setOnClickListener(x -> {
            Intent i = new Intent(this, AddReminderActivity.class);
            i.putExtra(AddReminderActivity.EXTRA_ID, r.id);
            startActivity(i);
        });
        btnDelete.setOnClickListener(x ->
                confirm(R.string.reminder_delete_title, R.string.cannot_undo, () ->
                        Bg.io(() -> {
                            Reminder dbReminder = dao.getReminder(r.id);
                            if (dbReminder != null) dao.deleteReminder(dbReminder);
                            ReminderScheduler.cancel(getApplicationContext(), r.id);
                            Bg.ui(() -> {
                                if (isFinishing() || isDestroyed()) return;
                                toast(R.string.deleted);
                                load();
                            });
                        })));
    }
}
