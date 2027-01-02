package com.khetardiary.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.CalendarTask;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Crop calendar: irrigation & task schedule with auto-generated tasks. */
public class CalendarActivity extends BaseActivity {

    private static class Row {
        CalendarTask task;
        String cropName;
    }

    private SimpleAdapter<Row> adapter;
    private RecyclerView rvList;
    private View emptyView;
    private final List<Crop> crops = new ArrayList<>();
    private final Map<Integer, String> cropNames = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_module_list);
        setupToolbar();

        rvList = findViewById(R.id.rvList);
        emptyView = findViewById(R.id.emptyView);
        rvList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter<>(R.layout.item_generic, this::bindRow);
        rvList.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> {
            if (crops.isEmpty()) {
                toast(R.string.calendar_empty);
                return;
            }
            showTaskDialog(null);
        });
        TextView summary = findViewById(R.id.tvSummary);
        summary.setText(R.string.calendar_sub);
        summary.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            List<CalendarTask> tasks = dao.getAllCalendarTasks();
            List<Crop> cropList = dao.getAllCropsPlain();
            Map<Integer, String> names = new HashMap<>();
            for (Crop c : cropList) names.put(c.id, c.name);
            List<Row> rows = new ArrayList<>();
            for (CalendarTask t : tasks) {
                Row r = new Row();
                r.task = t;
                r.cropName = names.get(t.cropId);
                rows.add(r);
            }
            List<Crop> cropsCopy = new ArrayList<>(cropList);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                crops.clear();
                crops.addAll(cropsCopy);
                cropNames.clear();
                cropNames.putAll(names);
                adapter.submit(rows);
                emptyView.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                rvList.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
                ((TextView) findViewById(R.id.tvEmpty)).setText(R.string.calendar_empty);
            });
        });
    }

    private void bindRow(View v, Row row, int position) {
        CalendarTask t = row.task;
        ((TextView) v.findViewById(R.id.tvTitle)).setText(t.title);
        String crop = row.cropName == null ? getString(R.string.calendar_general) : row.cropName;
        ((TextView) v.findViewById(R.id.tvSubtitle)).setText(crop + " • " + Fmt.date(t.date));
        TextView tvValue = v.findViewById(R.id.tvValue);
        tvValue.setVisibility(View.GONE);

        TextView tvStatus = v.findViewById(R.id.tvStatus);
        tvStatus.setVisibility(View.VISIBLE);
        long today = Dates.today();
        if (t.done != 0) {
            tvStatus.setText(R.string.calendar_done);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.amountIncome));
        } else if (t.date < today) {
            tvStatus.setText(R.string.calendar_overdue);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.amountExpense));
        } else if (t.date == today) {
            tvStatus.setText(R.string.calendar_today);
            tvStatus.setTextColor(themeColor(androidx.appcompat.R.attr.colorPrimary));
        } else {
            tvStatus.setText(R.string.calendar_pending);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.statusUnpaid));
        }

        View btnAction = v.findViewById(R.id.btnAction);
        btnAction.setVisibility(View.VISIBLE);
        btnAction.setOnClickListener(x -> confirm(R.string.confirm_delete, R.string.cannot_undo, () ->
                Bg.io(() -> {
                    CalendarTask db = dao.getCalendarTask(t.id);
                    if (db != null) dao.deleteCalendarTask(db);
                    Bg.ui(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        toast(R.string.deleted);
                        load();
                    });
                })));
        v.setOnClickListener(x -> toggleDone(t));
        v.setOnLongClickListener(x -> {
            showTaskDialog(t);
            return true;
        });
    }

    private void toggleDone(CalendarTask t) {
        Bg.io(() -> {
            CalendarTask db = dao.getCalendarTask(t.id);
            if (db == null) return;
            db.done = db.done != 0 ? 0 : 1;
            dao.updateCalendarTask(db);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                load();
            });
        });
    }

    private void showTaskDialog(CalendarTask existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_calendar_task, null);
        TextInputLayout tilTitle = view.findViewById(R.id.tilTaskTitle);
        MaterialAutoCompleteTextView actCrop = view.findViewById(R.id.actTaskCrop);
        EditText etTitle = view.findViewById(R.id.etTaskTitle);
        EditText etDate = view.findViewById(R.id.etTaskDate);

        List<String> labels = new ArrayList<>();
        labels.add(getString(R.string.calendar_general));
        for (Crop c : crops) labels.add(c.name);
        actCrop.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
        final int[] cropIndex = {0};
        actCrop.setText(labels.get(0), false);
        actCrop.setOnItemClickListener((p, v, pos, id) -> cropIndex[0] = pos);

        final long[] taskDate = {Dates.today()};
        if (existing != null) {
            if (existing.cropId == 0) {
                cropIndex[0] = 0;
            } else {
                for (int i = 0; i < crops.size(); i++) {
                    if (crops.get(i).id == existing.cropId) {
                        cropIndex[0] = i + 1;
                        break;
                    }
                }
            }
            actCrop.setText(labels.get(cropIndex[0]), false);
            etTitle.setText(existing.title);
            if (existing.date > 0) taskDate[0] = existing.date;
        }
        etDate.setText(Fmt.date(taskDate[0]));
        etDate.setOnClickListener(v -> Dates.pickDate(this, taskDate[0], ms -> {
            taskDate[0] = Dates.normalize(ms);
            etDate.setText(Fmt.date(taskDate[0]));
        }));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.calendar_add : R.string.calendar_edit)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = Fmt.clean(etTitle.getText().toString());
            if (title.isEmpty()) {
                tilTitle.setError(getString(R.string.error_enter_name));
                etTitle.requestFocus();
                return;
            }
            CalendarTask t = existing != null ? existing : new CalendarTask();
            t.cropId = cropIndex[0] == 0 ? 0 : crops.get(cropIndex[0] - 1).id;
            t.title = title;
            t.date = taskDate[0];
            if (existing == null) {
                t.done = 0;
                t.auto = 0;
            }
            Bg.io(() -> {
                if (t.id == 0) dao.insertCalendarTask(t);
                else dao.updateCalendarTask(t);
                Bg.ui(() -> {
                    dialog.dismiss();
                    if (isFinishing() || isDestroyed()) return;
                    toast(R.string.saved);
                    load();
                });
            });
        }));
        dialog.show();
    }
}
