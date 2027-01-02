package com.khetardiary.app.ui;

import android.content.Intent;
import android.net.Uri;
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

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Party;
import com.khetardiary.app.data.PartyEntry;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.ArrayList;
import java.util.List;

/** One party: balance, udhar / jama entries and WhatsApp reminder. */
public class PartyDetailActivity extends BaseActivity {

    public static final String EXTRA_PARTY_ID = "partyId";

    private int partyId;
    private Party party;
    private double balance;
    private double totalUdhar, totalJama;

    private SimpleAdapter<PartyEntry> adapter;
    private RecyclerView rvList;
    private View emptyView;
    private TextView tvTitle, tvSub, tvLine1, tvLine2;
    private MaterialButton btnWhatsApp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_module_detail);
        setupToolbar();
        partyId = getIntent().getIntExtra(EXTRA_PARTY_ID, 0);

        tvTitle = findViewById(R.id.tvDetailTitle);
        tvSub = findViewById(R.id.tvDetailSub);
        tvLine1 = findViewById(R.id.tvDetailLine1);
        tvLine2 = findViewById(R.id.tvDetailLine2);
        btnWhatsApp = findViewById(R.id.btnDetailAction);
        rvList = findViewById(R.id.rvList);
        emptyView = findViewById(R.id.emptyView);

        rvList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter<>(R.layout.item_generic, this::bindEntry);
        rvList.setAdapter(adapter);

        btnWhatsApp.setVisibility(View.VISIBLE);
        btnWhatsApp.setText(R.string.ledger_whatsapp);
        btnWhatsApp.setIcon(null);
        btnWhatsApp.setOnClickListener(v -> sendWhatsApp());

        findViewById(R.id.fab).setOnClickListener(v -> showEntryDialog(null));

        tvTitle.setOnClickListener(v -> showEditParty());
        tvTitle.setOnLongClickListener(v -> {
            showEditParty();
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            Party p = dao.getParty(partyId);
            if (p == null) {
                Bg.ui(() -> {
                    if (!isFinishing()) finish();
                });
                return;
            }
            List<PartyEntry> entries = dao.getPartyEntries(partyId);
            double udhar = 0, jama = 0;
            for (PartyEntry e : entries) {
                if ("udhar".equals(e.type)) udhar += e.amount;
                else jama += e.amount;
            }
            final double fUdhar = udhar, fJama = jama;
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                party = p;
                totalUdhar = fUdhar;
                totalJama = fJama;
                balance = fUdhar - fJama;
                bind(p, entries);
            });
        });
    }

    private void bind(Party p, List<PartyEntry> entries) {
        ((MaterialToolbar) findViewById(R.id.toolbar)).setTitle(R.string.ledger_title);
        tvTitle.setText(p.name);
        List<String> parts = new ArrayList<>();
        if (!Fmt.isBlank(p.phone)) parts.add(p.phone.trim());
        if (!Fmt.isBlank(p.note)) parts.add(p.note.trim());
        tvSub.setText(parts.isEmpty() ? "—" : android.text.TextUtils.join(" • ", parts));

        if (balance > 0.004) {
            tvLine1.setText(getString(R.string.ledger_receivable) + ": " + Fmt.money(balance));
            tvLine1.setTextColor(ContextCompat.getColor(this, R.color.amountExpense));
        } else if (balance < -0.004) {
            tvLine1.setText(getString(R.string.ledger_payable) + ": " + Fmt.money(-balance));
            tvLine1.setTextColor(ContextCompat.getColor(this, R.color.amountIncome));
        } else {
            tvLine1.setText(getString(R.string.ledger_settled) + ": " + Fmt.money(0));
            tvLine1.setTextColor(themeColor(com.google.android.material.R.attr.colorOnSurface));
        }
        tvLine2.setText(getString(R.string.ledger_udhar).split(" \\(")[0] + ": " + Fmt.money(totalUdhar)
                + " • " + getString(R.string.ledger_jama).split(" \\(")[0] + ": " + Fmt.money(totalJama));

        btnWhatsApp.setVisibility(balance > 0.004 ? View.VISIBLE : View.GONE);

        adapter.submit(entries);
        boolean empty = entries.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvList.setVisibility(empty ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.tvEmpty)).setText(R.string.ledger_entries_empty);
    }

    private void bindEntry(View v, PartyEntry e, int position) {
        boolean udhar = "udhar".equals(e.type);
        ((TextView) v.findViewById(R.id.tvTitle)).setText(
                udhar ? R.string.ledger_udhar : R.string.ledger_jama);
        String note = Fmt.isBlank(e.note) ? "" : " • " + e.note.trim();
        ((TextView) v.findViewById(R.id.tvSubtitle)).setText(Fmt.date(e.date) + note);
        TextView tvValue = v.findViewById(R.id.tvValue);
        tvValue.setText(Fmt.money(e.amount));
        tvValue.setTextColor(ContextCompat.getColor(this, udhar ? R.color.amountExpense : R.color.amountIncome));

        View btnAction = v.findViewById(R.id.btnAction);
        btnAction.setVisibility(View.VISIBLE);
        btnAction.setOnClickListener(x -> confirm(R.string.confirm_delete, R.string.ledger_delete_entry_msg, () ->
                Bg.io(() -> {
                    PartyEntry db = dao.getPartyEntry(e.id);
                    if (db != null) dao.deletePartyEntry(db);
                    Bg.ui(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        toast(R.string.deleted);
                        load();
                    });
                })));
        v.setOnClickListener(x -> showEntryDialog(e));
    }

    private void sendWhatsApp() {
        if (party == null) return;
        String phone = party.phone == null ? "" : party.phone.replaceAll("[^0-9]", "");
        if (phone.isEmpty()) {
            toast(R.string.ledger_no_phone);
            return;
        }
        if (phone.length() == 10) phone = "91" + phone;
        else if (phone.length() == 11 && phone.startsWith("0")) phone = "91" + phone.substring(1);
        String msg = getString(R.string.ledger_whatsapp_msg, party.name, Fmt.num(balance));
        try {
            Intent i = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/" + phone + "?text=" + Uri.encode(msg)));
            startActivity(i);
        } catch (Exception e) {
            try {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_TEXT, msg);
                startActivity(Intent.createChooser(send, getString(R.string.ledger_whatsapp)));
            } catch (Exception e2) {
                toast(R.string.error_generic);
            }
        }
    }

    private void showEditParty() {
        if (party == null) return;
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_party, null);
        TextInputLayout tilName = view.findViewById(R.id.tilPartyName);
        EditText etName = view.findViewById(R.id.etPartyName);
        EditText etPhone = view.findViewById(R.id.etPartyPhone);
        EditText etNote = view.findViewById(R.id.etPartyNote);
        etName.setText(party.name);
        etPhone.setText(party.phone == null ? "" : party.phone);
        etNote.setText(party.note == null ? "" : party.note);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.ledger_edit)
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
            Party p = new Party();
            p.id = party.id;
            p.name = name;
            p.phone = Fmt.clean(etPhone.getText().toString());
            p.note = Fmt.clean(etNote.getText().toString());
            Bg.io(() -> {
                dao.updateParty(p);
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

    private void showEntryDialog(PartyEntry existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_ledger_entry, null);
        TextInputLayout tilAmount = view.findViewById(R.id.tilEntryAmount);
        TextInputLayout tilDate = view.findViewById(R.id.tilEntryDate);
        MaterialAutoCompleteTextView actType = view.findViewById(R.id.actEntryType);
        EditText etAmount = view.findViewById(R.id.etEntryAmount);
        EditText etDate = view.findViewById(R.id.etEntryDate);
        EditText etNote = view.findViewById(R.id.etEntryNote);
        final String[] keys = {"udhar", "jama"};
        String[] labels = {getString(R.string.ledger_udhar), getString(R.string.ledger_jama)};
        actType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
        final int[] typeIndex = {0};
        actType.setText(labels[0], false);
        actType.setOnItemClickListener((p, v, pos, id) -> typeIndex[0] = pos);

        final long[] entryDate = {Dates.today()};
        if (existing != null) {
            typeIndex[0] = "jama".equals(existing.type) ? 1 : 0;
            actType.setText(labels[typeIndex[0]], false);
            etAmount.setText(Fmt.num(existing.amount));
            entryDate[0] = existing.date > 0 ? existing.date : Dates.today();
            etNote.setText(existing.note == null ? "" : existing.note);
        }
        etDate.setText(Fmt.date(entryDate[0]));
        etDate.setOnClickListener(v -> Dates.pickDate(this, entryDate[0], ms -> {
            entryDate[0] = Dates.normalize(ms);
            etDate.setText(Fmt.date(entryDate[0]));
        }));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.ledger_entry_add : R.string.ledger_entry_edit)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            double amount = parseNumber(etAmount);
            if (Double.isNaN(amount) || amount <= 0) {
                tilAmount.setError(getString(R.string.error_invalid_amount));
                etAmount.requestFocus();
                return;
            }
            PartyEntry e = existing != null ? existing : new PartyEntry();
            e.partyId = partyId;
            e.type = keys[typeIndex[0]];
            e.amount = amount;
            e.date = entryDate[0];
            e.note = Fmt.clean(etNote.getText().toString());
            Bg.io(() -> {
                if (e.id == 0) dao.insertPartyEntry(e);
                else dao.updatePartyEntry(e);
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
