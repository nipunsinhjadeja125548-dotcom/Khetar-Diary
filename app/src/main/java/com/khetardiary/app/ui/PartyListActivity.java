package com.khetardiary.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Party;
import com.khetardiary.app.data.PartyEntry;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Party ledger: buyers, traders and suppliers with receivable / payable balance. */
public class PartyListActivity extends BaseActivity {

    private static class Row {
        Party party;
        double balance;
    }

    private SimpleAdapter<Row> adapter;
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

        findViewById(R.id.fab).setOnClickListener(v -> showPartyDialog(null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            List<Party> parties = dao.getAllParties();
            Map<Integer, Double> balances = new HashMap<>();
            for (PartyEntry e : dao.getAllPartyEntries()) {
                Double cur = balances.get(e.partyId);
                double v = cur == null ? 0 : cur;
                v += "udhar".equals(e.type) ? e.amount : -e.amount;
                balances.put(e.partyId, v);
            }
            List<Row> rows = new ArrayList<>();
            double totalRec = 0, totalPay = 0;
            for (Party p : parties) {
                Row r = new Row();
                r.party = p;
                Double b = balances.get(p.id);
                r.balance = b == null ? 0 : b;
                if (r.balance > 0) totalRec += r.balance;
                else if (r.balance < 0) totalPay += -r.balance;
                rows.add(r);
            }
            final double fRec = totalRec, fPay = totalPay;
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.submit(rows);
                emptyView.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                rvList.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
                ((TextView) findViewById(R.id.tvEmpty)).setText(R.string.ledger_empty);
                TextView summary = findViewById(R.id.tvSummary);
                if (rows.isEmpty()) {
                    summary.setVisibility(View.GONE);
                } else {
                    summary.setVisibility(View.VISIBLE);
                    summary.setText(getString(R.string.ledger_total_receivable, Fmt.money(fRec))
                            + " • " + getString(R.string.ledger_total_payable, Fmt.money(fPay)));
                }
            });
        });
    }

    private void bindRow(View v, Row row, int position) {
        Party p = row.party;
        ((TextView) v.findViewById(R.id.tvTitle)).setText(p.name);
        List<String> parts = new ArrayList<>();
        if (!Fmt.isBlank(p.phone)) parts.add(p.phone.trim());
        if (!Fmt.isBlank(p.note)) parts.add(p.note.trim());
        TextView tvSub = v.findViewById(R.id.tvSubtitle);
        tvSub.setText(parts.isEmpty() ? "" : android.text.TextUtils.join(" • ", parts));

        TextView tvStatus = v.findViewById(R.id.tvStatus);
        TextView tvValue = v.findViewById(R.id.tvValue);
        if (row.balance > 0.004) {
            tvStatus.setText(R.string.ledger_receivable);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.amountExpense));
            tvValue.setText(Fmt.money(row.balance));
            tvValue.setTextColor(ContextCompat.getColor(this, R.color.amountExpense));
        } else if (row.balance < -0.004) {
            tvStatus.setText(R.string.ledger_payable);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.amountIncome));
            tvValue.setText(Fmt.money(-row.balance));
            tvValue.setTextColor(ContextCompat.getColor(this, R.color.amountIncome));
        } else {
            tvStatus.setText(R.string.ledger_settled);
            tvStatus.setTextColor(themeColor(com.google.android.material.R.attr.colorOnSurfaceVariant));
            tvValue.setText(Fmt.money(0));
            tvValue.setTextColor(themeColor(com.google.android.material.R.attr.colorOnSurface));
        }
        tvStatus.setVisibility(View.VISIBLE);
        tvValue.setVisibility(View.VISIBLE);

        View btnAction = v.findViewById(R.id.btnAction);
        btnAction.setVisibility(View.VISIBLE);
        btnAction.setContentDescription(getString(R.string.delete));
        btnAction.setOnClickListener(x -> confirm(R.string.confirm_delete, R.string.ledger_party_delete_msg, () ->
                Bg.io(() -> {
                    for (PartyEntry e : dao.getPartyEntries(p.id)) dao.deletePartyEntry(e);
                    Party dbParty = dao.getParty(p.id);
                    if (dbParty != null) dao.deleteParty(dbParty);
                    Bg.ui(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        toast(R.string.deleted);
                        load();
                    });
                })));
        v.setOnClickListener(x -> {
            Intent i = new Intent(this, PartyDetailActivity.class);
            i.putExtra(PartyDetailActivity.EXTRA_PARTY_ID, p.id);
            startActivity(i);
        });
        v.setOnLongClickListener(x -> {
            showPartyDialog(p);
            return true;
        });
    }

    private void showPartyDialog(Party existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_party, null);
        TextInputLayout tilName = view.findViewById(R.id.tilPartyName);
        EditText etName = view.findViewById(R.id.etPartyName);
        EditText etPhone = view.findViewById(R.id.etPartyPhone);
        EditText etNote = view.findViewById(R.id.etPartyNote);
        if (existing != null) {
            etName.setText(existing.name);
            etPhone.setText(existing.phone == null ? "" : existing.phone);
            etNote.setText(existing.note == null ? "" : existing.note);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.ledger_add : R.string.ledger_edit)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = Fmt.clean(etName.getText().toString());
            if (name.isEmpty()) {
                tilName.setError(getString(R.string.error_enter_name));
                etName.requestFocus();
                return;
            }
            Party p = existing != null ? existing : new Party();
            p.name = name;
            p.phone = Fmt.clean(etPhone.getText().toString());
            p.note = Fmt.clean(etNote.getText().toString());
            Bg.io(() -> {
                if (p.id == 0) dao.insertParty(p);
                else dao.updateParty(p);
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
