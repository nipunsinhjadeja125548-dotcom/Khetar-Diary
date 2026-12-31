package com.khetardiary.app.ui;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Attendance;
import com.khetardiary.app.data.AttendanceItem;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Worker;
import com.khetardiary.app.data.WorkerSummary;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Labour module: workers list (with advances) and daily attendance marking. */
public class LabourActivity extends BaseActivity {

    public static final String EXTRA_TAB = "tab";
    public static final String EXTRA_CROP_ID = "cropId";

    private View tabWorkers, tabAttendance;
    private RecyclerView rvWorkers;
    private View emptyWorkers;
    private SimpleAdapter<WorkerSummary> workerAdapter;

    private MaterialAutoCompleteTextView actAttCrop;
    private EditText etAttDate;
    private TextView tvAttHint, tvMarkedTotal, tvNoMarked;
    private LinearLayout attendanceList, markedContainer;
    private MaterialButton btnSaveAttendance;

    private final List<Crop> crops = new ArrayList<>();
    private int selectedCropId = 0;
    private int initialCropId = 0;
    private long attDate = Dates.today();
    private final List<AttRow> attRows = new ArrayList<>();
    private int currentTab = 0;
    private boolean firstResume = true;

    private static class AttRow {
        int workerId;
        CheckBox cb;
        EditText etWage;
        Attendance existing;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_labour);
        setupToolbar();

        initialCropId = getIntent().getIntExtra(EXTRA_CROP_ID, 0);
        int initialTab = getIntent().getIntExtra(EXTRA_TAB, 0) != 0 ? 1 : 0;

        tabWorkers = findViewById(R.id.tabWorkers);
        tabAttendance = findViewById(R.id.tabAttendance);
        rvWorkers = findViewById(R.id.rvWorkers);
        emptyWorkers = findViewById(R.id.emptyWorkers);
        actAttCrop = findViewById(R.id.actAttCrop);
        etAttDate = findViewById(R.id.etAttDate);
        tvAttHint = findViewById(R.id.tvAttHint);
        tvMarkedTotal = findViewById(R.id.tvMarkedTotal);
        tvNoMarked = findViewById(R.id.tvNoMarked);
        attendanceList = findViewById(R.id.attendanceList);
        markedContainer = findViewById(R.id.markedContainer);
        btnSaveAttendance = findViewById(R.id.btnSaveAttendance);

        rvWorkers.setLayoutManager(new LinearLayoutManager(this));
        workerAdapter = new SimpleAdapter<>(R.layout.item_worker, this::bindWorker);
        rvWorkers.setAdapter(workerAdapter);

        findViewById(R.id.fabAddWorker).setOnClickListener(v -> showWorkerDialog(null));

        actAttCrop.setInputType(InputType.TYPE_NULL);
        actAttCrop.setOnItemClickListener((p, v, pos, id) -> {
            if (pos >= 0 && pos < crops.size()) {
                selectedCropId = crops.get(pos).id;
                loadAttendance();
            }
        });
        etAttDate.setText(Fmt.date(attDate));
        etAttDate.setOnClickListener(v -> Dates.pickDate(this, attDate, ms -> {
            attDate = Dates.normalize(ms);
            etAttDate.setText(Fmt.date(attDate));
            loadAttendance();
        }));
        btnSaveAttendance.setOnClickListener(v -> saveAttendance());

        TabLayout tabLayout = findViewById(R.id.tabLayout);
        tabLayout.addTab(tabLayout.newTab().setText(R.string.labour_tab_workers));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.labour_tab_attendance));
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        TabLayout.Tab t = tabLayout.getTabAt(initialTab);
        if (t != null) t.select();
        else showTab(0);
    }

    private void showTab(int pos) {
        currentTab = pos;
        tabWorkers.setVisibility(pos == 0 ? View.VISIBLE : View.GONE);
        tabAttendance.setVisibility(pos == 1 ? View.VISIBLE : View.GONE);
        if (pos == 1) loadAttendance();
        else loadWorkers();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (firstResume) {
            firstResume = false;
            return;
        }
        if (currentTab == 1) loadAttendance();
        else loadWorkers();
    }

    // ------------------------------------------------------------------ Workers tab

    private void loadWorkers() {
        Bg.io(() -> {
            List<WorkerSummary> list = dao.getWorkerSummaries();
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed() || currentTab != 0) return;
                workerAdapter.submit(list);
                emptyWorkers.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                rvWorkers.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
            });
        });
    }

    private void bindWorker(View v, WorkerSummary s, int position) {
        Worker w = s.worker;
        ((TextView) v.findViewById(R.id.tvAvatar)).setText(avatarLetter(w.name));
        ((TextView) v.findViewById(R.id.tvName)).setText(w.name);

        TextView phone = v.findViewById(R.id.tvPhone);
        if (Fmt.isBlank(w.phone)) {
            phone.setVisibility(View.GONE);
        } else {
            phone.setVisibility(View.VISIBLE);
            phone.setText(w.phone);
        }

        ((TextView) v.findViewById(R.id.tvSummary)).setText(
                getString(R.string.worker_summary, Fmt.money(s.totalWages), Fmt.money(s.totalAdvance)));

        TextView bal = v.findViewById(R.id.tvBalance);
        double b = s.balance();
        bal.setText(Fmt.signedMoney(b));
        int color;
        if (b > 0) color = ContextCompat.getColor(this, R.color.amountExpense);
        else if (b < 0) color = ContextCompat.getColor(this, R.color.amountIncome);
        else color = themeColor(com.google.android.material.R.attr.colorOnSurfaceVariant);
        bal.setTextColor(color);

        v.setOnClickListener(x -> {
            android.content.Intent i = new android.content.Intent(this, WorkerDetailActivity.class);
            i.putExtra(WorkerDetailActivity.EXTRA_WORKER_ID, w.id);
            startActivity(i);
        });
    }

    private void showWorkerDialog(Worker existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_worker, null);
        TextInputLayout tilName = view.findViewById(R.id.tilWorkerName);
        EditText etName = view.findViewById(R.id.etWorkerName);
        EditText etPhone = view.findViewById(R.id.etWorkerPhone);
        if (existing != null) {
            etName.setText(existing.name);
            etPhone.setText(existing.phone == null ? "" : existing.phone);
        }
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.worker_add : R.string.worker_edit)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = Fmt.clean(etName.getText().toString());
            if (name.isEmpty()) {
                tilName.setError(getString(R.string.worker_name_required));
                etName.requestFocus();
                return;
            }
            Worker w = existing != null ? existing : new Worker();
            w.name = name;
            w.phone = Fmt.clean(etPhone.getText().toString());
            Bg.io(() -> {
                if (w.id == 0) dao.insertWorker(w);
                else dao.updateWorker(w);
                Bg.ui(() -> {
                    dialog.dismiss();
                    if (isFinishing() || isDestroyed()) return;
                    if (currentTab == 1) loadAttendance();
                    else loadWorkers();
                });
            });
        }));
        dialog.show();
    }

    // ------------------------------------------------------------------ Attendance tab

    private static int findCropIndex(List<Crop> list, int id) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == id) return i;
        }
        return -1;
    }

    private void loadAttendance() {
        final long date = attDate;
        final int wantCrop = selectedCropId;
        final int fallbackCrop = initialCropId;
        Bg.io(() -> {
            List<Crop> cs = dao.getAllCropsPlain();
            int cropId = wantCrop;
            if (findCropIndex(cs, cropId) < 0) {
                if (fallbackCrop != 0 && findCropIndex(cs, fallbackCrop) >= 0) cropId = fallbackCrop;
                else cropId = cs.isEmpty() ? 0 : cs.get(0).id;
            }
            List<Worker> ws = dao.getAllWorkers();
            List<AttendanceItem> existing = cropId == 0
                    ? new ArrayList<>() : dao.getAttendanceItemsForDay(cropId, date);
            Map<Integer, Double> lastWages = new HashMap<>();
            for (Worker w : ws) {
                Double lw = dao.getLastWage(w.id);
                if (lw != null) lastWages.put(w.id, lw);
            }
            final int fCropId = cropId;
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed() || currentTab != 1) return;
                selectedCropId = fCropId;
                initialCropId = 0;
                crops.clear();
                crops.addAll(cs);
                bindAttendance(ws, existing, lastWages);
            });
        });
    }

    private void bindAttendance(List<Worker> ws, List<AttendanceItem> existing, Map<Integer, Double> lastWages) {
        List<String> labels = new ArrayList<>();
        int selIdx = -1;
        for (int i = 0; i < crops.size(); i++) {
            labels.add(crops.get(i).name);
            if (crops.get(i).id == selectedCropId) selIdx = i;
        }
        if (labels.isEmpty()) {
            actAttCrop.setAdapter(null);
            actAttCrop.setText("", false);
        } else {
            actAttCrop.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
            if (selIdx >= 0) actAttCrop.setText(labels.get(selIdx), false);
        }
        etAttDate.setText(Fmt.date(attDate));

        attendanceList.removeAllViews();
        attRows.clear();

        Map<Integer, Attendance> exByWorker = new HashMap<>();
        for (AttendanceItem it : existing) exByWorker.put(it.attendance.workerId, it.attendance);

        boolean canSave;
        if (crops.isEmpty()) {
            tvAttHint.setText(R.string.attendance_no_crops);
            canSave = false;
        } else if (ws.isEmpty()) {
            tvAttHint.setText(R.string.attendance_no_workers);
            canSave = false;
        } else {
            tvAttHint.setText(R.string.attendance_hint);
            canSave = true;
        }
        btnSaveAttendance.setEnabled(canSave);
        btnSaveAttendance.setAlpha(canSave ? 1f : 0.5f);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (Worker w : ws) {
            View row = inflater.inflate(R.layout.item_attendance_mark, attendanceList, false);
            TextView name = row.findViewById(R.id.tvWorkerName);
            name.setText(w.name);
            CheckBox cb = row.findViewById(R.id.cbPresent);
            EditText et = row.findViewById(R.id.etWage);

            AttRow ar = new AttRow();
            ar.workerId = w.id;
            ar.cb = cb;
            ar.etWage = et;
            Attendance ex = exByWorker.get(w.id);
            ar.existing = ex;
            if (ex != null) {
                cb.setChecked(true);
                et.setText(Fmt.num(ex.wage));
            } else {
                Double lw = lastWages.get(w.id);
                if (lw != null && lw > 0) et.setText(Fmt.num(lw));
            }
            attRows.add(ar);
            attendanceList.addView(row);
        }

        bindMarked(existing);
    }

    private void bindMarked(List<AttendanceItem> existing) {
        markedContainer.removeAllViews();
        if (existing.isEmpty()) {
            tvNoMarked.setVisibility(View.VISIBLE);
            tvNoMarked.setText(crops.isEmpty() ? R.string.attendance_no_crops : R.string.attendance_none_marked);
            tvMarkedTotal.setVisibility(View.GONE);
            return;
        }
        tvNoMarked.setVisibility(View.GONE);
        double total = 0;
        LayoutInflater inflater = LayoutInflater.from(this);
        for (AttendanceItem it : existing) {
            total += it.attendance.wage;
            View row = inflater.inflate(R.layout.item_marked, markedContainer, false);
            ((TextView) row.findViewById(R.id.tvMarkedWorker)).setText(it.workerName);
            ((TextView) row.findViewById(R.id.tvMarkedCrop)).setText(it.cropName);
            ((TextView) row.findViewById(R.id.tvMarkedWage)).setText("-" + Fmt.money(it.attendance.wage));
            row.findViewById(R.id.btnDeleteMarked).setOnClickListener(x ->
                    confirm(R.string.attendance_delete_title, R.string.cannot_undo, () ->
                            Bg.io(() -> {
                                Attendance a = dao.getAttendance(it.attendance.id);
                                if (a != null) dao.deleteAttendance(a);
                                Bg.ui(() -> {
                                    if (isFinishing() || isDestroyed()) return;
                                    toast(R.string.deleted);
                                    loadAttendance();
                                });
                            })));
            markedContainer.addView(row);
        }
        tvMarkedTotal.setVisibility(View.VISIBLE);
        tvMarkedTotal.setText(getString(R.string.attendance_day_total, Fmt.money(total)));
    }

    private void saveAttendance() {
        if (crops.isEmpty() || selectedCropId == 0) {
            toast(R.string.attendance_no_crops);
            return;
        }
        if (attRows.isEmpty()) {
            toast(R.string.attendance_no_workers);
            return;
        }
        final int cropId = selectedCropId;
        final long date = attDate;
        final List<Attendance> toUpsert = new ArrayList<>();
        final List<Attendance> toDelete = new ArrayList<>();

        for (AttRow r : attRows) {
            if (r.cb.isChecked()) {
                double wage = parseNumber(r.etWage);
                if (Double.isNaN(wage) || wage < 0) {
                    toast(R.string.error_invalid_amount);
                    r.etWage.requestFocus();
                    return;
                }
                Attendance a = r.existing != null ? r.existing : new Attendance();
                a.workerId = r.workerId;
                a.cropId = cropId;
                a.date = date;
                a.wage = wage;
                if (a.id == 0) {
                    if (a.wage > 0) toUpsert.add(a);
                } else {
                    toUpsert.add(a);
                }
            } else if (r.existing != null) {
                toDelete.add(r.existing);
            }
        }

        Bg.io(() -> {
            for (Attendance a : toDelete) dao.deleteAttendance(a);
            for (Attendance a : toUpsert) {
                if (a.id == 0) dao.insertAttendance(a);
                else dao.updateAttendance(a);
            }
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                toast(R.string.attendance_saved);
                loadAttendance();
            });
        });
    }
}
