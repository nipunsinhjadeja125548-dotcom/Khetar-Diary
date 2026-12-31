package com.khetardiary.app.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Reminder;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.ReminderScheduler;

import java.util.ArrayList;
import java.util.List;

/** Add or edit a reminder for a crop (or a general one). */
public class AddReminderActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";
    public static final String EXTRA_CROP_ID = "cropId";

    private static final int REQ_NOTIF = 201;

    private int editId;
    private int initialCropId;
    private Reminder existing;

    private final List<Crop> crops = new ArrayList<>();
    private int selectedCropIndex = 0; // 0 = no crop

    private long dateMillis;
    private int hour;
    private int minute;

    private TextInputLayout tilTitle;
    private EditText etTitle, etDate, etTime;
    private MaterialAutoCompleteTextView actCrop;
    private TextView tvPastWarning;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_reminder);
        setupToolbar();

        editId = getIntent().getIntExtra(EXTRA_ID, 0);
        initialCropId = getIntent().getIntExtra(EXTRA_CROP_ID, 0);
        ((MaterialToolbar) findViewById(R.id.toolbar))
                .setTitle(editId == 0 ? R.string.reminder_add : R.string.reminder_edit);

        tilTitle = findViewById(R.id.tilTitle);
        etTitle = findViewById(R.id.etTitle);
        actCrop = findViewById(R.id.actCrop);
        etDate = findViewById(R.id.etDate);
        etTime = findViewById(R.id.etTime);
        tvPastWarning = findViewById(R.id.tvPastWarning);

        // Default: one hour from now
        long soon = System.currentTimeMillis() + 60L * 60L * 1000L;
        dateMillis = Dates.normalize(soon);
        hour = Dates.hour(soon);
        minute = Dates.minute(soon);
        refreshDateTime();

        etDate.setOnClickListener(v -> Dates.pickDate(this, dateMillis, ms -> {
            dateMillis = Dates.normalize(ms);
            refreshDateTime();
        }));
        etTime.setOnClickListener(v -> Dates.pickTime(this, Dates.combine(dateMillis, hour, minute), ms -> {
            hour = Dates.hour(ms);
            minute = Dates.minute(ms);
            refreshDateTime();
        }));

        actCrop.setInputType(InputType.TYPE_NULL);
        actCrop.setOnItemClickListener((p, v, pos, id) -> selectedCropIndex = pos);

        findViewById(R.id.btnSave).setOnClickListener(v -> save());

        requestNotificationPermission();

        loadInitial();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        }
    }

    private void refreshDateTime() {
        etDate.setText(Fmt.date(dateMillis));
        long millis = Dates.combine(dateMillis, hour, minute);
        etTime.setText(Fmt.time(millis));
        tvPastWarning.setVisibility(millis <= System.currentTimeMillis() ? View.VISIBLE : View.GONE);
    }

    private void loadInitial() {
        Bg.io(() -> {
            List<Crop> cs = dao.getAllCropsPlain();
            Reminder r = editId != 0 ? dao.getReminder(editId) : null;
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (editId != 0 && r == null) {
                    finish();
                    return;
                }
                crops.clear();
                crops.addAll(cs);
                existing = r;

                List<String> labels = new ArrayList<>();
                labels.add(getString(R.string.reminder_no_crop));
                for (Crop c : cs) labels.add(c.name);

                int wantCrop = 0;
                if (r != null) {
                    etTitle.setText(r.title);
                    if (r.cropId != null) wantCrop = r.cropId;
                    dateMillis = Dates.normalize(r.dateTime);
                } else if (initialCropId != 0) {
                    wantCrop = initialCropId;
                }
                selectedCropIndex = 0;
                if (wantCrop != 0) {
                    for (int i = 0; i < cs.size(); i++) {
                        if (cs.get(i).id == wantCrop) selectedCropIndex = i + 1;
                    }
                }
                if (r != null) {
                    hour = Dates.hour(r.dateTime);
                    minute = Dates.minute(r.dateTime);
                }
                actCrop.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
                actCrop.setText(labels.get(selectedCropIndex), false);
                refreshDateTime();
            });
        });
    }

    private void save() {
        tilTitle.setError(null);
        String title = Fmt.clean(etTitle.getText().toString());
        if (title.isEmpty()) {
            tilTitle.setError(getString(R.string.reminder_title_required));
            etTitle.requestFocus();
            return;
        }

        Integer cropId = null;
        String cropName = "";
        if (selectedCropIndex > 0 && selectedCropIndex <= crops.size()) {
            Crop c = crops.get(selectedCropIndex - 1);
            cropId = c.id;
            cropName = c.name;
        }
        final long dateTime = Dates.combine(dateMillis, hour, minute);
        final boolean isUpdate = existing != null;
        final Reminder r = existing != null ? existing : new Reminder();
        r.cropId = cropId;
        r.title = title;
        r.dateTime = dateTime;
        final String fCropName = cropName;

        Bg.io(() -> {
            if (isUpdate) {
                ReminderScheduler.cancel(getApplicationContext(), r.id);
                dao.updateReminder(r);
            } else {
                r.id = (int) dao.insertReminder(r);
            }
            if (r.dateTime > System.currentTimeMillis()) {
                ReminderScheduler.schedule(getApplicationContext(), r, fCropName);
            }
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                toast(R.string.reminder_saved);
                finish();
            });
        });
    }
}
