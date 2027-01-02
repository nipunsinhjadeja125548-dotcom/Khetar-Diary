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
import com.khetardiary.app.data.Loan;
import com.khetardiary.app.data.LoanPayment;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Finance;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loans and credit taken / given with interest and repayments. */
public class LoanListActivity extends BaseActivity {

    static final String[] DIR_KEYS = {"taken", "given"};

    private static class Row {
        Loan loan;
        double totalDue;
        double paid;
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

        findViewById(R.id.fab).setOnClickListener(v -> showLoanDialog(null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            List<Loan> loans = dao.getAllLoans();
            Map<Integer, Double> paid = new HashMap<>();
            for (LoanPayment p : dao.getAllLoanPayments()) {
                Double old = paid.get(p.loanId);
                paid.put(p.loanId, (old == null ? 0 : old) + p.amount);
            }
            long now = System.currentTimeMillis();
            List<Row> rows = new ArrayList<>();
            for (Loan l : loans) {
                Row r = new Row();
                r.loan = l;
                r.totalDue = Finance.loanTotalDue(l, now);
                Double p = paid.get(l.id);
                r.paid = p == null ? 0 : p;
                rows.add(r);
            }
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.submit(rows);
                emptyView.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                rvList.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
                ((TextView) findViewById(R.id.tvEmpty)).setText(R.string.loans_empty);
            });
        });
    }

    static String directionLabel(android.content.Context c, String key) {
        return c.getString("given".equals(key) ? R.string.loan_given : R.string.loan_taken);
    }

    private void bindRow(View v, Row row, int position) {
        Loan l = row.loan;
        boolean given = "given".equals(l.direction);
        ((TextView) v.findViewById(R.id.tvTitle)).setText(l.lender);
        String rate = l.interestRate > 0 ? " • " + Fmt.num(l.interestRate) + "%" : "";
        ((TextView) v.findViewById(R.id.tvSubtitle)).setText(
                directionLabel(this, l.direction) + " • " + Fmt.date(l.startDate) + rate);
        double outstanding = Math.max(0, row.totalDue - row.paid);
        TextView tvValue = v.findViewById(R.id.tvValue);
        tvValue.setVisibility(View.VISIBLE);
        tvValue.setText(Fmt.money(outstanding));
        tvValue.setTextColor(ContextCompat.getColor(this, given ? R.color.amountIncome : R.color.amountExpense));

        TextView tvStatus = v.findViewById(R.id.tvStatus);
        tvStatus.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.loan_outstanding);
        tvStatus.setTextColor(themeColor(com.google.android.material.R.attr.colorOnSurfaceVariant));

        View btnAction = v.findViewById(R.id.btnAction);
        btnAction.setVisibility(View.VISIBLE);
        btnAction.setOnClickListener(x -> confirm(R.string.confirm_delete, R.string.loan_delete_msg, () ->
                Bg.io(() -> {
                    for (LoanPayment p : dao.getLoanPayments(l.id)) dao.deleteLoanPayment(p);
                    Loan db = dao.getLoan(l.id);
                    if (db != null) dao.deleteLoan(db);
                    Bg.ui(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        toast(R.string.deleted);
                        load();
                    });
                })));
        v.setOnClickListener(x -> {
            Intent i = new Intent(this, LoanDetailActivity.class);
            i.putExtra(LoanDetailActivity.EXTRA_LOAN_ID, l.id);
            startActivity(i);
        });
        v.setOnLongClickListener(x -> {
            showLoanDialog(l);
            return true;
        });
    }

    private void showLoanDialog(Loan existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_loan, null);
        TextInputLayout tilLender = view.findViewById(R.id.tilLoanLender);
        TextInputLayout tilPrincipal = view.findViewById(R.id.tilLoanPrincipal);
        TextInputLayout tilRate = view.findViewById(R.id.tilLoanRate);
        MaterialAutoCompleteTextView actDir = view.findViewById(R.id.actLoanDirection);
        EditText etLender = view.findViewById(R.id.etLoanLender);
        EditText etPrincipal = view.findViewById(R.id.etLoanPrincipal);
        EditText etRate = view.findViewById(R.id.etLoanRate);
        EditText etDate = view.findViewById(R.id.etLoanDate);
        EditText etNote = view.findViewById(R.id.etLoanNote);

        String[] dirLabels = {
                getString(R.string.loan_taken),
                getString(R.string.loan_given)
        };
        actDir.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, dirLabels));
        final int[] dirIndex = {0};
        actDir.setText(dirLabels[0], false);
        actDir.setOnItemClickListener((p, v, pos, id) -> dirIndex[0] = pos);

        final long[] startDate = {Dates.today()};
        if (existing != null) {
            etLender.setText(existing.lender);
            dirIndex[0] = "given".equals(existing.direction) ? 1 : 0;
            actDir.setText(dirLabels[dirIndex[0]], false);
            etPrincipal.setText(Fmt.num(existing.principal));
            etRate.setText(Fmt.num(existing.interestRate));
            if (existing.startDate > 0) startDate[0] = existing.startDate;
            etNote.setText(existing.note == null ? "" : existing.note);
        }
        etDate.setText(Fmt.date(startDate[0]));
        etDate.setOnClickListener(v -> Dates.pickDate(this, startDate[0], ms -> {
            startDate[0] = Dates.normalize(ms);
            etDate.setText(Fmt.date(startDate[0]));
        }));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.loans_add : R.string.loans_edit)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String lender = Fmt.clean(etLender.getText().toString());
            if (lender.isEmpty()) {
                tilLender.setError(getString(R.string.error_enter_name));
                etLender.requestFocus();
                return;
            }
            double principal = parseNumber(etPrincipal);
            if (Double.isNaN(principal) || principal <= 0) {
                tilPrincipal.setError(getString(R.string.error_invalid_amount));
                etPrincipal.requestFocus();
                return;
            }
            String rateText = Fmt.clean(etRate.getText().toString());
            double rate = rateText.isEmpty() ? 0 : parseNumber(etRate);
            if (Double.isNaN(rate) || rate < 0) {
                tilRate.setError(getString(R.string.error_invalid_number));
                etRate.requestFocus();
                return;
            }
            Loan l = existing != null ? existing : new Loan();
            l.lender = lender;
            l.direction = DIR_KEYS[dirIndex[0]];
            l.principal = principal;
            l.interestRate = rate;
            l.startDate = startDate[0];
            l.note = Fmt.clean(etNote.getText().toString());
            Bg.io(() -> {
                if (l.id == 0) dao.insertLoan(l);
                else dao.updateLoan(l);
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
