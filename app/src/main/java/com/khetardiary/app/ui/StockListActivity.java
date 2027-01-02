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
import com.khetardiary.app.data.StockItem;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.List;

/** Stock register: seeds, fertiliser and medicine in / out. */
public class StockListActivity extends BaseActivity {

    static final String[] CAT_KEYS = {"seed", "fertilizer", "medicine", "other"};

    private SimpleAdapter<StockItem> adapter;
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

        findViewById(R.id.fab).setOnClickListener(v -> showItemDialog(null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            List<StockItem> items = dao.getAllStockItems();
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.submit(items);
                emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                rvList.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
                ((TextView) findViewById(R.id.tvEmpty)).setText(R.string.stock_empty);
            });
        });
    }

    static String categoryLabel(android.content.Context c, String key) {
        if (key == null) key = "other";
        switch (key) {
            case "seed": return c.getString(R.string.stock_cat_seed);
            case "fertilizer": return c.getString(R.string.stock_cat_fertilizer);
            case "medicine": return c.getString(R.string.stock_cat_medicine);
            default: return c.getString(R.string.stock_cat_other);
        }
    }

    private void bindRow(View v, StockItem item, int position) {
        ((TextView) v.findViewById(R.id.tvTitle)).setText(item.name);
        String unit = item.unit == null ? "" : item.unit;
        ((TextView) v.findViewById(R.id.tvSubtitle)).setText(categoryLabel(this, item.category) + " • " + unit);
        TextView tvValue = v.findViewById(R.id.tvValue);
        tvValue.setVisibility(View.VISIBLE);
        tvValue.setText(Fmt.num(item.qty) + " " + unit);

        TextView tvStatus = v.findViewById(R.id.tvStatus);
        if (item.qty <= 0) {
            tvStatus.setVisibility(View.VISIBLE);
            tvStatus.setText(R.string.stock_low);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.amountExpense));
            tvValue.setTextColor(ContextCompat.getColor(this, R.color.amountExpense));
        } else {
            tvStatus.setVisibility(View.GONE);
            tvValue.setTextColor(themeColor(com.google.android.material.R.attr.colorOnSurface));
        }

        View btnAction = v.findViewById(R.id.btnAction);
        btnAction.setVisibility(View.VISIBLE);
        btnAction.setOnClickListener(x -> confirm(R.string.confirm_delete, R.string.stock_delete_msg, () ->
                Bg.io(() -> {
                    for (com.khetardiary.app.data.StockMove m : dao.getStockMoves(item.id)) dao.deleteStockMove(m);
                    StockItem db = dao.getStockItem(item.id);
                    if (db != null) dao.deleteStockItem(db);
                    Bg.ui(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        toast(R.string.deleted);
                        load();
                    });
                })));
        v.setOnClickListener(x -> {
            Intent i = new Intent(this, StockDetailActivity.class);
            i.putExtra(StockDetailActivity.EXTRA_ITEM_ID, item.id);
            startActivity(i);
        });
        v.setOnLongClickListener(x -> {
            showItemDialog(item);
            return true;
        });
    }

    private void showItemDialog(StockItem existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_stock_item, null);
        TextInputLayout tilName = view.findViewById(R.id.tilStockName);
        TextInputLayout tilQty = view.findViewById(R.id.tilStockQty);
        EditText etName = view.findViewById(R.id.etStockName);
        MaterialAutoCompleteTextView actCat = view.findViewById(R.id.actStockCategory);
        EditText etUnit = view.findViewById(R.id.etStockUnit);
        EditText etQty = view.findViewById(R.id.etStockQty);

        String[] labels = {
                getString(R.string.stock_cat_seed),
                getString(R.string.stock_cat_fertilizer),
                getString(R.string.stock_cat_medicine),
                getString(R.string.stock_cat_other)
        };
        actCat.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
        final int[] catIndex = {0};
        actCat.setText(labels[0], false);
        actCat.setOnItemClickListener((p, v, pos, id) -> catIndex[0] = pos);
        if (existing != null) {
            etName.setText(existing.name);
            for (int i = 0; i < CAT_KEYS.length; i++) {
                if (CAT_KEYS[i].equals(existing.category)) catIndex[0] = i;
            }
            actCat.setText(labels[catIndex[0]], false);
            etUnit.setText(existing.unit == null ? "" : existing.unit);
            etQty.setText(Fmt.num(existing.qty));
        } else {
            etQty.setText("0");
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.stock_add : R.string.stock_edit)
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
            String qtyText = Fmt.clean(etQty.getText().toString());
            double qty = qtyText.isEmpty() ? 0 : parseNumber(etQty);
            if (Double.isNaN(qty) || qty < 0) {
                tilQty.setError(getString(R.string.error_invalid_number));
                etQty.requestFocus();
                return;
            }
            String unit = Fmt.clean(etUnit.getText().toString());
            if (unit.isEmpty()) unit = "pcs";

            StockItem item = existing != null ? existing : new StockItem();
            item.name = name;
            item.category = CAT_KEYS[catIndex[0]];
            item.unit = unit;
            item.qty = qty;
            final String fUnit = unit;
            Bg.io(() -> {
                if (item.id == 0) dao.insertStockItem(item);
                else dao.updateStockItem(item);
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
