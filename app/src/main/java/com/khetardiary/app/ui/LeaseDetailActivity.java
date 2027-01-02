package com.khetardiary.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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

import java.util.List;

/** One lease: total rent, paid amount and payment history. */
public class LeaseDetailActivity extends BaseActivity {

    public static final String EXTRA_LEASE_ID = "leaseId";

    private int leaseId;
    private Lease lease;
    private double paid;

    private TextView tvTitle, tvSub, tvLine1, tvLine2;
    private SimpleAdapter<LeasePayment> adapter;
    private RecyclerView rvList;
    private View emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_module_detail);
        setupToolbar();
        leaseId = getIntent().getIntExtra(EXTRA_LEASE_ID, 0);

        tvTitle = findViewById(R.id.tvDetailTitle);
        tvSub = findViewById(R.id.tvDetailSub);
        tvLine1 = findViewById(R.id.tvDetailLine1);
        tvLine2 = findViewById(R.id.tvDetailLine2);
        rvList = findViewById(R.id.rvList);
        emptyView = findViewById(R.id.emptyView);

        MaterialButton btnEdit = findViewById(R.id.btnDetailAction);
        btnEdit.setVisibility(View.VISIBLE);
        btnEdit.setText(R.string.lease_edit);
        btnEdit.setIcon(null);
        btnEdit.setOnClickListener(v -> {
            if (lease != null) {
                android.content.Intent i = new android.content.Intent(this, LeaseListActivity.class);
                i.putExtra(LeaseListActivity.EXTRA_EDIT_LEASE, lease.id);
                startActivity(i);
                finish();
            }
        });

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
            Lease l = dao.getLease(leaseId);
            if (l == null) {
                Bg.ui(() -> {
                    if (!isFinishing()) finish();
                });
                return;
            }
            Farm farm = l.farmId > 0 ? dao.getFarm(l.farmId) : null;
            List<LeasePayment> payments = dao.getLeasePayments(leaseId);
            double p = Finance.leasePaid(payments);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                lease = l;
                paid = p;
                bind(l, farm, payments);
            });
        });
    }

    private void bind(Lease l, Farm farm, List<LeasePayment> payments) {
        ((MaterialToolbar) findViewById(R.id.toolbar)).setTitle(R.string.lease_title);
        tvTitle.setText(l.lessor);
        StringBuilder sub = new StringBuilder();
        if (farm != null) sub.append(farm.name).append(" • ");
        if (l.area > 0) sub.append(Fmt.num(l.area)).append(" ").append(Fmt.unit(this, l.unit)).append(" • ");
        sub.append(Fmt.date(l.startDate));
        if (l.endDate > 0) sub.append(" – ").append(Fmt.date(l.endDate));
        tvSub.setText(sub.toString());

        double remaining = Math.max(0, l.rentAmount - paid);
        tvLine1.setText(getString(R.string.lease_rent) + ": " + Fmt.money(l.rentAmount));
        tvLine1.setTextColor(themeColor(com.google.android.material.R.attr.colorOnSurface));
        tvLine2.setText(getString(R.string.lease_paid) + ": " + Fmt.money(paid)
                + " • " + getString(R.string.lease_remaining) + ": " + Fmt.money(remaining));
        tvLine2.setTextColor(remaining > 0.004
                ? ContextCompat.getColor(this, R.color.amountExpense)
                : ContextCompat.getColor(this, R.color.amountIncome));

        adapter.submit(payments);
        boolean empty = payments.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvList.setVisibility(empty ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.tvEmpty)).setText(R.string.lease_payments_empty);
    }

    private void bindPayment(View v, LeasePayment p, int position) {
        ((TextView) v.findViewById(R.id.tvTitle)).setText(Fmt.money(p.amount));
        String note = Fmt.isBlank(p.note) ? "" : " • " + p.note.trim();
        ((TextView) v.findViewById(R.id.tvSubtitle)).setText(Fmt.date(p.date) + note);
        View tvValue = v.findViewById(R.id.tvValue);
        tvValue.setVisibility(View.GONE);
        View btnAction = v.findViewById(R.id.btnAction);
        btnAction.setVisibility(View.VISIBLE);
        btnAction.setOnClickListener(x -> confirm(R.string.confirm_delete, R.string.cannot_undo, () ->
                Bg.io(() -> {
                    for (LeasePayment all : dao.getLeasePayments(leaseId)) {
                        if (all.id == p.id) {
                            dao.deleteLeasePayment(all);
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
        if (lease == null) return;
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
                .setTitle(R.string.lease_add_payment)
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
            LeasePayment p = new LeasePayment();
            p.leaseId = leaseId;
            p.amount = amount;
            p.date = payDate[0];
            p.note = Fmt.clean(etNote.getText().toString());
            Bg.io(() -> {
                dao.insertLeasePayment(p);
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
