package com.khetardiary.app.ui;

import android.content.Intent;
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
import com.khetardiary.app.data.Farm;
import com.khetardiary.app.data.Lease;
import com.khetardiary.app.data.LeasePayment;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Finance;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Land lease / rent tracker with rent payments. */
public class LeaseListActivity extends BaseActivity {

    public static final String EXTRA_EDIT_LEASE = "editLease";
    private int editLeaseId;
    private boolean editShown;

    private static class Row {
        Lease lease;
        double paid;
    }

    private final List<Farm> farms = new ArrayList<>();
    private SimpleAdapter<Row> adapter;
    private RecyclerView rvList;
    private View emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_module_list);
        setupToolbar();
        editLeaseId = getIntent().getIntExtra(EXTRA_EDIT_LEASE, 0);

        rvList = findViewById(R.id.rvList);
        emptyView = findViewById(R.id.emptyView);
        rvList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter<>(R.layout.item_generic, this::bindRow);
        rvList.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> showLeaseDialog(null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            List<Lease> leases = dao.getAllLeases();
            Map<Integer, Double> paid = new HashMap<>();
            for (LeasePayment p : dao.getAllLeasePayments()) {
                Double old = paid.get(p.leaseId);
                paid.put(p.leaseId, (old == null ? 0 : old) + p.amount);
            }
            List<Row> rows = new ArrayList<>();
            for (Lease l : leases) {
                Row r = new Row();
                r.lease = l;
                Double p = paid.get(l.id);
                r.paid = p == null ? 0 : p;
                rows.add(r);
            }
            List<Farm> farmList = dao.getAllFarms();
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                farms.clear();
                farms.addAll(farmList);
                adapter.submit(rows);
                emptyView.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                rvList.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
                ((TextView) findViewById(R.id.tvEmpty)).setText(R.string.lease_empty);
                if (editLeaseId > 0 && !editShown) {
                    editShown = true;
                    for (Row r : rows) {
                        if (r.lease.id == editLeaseId) {
                            showLeaseDialog(r.lease);
                            break;
                        }
                    }
                }
            });
        });
    }

    private void bindRow(View v, Row row, int position) {
        Lease l = row.lease;
        ((TextView) v.findViewById(R.id.tvTitle)).setText(l.lessor);
        List<String> parts = new ArrayList<>();
        if (l.area > 0) parts.add(Fmt.num(l.area) + " " + Fmt.unit(this, l.unit));
        if (l.startDate > 0) parts.add(Fmt.date(l.startDate));
        if (l.endDate > 0) parts.add(getString(R.string.lease_until, Fmt.date(l.endDate)));
        ((TextView) v.findViewById(R.id.tvSubtitle)).setText(android.text.TextUtils.join(" • ", parts));

        double remaining = Math.max(0, l.rentAmount - row.paid);
        TextView tvValue = v.findViewById(R.id.tvValue);
        tvValue.setVisibility(View.VISIBLE);
        tvValue.setText(Fmt.money(remaining));
        tvValue.setTextColor(ContextCompat.getColor(this,
                remaining > 0.004 ? R.color.amountExpense : R.color.amountIncome));

        TextView tvStatus = v.findViewById(R.id.tvStatus);
        tvStatus.setVisibility(View.VISIBLE);
        if (remaining > 0.004) {
            tvStatus.setText(R.string.lease_remaining);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.amountExpense));
        } else {
            tvStatus.setText(R.string.lease_paid);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.amountIncome));
        }

        View btnAction = v.findViewById(R.id.btnAction);
        btnAction.setVisibility(View.VISIBLE);
        btnAction.setOnClickListener(x -> confirm(R.string.confirm_delete, R.string.lease_delete_msg, () ->
                Bg.io(() -> {
                    for (LeasePayment p : dao.getLeasePayments(l.id)) dao.deleteLeasePayment(p);
                    Lease db = dao.getLease(l.id);
                    if (db != null) dao.deleteLease(db);
                    Bg.ui(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        toast(R.string.deleted);
                        load();
                    });
                })));
        v.setOnClickListener(x -> {
            Intent i = new Intent(this, LeaseDetailActivity.class);
            i.putExtra(LeaseDetailActivity.EXTRA_LEASE_ID, l.id);
            startActivity(i);
        });
        v.setOnLongClickListener(x -> {
            showLeaseDialog(l);
            return true;
        });
    }

    private void showLeaseDialog(Lease existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_lease, null);
        TextInputLayout tilLessor = view.findViewById(R.id.tilLeaseLessor);
        TextInputLayout tilArea = view.findViewById(R.id.tilLeaseArea);
        TextInputLayout tilRent = view.findViewById(R.id.tilLeaseRent);
        MaterialAutoCompleteTextView actFarm = view.findViewById(R.id.actLeaseFarm);
        MaterialAutoCompleteTextView actUnit = view.findViewById(R.id.actLeaseUnit);
        EditText etLessor = view.findViewById(R.id.etLeaseLessor);
        EditText etArea = view.findViewById(R.id.etLeaseArea);
        EditText etStart = view.findViewById(R.id.etLeaseStart);
        EditText etEnd = view.findViewById(R.id.etLeaseEnd);
        EditText etRent = view.findViewById(R.id.etLeaseRent);
        EditText etNote = view.findViewById(R.id.etLeaseNote);

        List<String> farmLabels = new ArrayList<>();
        farmLabels.add(getString(R.string.lease_no_farm));
        for (Farm f : farms) farmLabels.add(f.name);
        actFarm.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, farmLabels));
        final int[] farmIndex = {0};
        actFarm.setText(farmLabels.get(0), false);
        actFarm.setOnItemClickListener((p, v, pos, id) -> farmIndex[0] = pos);

        String[] unitKeys = Fmt.unitKeys();
        String[] unitLabels = new String[unitKeys.length];
        for (int i = 0; i < unitKeys.length; i++) unitLabels[i] = Fmt.unit(this, unitKeys[i]);
        actUnit.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, unitLabels));
        final int[] unitIndex = {0};
        actUnit.setText(unitLabels[0], false);
        actUnit.setOnItemClickListener((p, v, pos, id) -> unitIndex[0] = pos);

        final long[] startDate = {Dates.today()};
        final long[] endDate = {0};
        if (existing != null) {
            etLessor.setText(existing.lessor);
            if (existing.farmId > 0) {
                for (int i = 0; i < farms.size(); i++) {
                    if (farms.get(i).id == existing.farmId) {
                        farmIndex[0] = i + 1;
                        break;
                    }
                }
            }
            actFarm.setText(farmLabels.get(farmIndex[0]), false);
            for (int i = 0; i < unitKeys.length; i++) {
                if (unitKeys[i].equals(existing.unit)) unitIndex[0] = i;
            }
            actUnit.setText(unitLabels[unitIndex[0]], false);
            if (existing.area > 0) etArea.setText(Fmt.num(existing.area));
            if (existing.startDate > 0) startDate[0] = existing.startDate;
            endDate[0] = existing.endDate;
            etRent.setText(Fmt.num(existing.rentAmount));
            etNote.setText(existing.note == null ? "" : existing.note);
        }
        etStart.setText(Fmt.date(startDate[0]));
        etStart.setOnClickListener(v -> Dates.pickDate(this, startDate[0], ms -> {
            startDate[0] = Dates.normalize(ms);
            etStart.setText(Fmt.date(startDate[0]));
        }));
        etEnd.setText(endDate[0] > 0 ? Fmt.date(endDate[0]) : getString(R.string.optional));
        etEnd.setOnClickListener(v -> Dates.pickDate(this, endDate[0] > 0 ? endDate[0] : startDate[0], ms -> {
            endDate[0] = Dates.normalize(ms);
            etEnd.setText(Fmt.date(endDate[0]));
        }));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.lease_add : R.string.lease_edit)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String lessor = Fmt.clean(etLessor.getText().toString());
            if (lessor.isEmpty()) {
                tilLessor.setError(getString(R.string.error_enter_name));
                etLessor.requestFocus();
                return;
            }
            String areaText = Fmt.clean(etArea.getText().toString());
            double area = areaText.isEmpty() ? 0 : parseNumber(etArea);
            if (Double.isNaN(area) || area < 0) {
                tilArea.setError(getString(R.string.error_invalid_number));
                etArea.requestFocus();
                return;
            }
            String rentText = Fmt.clean(etRent.getText().toString());
            double rent = rentText.isEmpty() ? 0 : parseNumber(etRent);
            if (Double.isNaN(rent) || rent < 0) {
                tilRent.setError(getString(R.string.error_invalid_amount));
                etRent.requestFocus();
                return;
            }
            if (endDate[0] > 0 && endDate[0] < startDate[0]) {
                toast(R.string.error_generic);
                return;
            }
            Lease l = existing != null ? existing : new Lease();
            l.lessor = lessor;
            l.farmId = farmIndex[0] == 0 ? 0 : farms.get(farmIndex[0] - 1).id;
            l.area = area;
            l.unit = unitKeys[unitIndex[0]];
            l.startDate = startDate[0];
            l.endDate = endDate[0];
            l.rentAmount = rent;
            l.note = Fmt.clean(etNote.getText().toString());
            Bg.io(() -> {
                if (l.id == 0) dao.insertLease(l);
                else dao.updateLease(l);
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
