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

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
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

import java.util.List;

/** One loan: interest calculation, total due and repayment history. */
public class LoanDetailActivity extends BaseActivity {

    public static final String EXTRA_LOAN_ID = "loanId";

    private int loanId;
    private Loan loan;
    private double totalDue, paid;

    private TextView tvTitle, tvSub, tvLine1, tvLine2;
    private SimpleAdapter<LoanPayment> adapter;
    private RecyclerView rvList;
    private View emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_module_detail);
        setupToolbar();
        loanId = getIntent().getIntExtra(EXTRA_LOAN_ID, 0);

        tvTitle = findViewById(R.id.tvDetailTitle);
        tvSub = findViewById(R.id.tvDetailSub);
        tvLine1 = findViewById(R.id.tvDetailLine1);
        tvLine2 = findViewById(R.id.tvDetailLine2);
        rvList = findViewById(R.id.rvList);
        emptyView = findViewById(R.id.emptyView);

        MaterialButton btnEdit = findViewById(R.id.btnDetailAction);
        btnEdit.setVisibility(View.VISIBLE);
        btnEdit.setText(R.string.loans_edit);
        btnEdit.setIcon(null);
        btnEdit.setOnClickListener(v -> showEditDialog());

        rvList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter<>(R.layout.item_generic, this::bindPayment);
        rvList.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> showPaymentDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            Loan l = dao.getLoan(loanId);
            if (l == null) {
                Bg.ui(() -> {
                    if (!isFinishing()) finish();
                });
                return;
            }
            double due = Finance.loanTotalDue(l, System.currentTimeMillis());
            List<LoanPayment> payments = dao.getLoanPayments(loanId);
            double p = Finance.loanPaid(payments);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                loan = l;
                totalDue = due;
                paid = p;
                bind(l, payments);
            });
        });
    }

    private void bind(Loan l, List<LoanPayment> payments) {
        ((MaterialToolbar) findViewById(R.id.toolbar)).setTitle(R.string.loans_title);
        tvTitle.setText(l.lender);
        String rate = l.interestRate > 0 ? " • " + Fmt.num(l.interestRate) + "%" : "";
        tvSub.setText(LoanListActivity.directionLabel(this, l.direction) + " • "
                + Fmt.date(l.startDate) + rate);

        double interest = totalDue - l.principal;
        tvLine1.setText(getString(R.string.loan_total_due) + ": " + Fmt.money(totalDue)
                + " (" + getString(R.string.loan_interest) + " " + Fmt.money(interest) + ")");
        tvLine1.setTextColor(themeColor(com.google.android.material.R.attr.colorOnSurface));
        double outstanding = Math.max(0, totalDue - paid);
        tvLine2.setText(getString(R.string.loan_paid) + ": " + Fmt.money(paid)
                + " • " + getString(R.string.loan_outstanding) + ": " + Fmt.money(outstanding));
        tvLine2.setTextColor(outstanding > 0.004
                ? ContextCompat.getColor(this, R.color.amountExpense)
                : ContextCompat.getColor(this, R.color.amountIncome));

        adapter.submit(payments);
        boolean empty = payments.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvList.setVisibility(empty ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.tvEmpty)).setText(R.string.loan_payments_empty);
    }

    private void bindPayment(View v, LoanPayment p, int position) {
        ((TextView) v.findViewById(R.id.tvTitle)).setText(Fmt.money(p.amount));
        String note = Fmt.isBlank(p.note) ? "" : " • " + p.note.trim();
        ((TextView) v.findViewById(R.id.tvSubtitle)).setText(Fmt.date(p.date) + note);
        View tvValue = v.findViewById(R.id.tvValue);
        tvValue.setVisibility(View.GONE);
        View btnAction = v.findViewById(R.id.btnAction);
        btnAction.setVisibility(View.VISIBLE);
        btnAction.setOnClickListener(x -> confirm(R.string.confirm_delete, R.string.cannot_undo, () ->
                Bg.io(() -> {
                    for (LoanPayment all : dao.getLoanPayments(loanId)) {
                        if (all.id == p.id) {
                            dao.deleteLoanPayment(all);
                            break;
                        }
                    }
                    Bg.ui(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        toast(R.string.deleted);
                        load();
                    });
                })));
    }

    private void showPaymentDialog() {
        if (loan == null) return;
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_payment, null);
        TextInputLayout tilAmount = view.findViewById(R.id.tilPayAmount);
        EditText etAmount = view.findViewById(R.id.etPayAmount);
        EditText etDate = view.findViewById(R.id.etPayDate);
        EditText etNote = view.findViewById(R.id.etPayNote);

        final long[] payDate = {Dates.today()};
        etDate.setText(Fmt.date(payDate[0]));
        etDate.setOnClickListener(v -> Dates.pickDate(this, payDate[0], ms -> {
            payDate[0] = Dates.normalize(ms);
            etDate.setText(Fmt.date(payDate[0]));
        }));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.loan_add_payment)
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
            LoanPayment p = new LoanPayment();
            p.loanId = loanId;
            p.amount = amount;
            p.date = payDate[0];
            p.note = Fmt.clean(etNote.getText().toString());
            Bg.io(() -> {
                dao.insertLoanPayment(p);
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

    private void showEditDialog() {
        if (loan == null) return;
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

        String[] dirLabels = {getString(R.string.loan_taken), getString(R.string.loan_given)};
        actDir.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, dirLabels));
        final int[] dirIndex = {"given".equals(loan.direction) ? 1 : 0};
        actDir.setText(dirLabels[dirIndex[0]], false);
        actDir.setOnItemClickListener((p, v, pos, id) -> dirIndex[0] = pos);
        etLender.setText(loan.lender);
        etPrincipal.setText(Fmt.num(loan.principal));
        etRate.setText(Fmt.num(loan.interestRate));
        etNote.setText(loan.note == null ? "" : loan.note);
        final long[] startDate = {loan.startDate > 0 ? loan.startDate : Dates.today()};
        etDate.setText(Fmt.date(startDate[0]));
        etDate.setOnClickListener(v -> Dates.pickDate(this, startDate[0], ms -> {
            startDate[0] = Dates.normalize(ms);
            etDate.setText(Fmt.date(startDate[0]));
        }));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.loans_edit)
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
            Loan l = new Loan();
            l.id = loan.id;
            l.lender = lender;
            l.direction = LoanListActivity.DIR_KEYS[dirIndex[0]];
            l.principal = principal;
            l.interestRate = rate;
            l.startDate = startDate[0];
            l.note = Fmt.clean(etNote.getText().toString());
            Bg.io(() -> {
                dao.updateLoan(l);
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
