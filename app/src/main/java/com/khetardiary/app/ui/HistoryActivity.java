package com.khetardiary.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Advance;
import com.khetardiary.app.data.Attendance;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Expense;
import com.khetardiary.app.data.Income;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.HistoryBuilder;
import com.khetardiary.app.util.HistoryRow;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.ArrayList;
import java.util.List;

/** Unified, filterable feed of every expense, sale, attendance mark and advance. */
public class HistoryActivity extends BaseActivity {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_EXPENSE = 1;
    private static final int FILTER_INCOME = 2;
    private static final int FILTER_LABOUR = 3;

    private ChipGroup chipGroup;
    private MaterialAutoCompleteTextView actHistoryCrop;
    private SimpleAdapter<HistoryRow> adapter;
    private RecyclerView rvHistory;
    private View emptyView;
    private TextView tvEmpty;

    private int filter = FILTER_ALL;
    private int selectedCropId = 0;
    private final List<Crop> crops = new ArrayList<>();
    private List<HistoryRow> allRows = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);
        setupToolbar();

        chipGroup = findViewById(R.id.chipGroup);
        actHistoryCrop = findViewById(R.id.actHistoryCrop);
        rvHistory = findViewById(R.id.rvHistory);
        emptyView = findViewById(R.id.emptyView);
        tvEmpty = findViewById(R.id.tvEmpty);

        buildChips();

        actHistoryCrop.setInputType(InputType.TYPE_NULL);
        actHistoryCrop.setOnItemClickListener((p, v, pos, id) -> {
            if (pos == 0) {
                selectedCropId = 0;
            } else {
                int index = pos - 1;
                selectedCropId = (index >= 0 && index < crops.size()) ? crops.get(index).id : 0;
            }
            load();
        });

        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter<>(R.layout.item_history, (v, row, pos) -> {
            HistoryBuilder.bind(v, row, x -> askDelete(row));
            v.setOnClickListener(x -> openRow(row));
        });
        rvHistory.setAdapter(adapter);
    }

    private void buildChips() {
        String[] labels = {
                getString(R.string.history_all),
                getString(R.string.history_expenses),
                getString(R.string.history_income),
                getString(R.string.history_labour)
        };
        int[] values = {FILTER_ALL, FILTER_EXPENSE, FILTER_INCOME, FILTER_LABOUR};
        for (int i = 0; i < labels.length; i++) {
            Chip chip = new Chip(this);
            chip.setId(View.generateViewId());
            chip.setText(labels[i]);
            chip.setCheckable(true);
            chip.setChecked(i == 0);
            chip.setTag(values[i]);
            final int f = values[i];
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked && filter != f) {
                    filter = f;
                    applyFilter();
                }
            });
            chipGroup.addView(chip);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            List<Crop> cs = dao.getAllCropsPlain();
            List<HistoryRow> rows = HistoryBuilder.load(this, dao);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                crops.clear();
                crops.addAll(cs);

                // Keep the selected crop valid after edits/deletes.
                boolean found = selectedCropId == 0;
                for (Crop c : cs) {
                    if (c.id == selectedCropId) found = true;
                }
                if (!found) selectedCropId = 0;

                List<String> labels = new ArrayList<>();
                labels.add(getString(R.string.history_all_crops));
                int selIdx = 0;
                for (int i = 0; i < cs.size(); i++) {
                    labels.add(cs.get(i).name);
                    if (cs.get(i).id == selectedCropId) selIdx = i + 1;
                }
                actHistoryCrop.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
                actHistoryCrop.setText(labels.get(selIdx), false);

                allRows = rows;
                applyFilter();
            });
        });
    }

    private boolean matches(HistoryRow r) {
        if (selectedCropId != 0 && r.cropId != selectedCropId) return false;
        switch (filter) {
            case FILTER_EXPENSE:
                return r.kind == HistoryRow.KIND_EXPENSE;
            case FILTER_INCOME:
                return r.kind == HistoryRow.KIND_INCOME;
            case FILTER_LABOUR:
                return r.kind == HistoryRow.KIND_ATTENDANCE || r.kind == HistoryRow.KIND_ADVANCE;
            case FILTER_ALL:
            default:
                return true;
        }
    }

    private void applyFilter() {
        List<HistoryRow> rows = new ArrayList<>();
        for (HistoryRow r : allRows) {
            if (matches(r)) rows.add(r);
        }
        adapter.submit(rows);
        boolean empty = rows.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvHistory.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setText(R.string.history_empty);
    }

    private void openRow(HistoryRow r) {
        switch (r.kind) {
            case HistoryRow.KIND_EXPENSE: {
                Intent i = new Intent(this, TransactionEditActivity.class);
                i.putExtra(TransactionEditActivity.EXTRA_MODE, TransactionListActivity.MODE_EXPENSE);
                i.putExtra(TransactionEditActivity.EXTRA_ID, r.refId);
                startActivity(i);
                break;
            }
            case HistoryRow.KIND_INCOME: {
                Intent i = new Intent(this, TransactionEditActivity.class);
                i.putExtra(TransactionEditActivity.EXTRA_MODE, TransactionListActivity.MODE_INCOME);
                i.putExtra(TransactionEditActivity.EXTRA_ID, r.refId);
                startActivity(i);
                break;
            }
            case HistoryRow.KIND_ATTENDANCE:
            case HistoryRow.KIND_ADVANCE: {
                Intent i = new Intent(this, WorkerDetailActivity.class);
                i.putExtra(WorkerDetailActivity.EXTRA_WORKER_ID, r.workerId);
                startActivity(i);
                break;
            }
            default:
                break;
        }
    }

    private void askDelete(HistoryRow row) {
        confirm(R.string.history_delete_title, R.string.history_delete_msg, () ->
                Bg.io(() -> {
                    switch (row.kind) {
                        case HistoryRow.KIND_EXPENSE: {
                            Expense e = dao.getExpense(row.refId);
                            if (e != null) dao.deleteExpense(e);
                            break;
                        }
                        case HistoryRow.KIND_INCOME: {
                            Income inc = dao.getIncome(row.refId);
                            if (inc != null) dao.deleteIncome(inc);
                            break;
                        }
                        case HistoryRow.KIND_ATTENDANCE: {
                            Attendance a = dao.getAttendance(row.refId);
                            if (a != null) dao.deleteAttendance(a);
                            break;
                        }
                        case HistoryRow.KIND_ADVANCE: {
                            Advance a = dao.getAdvance(row.refId);
                            if (a != null) dao.deleteAdvance(a);
                            break;
                        }
                        default:
                            break;
                    }
                    Bg.ui(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        toast(R.string.deleted);
                        load();
                    });
                }));
    }
}
