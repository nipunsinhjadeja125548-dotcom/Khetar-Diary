package com.khetardiary.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Advance;
import com.khetardiary.app.data.AdvanceItem;
import com.khetardiary.app.data.Attendance;
import com.khetardiary.app.data.AttendanceItem;
import com.khetardiary.app.data.Worker;
import com.khetardiary.app.data.WorkerSummary;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.HistoryBuilder;
import com.khetardiary.app.util.HistoryRow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One worker: earned / advance / balance, ledger of attendance and advances. */
public class WorkerDetailActivity extends BaseActivity {

    public static final String EXTRA_WORKER_ID = "workerId";

    private int workerId;
    private Worker worker;

    private TextView tvWorkerName, tvWorkerPhone, tvWorkerEarned, tvWorkerAdvance, tvWorkerBalance, tvLedgerEmpty;
    private LinearLayout ledgerContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_worker_detail);
        setupToolbar();

        workerId = getIntent().getIntExtra(EXTRA_WORKER_ID, 0);
        tvWorkerName = findViewById(R.id.tvWorkerName);
        tvWorkerPhone = findViewById(R.id.tvWorkerPhone);
        tvWorkerEarned = findViewById(R.id.tvWorkerEarned);
        tvWorkerAdvance = findViewById(R.id.tvWorkerAdvance);
        tvWorkerBalance = findViewById(R.id.tvWorkerBalance);
        tvLedgerEmpty = findViewById(R.id.tvLedgerEmpty);
        ledgerContainer = findViewById(R.id.ledgerContainer);

        findViewById(R.id.btnGiveAdvance).setOnClickListener(v -> showAdvanceDialog());
        findViewById(R.id.btnEditWorker).setOnClickListener(v -> {
            if (worker != null) showWorkerDialog(worker);
        });
        findViewById(R.id.btnDeleteWorker).setOnClickListener(v -> confirm(
                R.string.worker_delete_title, R.string.worker_delete_msg, () ->
                        Bg.io(() -> {
                            Worker w = dao.getWorker(workerId);
                            if (w != null) dao.deleteWorker(w);
                            Bg.ui(() -> {
                                toast(R.string.deleted);
                                finish();
                            });
                        })));
        findViewById(R.id.btnMarkAttendance).setOnClickListener(v -> {
            Intent i = new Intent(this, LabourActivity.class);
            i.putExtra(LabourActivity.EXTRA_TAB, 1);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            Worker w = dao.getWorker(workerId);
            if (w == null) {
                Bg.ui(() -> {
                    if (!isFinishing()) finish();
                });
                return;
            }
            double earned = 0, advance = 0;
            for (WorkerSummary s : dao.getWorkerSummaries()) {
                if (s.worker.id == workerId) {
                    earned = s.totalWages;
                    advance = s.totalAdvance;
                    break;
                }
            }
            List<AttendanceItem> att = dao.getAttendanceItemsByWorker(workerId);
            List<AdvanceItem> adv = dao.getAdvanceItemsByWorker(workerId);
            final double fEarned = earned, fAdvance = advance;
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                bind(w, fEarned, fAdvance, att, adv);
            });
        });
    }

    private void bind(Worker w, double earned, double advance, List<AttendanceItem> att, List<AdvanceItem> adv) {
        worker = w;
        ((MaterialToolbar) findViewById(R.id.toolbar)).setTitle(w.name);
        tvWorkerName.setText(w.name);

        if (Fmt.isBlank(w.phone)) {
            tvWorkerPhone.setVisibility(View.GONE);
        } else {
            tvWorkerPhone.setVisibility(View.VISIBLE);
            tvWorkerPhone.setText(w.phone);
            tvWorkerPhone.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + w.phone.trim())));
                } catch (Exception ignored) {
                }
            });
        }

        tvWorkerEarned.setText(Fmt.money(earned));
        tvWorkerAdvance.setText(Fmt.money(advance));
        double balance = earned - advance;
        tvWorkerBalance.setText(Fmt.signedMoney(balance));
        int balColor;
        if (balance > 0) balColor = ContextCompat.getColor(this, R.color.amountExpense);
        else if (balance < 0) balColor = ContextCompat.getColor(this, R.color.amountIncome);
        else balColor = themeColor(com.google.android.material.R.attr.colorOnSurface);
        tvWorkerBalance.setTextColor(balColor);

        // Ledger rows: attendance = worker earned (positive), advance = money paid (negative)
        List<HistoryRow> rows = new ArrayList<>();
        for (AttendanceItem it : att) {
            HistoryRow r = new HistoryRow();
            r.kind = HistoryRow.KIND_ATTENDANCE;
            r.refId = it.attendance.id;
            r.workerId = workerId;
            r.cropId = it.attendance.cropId;
            r.date = it.attendance.date;
            r.amount = it.attendance.wage;
            r.positive = true;
            r.title = getString(R.string.history_attendance_title, it.cropName);
            r.subtitle = Fmt.date(it.attendance.date);
            rows.add(r);
        }
        for (AdvanceItem it : adv) {
            HistoryRow r = new HistoryRow();
            r.kind = HistoryRow.KIND_ADVANCE;
            r.refId = it.advance.id;
            r.workerId = workerId;
            r.date = it.advance.date;
            r.amount = it.advance.amount;
            r.positive = false;
            String note = it.advance.note == null ? "" : it.advance.note.trim();
            r.title = note.isEmpty() ? getString(R.string.advance_title) : getString(R.string.advance_title) + " · " + note;
            r.subtitle = Fmt.date(it.advance.date);
            rows.add(r);
        }
        Collections.sort(rows, (a, b) -> Long.compare(b.date, a.date));

        ledgerContainer.removeAllViews();
        if (rows.isEmpty()) {
            tvLedgerEmpty.setVisibility(View.VISIBLE);
        } else {
            tvLedgerEmpty.setVisibility(View.GONE);
            LayoutInflater inflater = LayoutInflater.from(this);
            for (HistoryRow r : rows) {
                View row = inflater.inflate(R.layout.item_history, ledgerContainer, false);
                HistoryBuilder.bind(row, r, x -> askDeleteLedgerRow(r));
                ledgerContainer.addView(row);
            }
        }
    }

    private void askDeleteLedgerRow(HistoryRow r) {
        boolean isAdvance = r.kind == HistoryRow.KIND_ADVANCE;
        confirm(isAdvance ? R.string.advance_delete_title : R.string.history_delete_title,
                R.string.cannot_undo, () ->
                        Bg.io(() -> {
                            if (isAdvance) {
                                Advance a = dao.getAdvance(r.refId);
                                if (a != null) dao.deleteAdvance(a);
                            } else {
                                Attendance a = dao.getAttendance(r.refId);
                                if (a != null) dao.deleteAttendance(a);
                            }
                            Bg.ui(() -> {
                                if (isFinishing() || isDestroyed()) return;
                                toast(R.string.deleted);
                                load();
                            });
                        }));
    }

    private void showAdvanceDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_advance, null);
        TextInputLayout tilAmount = view.findViewById(R.id.tilAdvanceAmount);
        EditText etAmount = view.findViewById(R.id.etAdvanceAmount);
        EditText etDate = view.findViewById(R.id.etAdvanceDate);
        EditText etNote = view.findViewById(R.id.etAdvanceNote);

        final long[] advDate = {Dates.today()};
        etDate.setText(Fmt.date(advDate[0]));
        etDate.setOnClickListener(v -> Dates.pickDate(this, advDate[0], ms -> {
            advDate[0] = Dates.normalize(ms);
            etDate.setText(Fmt.date(advDate[0]));
        }));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.advance_title)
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
            Advance a = new Advance();
            a.workerId = workerId;
            a.amount = amount;
            a.date = advDate[0];
            a.note = Fmt.clean(etNote.getText().toString());
            Bg.io(() -> {
                dao.insertAdvance(a);
                Bg.ui(() -> {
                    dialog.dismiss();
                    if (isFinishing() || isDestroyed()) return;
                    toast(R.string.advance_saved);
                    load();
                });
            });
        }));
        dialog.show();
    }

    private void showWorkerDialog(Worker existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_worker, null);
        TextInputLayout tilName = view.findViewById(R.id.tilWorkerName);
        EditText etName = view.findViewById(R.id.etWorkerName);
        EditText etPhone = view.findViewById(R.id.etWorkerPhone);
        etName.setText(existing.name);
        etPhone.setText(existing.phone == null ? "" : existing.phone);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.worker_edit)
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
            Worker w = new Worker();
            w.id = existing.id;
            w.name = name;
            w.phone = Fmt.clean(etPhone.getText().toString());
            Bg.io(() -> {
                dao.updateWorker(w);
                Bg.ui(() -> {
                    dialog.dismiss();
                    if (isFinishing() || isDestroyed()) return;
                    load();
                });
            });
        }));
        dialog.show();
    }
}
