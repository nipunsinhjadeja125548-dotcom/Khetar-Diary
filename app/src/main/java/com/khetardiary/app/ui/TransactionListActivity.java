package com.khetardiary.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Expense;
import com.khetardiary.app.data.Income;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.HistoryBuilder;
import com.khetardiary.app.util.HistoryRow;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.ArrayList;
import java.util.List;

/** Shared list of expenses or income entries, optionally limited to one crop. */
public class TransactionListActivity extends BaseActivity {

    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_CROP_ID = "cropId";
    public static final String MODE_EXPENSE = "expense";
    public static final String MODE_INCOME = "income";

    private boolean isExpense;
    private int cropId;

    private SimpleAdapter<HistoryRow> adapter;
    private RecyclerView rvList;
    private View emptyView;
    private TextView tvEmpty, tvListTotal, tvListCaption;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_list);
        setupToolbar();

        String mode = getIntent().getStringExtra(EXTRA_MODE);
        isExpense = !MODE_INCOME.equals(mode);
        cropId = getIntent().getIntExtra(EXTRA_CROP_ID, 0);

        ((MaterialToolbar) findViewById(R.id.toolbar))
                .setTitle(isExpense ? R.string.expenses_title : R.string.income_title);

        rvList = findViewById(R.id.rvList);
        emptyView = findViewById(R.id.emptyView);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvListTotal = findViewById(R.id.tvListTotal);
        tvListCaption = findViewById(R.id.tvListCaption);

        rvList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter<>(R.layout.item_history, (v, row, pos) -> {
            HistoryBuilder.bind(v, row, x -> askDelete(row));
            v.setOnClickListener(x -> openEditor(row.refId));
        });
        rvList.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> {
            Intent i = new Intent(this, TransactionEditActivity.class);
            i.putExtra(TransactionEditActivity.EXTRA_MODE, isExpense ? MODE_EXPENSE : MODE_INCOME);
            if (cropId != 0) i.putExtra(TransactionEditActivity.EXTRA_CROP_ID, cropId);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void openEditor(int id) {
        Intent i = new Intent(this, TransactionEditActivity.class);
        i.putExtra(TransactionEditActivity.EXTRA_MODE, isExpense ? MODE_EXPENSE : MODE_INCOME);
        i.putExtra(TransactionEditActivity.EXTRA_ID, id);
        startActivity(i);
    }

    private void askDelete(HistoryRow row) {
        confirm(R.string.tx_delete_title, R.string.tx_delete_msg, () ->
                Bg.io(() -> {
                    if (isExpense) {
                        Expense e = dao.getExpense(row.refId);
                        if (e != null) dao.deleteExpense(e);
                    } else {
                        Income inc = dao.getIncome(row.refId);
                        if (inc != null) dao.deleteIncome(inc);
                    }
                    Bg.ui(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        toast(R.string.deleted);
                        load();
                    });
                }));
    }

    private void load() {
        final int wantKind = isExpense ? HistoryRow.KIND_EXPENSE : HistoryRow.KIND_INCOME;
        Bg.io(() -> {
            List<HistoryRow> all = HistoryBuilder.load(this, dao);
            List<HistoryRow> rows = new ArrayList<>();
            double total = 0;
            double unpaid = 0;
            for (HistoryRow r : all) {
                if (r.kind != wantKind) continue;
                if (cropId != 0 && r.cropId != cropId) continue;
                rows.add(r);
                total += r.amount;
                if (Fmt.isUnpaid(r.paymentStatus)) unpaid += r.amount;
            }
            final double fTotal = total;
            final double fUnpaid = unpaid;
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.submit(rows);
                tvEmpty.setText(isExpense ? R.string.expenses_empty : R.string.incomes_empty);
                emptyView.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                tvListTotal.setText(Fmt.money(fTotal));
                tvListTotal.setTextColor(ContextCompat.getColor(this,
                        isExpense ? R.color.amountExpense : R.color.amountIncome));
                if (fUnpaid > 0) {
                    tvListCaption.setText(getString(R.string.list_unpaid_caption, rows.size(), Fmt.money(fUnpaid)));
                } else {
                    tvListCaption.setText(getString(R.string.detail_entries, rows.size()));
                }
            });
        });
    }
}
