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
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Insurance;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Crop insurance policies and government subsidy records. */
public class InsuranceActivity extends BaseActivity {

    private List<Insurance> items = new ArrayList<>();
    private final List<Crop> crops = new ArrayList<>();
    private final Map<Integer, String> cropNames = new HashMap<>();
    private SimpleAdapter<Insurance> adapter;
    private RecyclerView rvList;
    private View emptyView;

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

        findViewById(R.id.fab).setOnClickListener(v -> showDialog(null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            List<Insurance> list = dao.getAllInsurances();
            List<Crop> cropList = dao.getAllCropsPlain();
            Map<Integer, String> names = new HashMap<>();
            for (Crop c : cropList) names.put(c.id, c.name);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                items = list;
                crops.clear();
                crops.addAll(cropList);
                cropNames.clear();
                cropNames.putAll(names);
                adapter.submit(list);
                emptyView.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                rvList.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
                ((TextView) findViewById(R.id.tvEmpty)).setText(R.string.ins_empty);
            });
        });
    }

    private void bindRow(View v, Insurance item, int position) {
        boolean insurance = !"subsidy".equals(item.kind);
        boolean done = "done".equals(item.status);
        ((TextView) v.findViewById(R.id.tvTitle)).setText(item.title);

        List<String> parts = new ArrayList<>();
        parts.add(getString(insurance ? R.string.ins_kind_insurance : R.string.ins_kind_subsidy));
        if (item.cropId > 0 && cropNames.containsKey(item.cropId)) parts.add(cropNames.get(item.cropId));
        if (!Fmt.isBlank(item.refNo)) parts.add(item.refNo.trim());
        parts.add(Fmt.date(item.date));
        ((TextView) v.findViewById(R.id.tvSubtitle)).setText(android.text.TextUtils.join(" • ", parts));

        TextView tvValue = v.findViewById(R.id.tvValue);
        tvValue.setVisibility(View.VISIBLE);
        tvValue.setText(Fmt.money(item.amount));
        tvValue.setTextColor(ContextCompat.getColor(this, insurance ? R.color.amountExpense : R.color.amountIncome));

        TextView tvStatus = v.findViewById(R.id.tvStatus);
        tvStatus.setVisibility(View.VISIBLE);
        if (done) {
            tvStatus.setText(R.string.ins_status_done);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.amountIncome));
        } else {
            tvStatus.setText(R.string.ins_status_pending);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.statusUnpaid));
        }

        View btnAction = v.findViewById(R.id.btnAction);
        btnAction.setVisibility(View.VISIBLE);
        btnAction.setOnClickListener(x -> confirm(R.string.confirm_delete, R.string.cannot_undo, () ->
                Bg.io(() -> {
                    Insurance db = dao.getInsurance(item.id);
                    if (db != null) dao.deleteInsurance(db);
                    Bg.ui(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        toast(R.string.deleted);
                        load();
                    });
                })));
        v.setOnClickListener(x -> showDialog(item));
    }

    private void showDialog(Insurance existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_insurance, null);
        TextInputLayout tilTitle = view.findViewById(R.id.tilInsTitle);
        TextInputLayout tilAmount = view.findViewById(R.id.tilInsAmount);
        MaterialAutoCompleteTextView actKind = view.findViewById(R.id.actInsKind);
        MaterialAutoCompleteTextView actCrop = view.findViewById(R.id.actInsCrop);
        MaterialAutoCompleteTextView actStatus = view.findViewById(R.id.actInsStatus);
        EditText etTitle = view.findViewById(R.id.etInsTitle);
        EditText etRef = view.findViewById(R.id.etInsRef);
        EditText etAmount = view.findViewById(R.id.etInsAmount);
        EditText etDate = view.findViewById(R.id.etInsDate);
        EditText etNote = view.findViewById(R.id.etInsNote);

        String[] kindLabels = {getString(R.string.ins_kind_insurance), getString(R.string.ins_kind_subsidy)};
        actKind.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, kindLabels));
        final int[] kindIndex = {0};
        actKind.setText(kindLabels[0], false);
        actKind.setOnItemClickListener((p, v, pos, id) -> kindIndex[0] = pos);

        List<String> cropLabels = new ArrayList<>();
        cropLabels.add(getString(R.string.ins_none_crop));
        for (Crop c : crops) cropLabels.add(c.name);
        actCrop.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, cropLabels));
        final int[] cropIndex = {0};
        actCrop.setText(cropLabels.get(0), false);
        actCrop.setOnItemClickListener((p, v, pos, id) -> cropIndex[0] = pos);

        String[] statusLabels = {getString(R.string.ins_status_pending), getString(R.string.ins_status_done)};
        actStatus.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, statusLabels));
        final int[] statusIndex = {0};
        actStatus.setText(statusLabels[0], false);
        actStatus.setOnItemClickListener((p, v, pos, id) -> statusIndex[0] = pos);

        final long[] insDate = {Dates.today()};
        if (existing != null) {
            kindIndex[0] = "subsidy".equals(existing.kind) ? 1 : 0;
            actKind.setText(kindLabels[kindIndex[0]], false);
            if (existing.cropId > 0) {
                for (int i = 0; i < crops.size(); i++) {
                    if (crops.get(i).id == existing.cropId) {
                        cropIndex[0] = i + 1;
                        break;
                    }
                }
            }
            actCrop.setText(cropLabels.get(cropIndex[0]), false);
            statusIndex[0] = "done".equals(existing.status) ? 1 : 0;
            actStatus.setText(statusLabels[statusIndex[0]], false);
            etTitle.setText(existing.title);
            etRef.setText(existing.refNo == null ? "" : existing.refNo);
            etAmount.setText(Fmt.num(existing.amount));
            if (existing.date > 0) insDate[0] = existing.date;
            etNote.setText(existing.note == null ? "" : existing.note);
        }
        etDate.setText(Fmt.date(insDate[0]));
        etDate.setOnClickListener(v -> Dates.pickDate(this, insDate[0], ms -> {
            insDate[0] = Dates.normalize(ms);
            etDate.setText(Fmt.date(insDate[0]));
        }));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.ins_add : R.string.ins_edit)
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
            double amount = parseNumber(etAmount);
            if (Double.isNaN(amount) || amount < 0) {
                tilAmount.setError(getString(R.string.error_invalid_amount));
                etAmount.requestFocus();
                return;
            }
            Insurance item = existing != null ? existing : new Insurance();
            item.kind = kindIndex[0] == 0 ? "insurance" : "subsidy";
            item.cropId = cropIndex[0] == 0 ? 0 : crops.get(cropIndex[0] - 1).id;
            item.title = title;
            item.refNo = Fmt.clean(etRef.getText().toString());
            item.amount = amount;
            item.date = insDate[0];
            item.status = statusIndex[0] == 1 ? "done" : "pending";
            item.note = Fmt.clean(etNote.getText().toString());
            Bg.io(() -> {
                if (item.id == 0) dao.insertInsurance(item);
                else dao.updateInsurance(item);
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
