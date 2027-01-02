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
import com.khetardiary.app.data.StockItem;
import com.khetardiary.app.data.StockMove;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.List;

/** One stock item: current quantity and in/out movement history. */
public class StockDetailActivity extends BaseActivity {

    public static final String EXTRA_ITEM_ID = "itemId";

    private int itemId;
    private StockItem item;
    private TextView tvTitle, tvSub, tvLine1, tvLine2, tvEmpty;
    private SimpleAdapter<StockMove> adapter;
    private RecyclerView rvList;
    private View emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_module_detail);
        setupToolbar();
        itemId = getIntent().getIntExtra(EXTRA_ITEM_ID, 0);

        tvTitle = findViewById(R.id.tvDetailTitle);
        tvSub = findViewById(R.id.tvDetailSub);
        tvLine1 = findViewById(R.id.tvDetailLine1);
        tvLine2 = findViewById(R.id.tvDetailLine2);
        tvEmpty = findViewById(R.id.tvEmpty);
        rvList = findViewById(R.id.rvList);
        emptyView = findViewById(R.id.emptyView);

        MaterialButton btnEdit = findViewById(R.id.btnDetailAction);
        btnEdit.setVisibility(View.VISIBLE);
        btnEdit.setText(R.string.stock_edit);
        btnEdit.setIcon(null);
        btnEdit.setOnClickListener(v -> showEditDialog());

        rvList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter<>(R.layout.item_generic, this::bindMove);
        rvList.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> showMoveDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            StockItem it = dao.getStockItem(itemId);
            if (it == null) {
                Bg.ui(() -> {
                    if (!isFinishing()) finish();
                });
                return;
            }
            List<StockMove> moves = dao.getStockMoves(itemId);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                item = it;
                bind(it, moves);
            });
        });
    }

    private void bind(StockItem it, List<StockMove> moves) {
        ((MaterialToolbar) findViewById(R.id.toolbar)).setTitle(R.string.stock_title);
        tvTitle.setText(it.name);
        String unit = it.unit == null ? "" : it.unit;
        tvSub.setText(StockListActivity.categoryLabel(this, it.category) + " • " + unit);
        tvLine1.setText(getString(R.string.stock_current) + ": " + Fmt.num(it.qty) + " " + unit);
        tvLine1.setTextColor(it.qty <= 0
                ? ContextCompat.getColor(this, R.color.amountExpense)
                : themeColor(com.google.android.material.R.attr.colorOnSurface));
        tvLine2.setText(R.string.stock_history);

        adapter.submit(moves);
        boolean empty = moves.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvList.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setText(R.string.stock_history_empty);
    }

    private void bindMove(View v, StockMove m, int position) {
        boolean in = !"out".equals(m.type);
        String unit = item == null || item.unit == null ? "" : item.unit;
        ((TextView) v.findViewById(R.id.tvTitle)).setText(
                getString(in ? R.string.stock_move_in_label : R.string.stock_move_out_label)
                        + " • " + Fmt.num(m.qty) + " " + unit);
        String note = Fmt.isBlank(m.note) ? "" : " • " + m.note.trim();
        ((TextView) v.findViewById(R.id.tvSubtitle)).setText(Fmt.date(m.date) + note);
        TextView tvValue = v.findViewById(R.id.tvValue);
        tvValue.setVisibility(View.VISIBLE);
        tvValue.setText((in ? "+" : "-") + Fmt.num(m.qty) + " " + unit);
        tvValue.setTextColor(ContextCompat.getColor(this, in ? R.color.amountIncome : R.color.amountExpense));

        View btnAction = v.findViewById(R.id.btnAction);
        btnAction.setVisibility(View.VISIBLE);
        btnAction.setOnClickListener(x -> confirm(R.string.confirm_delete, R.string.cannot_undo, () ->
                Bg.io(() -> {
                    StockItem it = dao.getStockItem(itemId);
                    if (it != null) {
                        if (in) it.qty = Math.max(0, it.qty - m.qty);
                        else it.qty += m.qty;
                        dao.updateStockItem(it);
                    }
                    StockMove db = null;
                    for (StockMove all : dao.getStockMoves(itemId)) {
                        if (all.id == m.id) db = all;
                    }
                    if (db != null) dao.deleteStockMove(db);
                    Bg.ui(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        toast(R.string.deleted);
                        load();
                    });
                })));
    }

    private void showMoveDialog() {
        if (item == null) return;
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_stock_move, null);
        TextInputLayout tilQty = view.findViewById(R.id.tilStockMoveQty);
        MaterialAutoCompleteTextView actType = view.findViewById(R.id.actStockMoveType);
        EditText etQty = view.findViewById(R.id.etStockMoveQty);
        EditText etDate = view.findViewById(R.id.etStockMoveDate);
        EditText etNote = view.findViewById(R.id.etStockMoveNote);

        String[] labels = {getString(R.string.stock_in), getString(R.string.stock_out)};
        String[] keys = {"in", "out"};
        actType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
        final int[] typeIndex = {0};
        actType.setText(labels[0], false);
        actType.setOnItemClickListener((p, v, pos, id) -> typeIndex[0] = pos);

        final long[] moveDate = {Dates.today()};
        etDate.setText(Fmt.date(moveDate[0]));
        etDate.setOnClickListener(v -> Dates.pickDate(this, moveDate[0], ms -> {
            moveDate[0] = Dates.normalize(ms);
            etDate.setText(Fmt.date(moveDate[0]));
        }));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.stock_title)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            double qty = parseNumber(etQty);
            if (Double.isNaN(qty) || qty <= 0) {
                tilQty.setError(getString(R.string.error_invalid_number));
                etQty.requestFocus();
                return;
            }
            final String type = keys[typeIndex[0]];
            Bg.io(() -> {
                StockItem it = dao.getStockItem(itemId);
                if (it == null) return;
                if ("out".equals(type) && qty > it.qty + 0.0001) {
                    Bg.ui(() -> {
                        if (!isFinishing() && !isDestroyed()) toast(R.string.stock_insufficient);
                    });
                    return;
                }
                StockMove m = new StockMove();
                m.itemId = itemId;
                m.type = type;
                m.qty = qty;
                m.date = moveDate[0];
                m.note = Fmt.clean(etNote.getText().toString());
                dao.insertStockMove(m);
                if ("out".equals(type)) it.qty = Math.max(0, it.qty - qty);
                else it.qty += qty;
                dao.updateStockItem(it);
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
        if (item == null) return;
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
        for (int i = 0; i < StockListActivity.CAT_KEYS.length; i++) {
            if (StockListActivity.CAT_KEYS[i].equals(item.category)) catIndex[0] = i;
        }
        actCat.setText(labels[catIndex[0]], false);
        actCat.setOnItemClickListener((p, v, pos, id) -> catIndex[0] = pos);
        etName.setText(item.name);
        etUnit.setText(item.unit == null ? "" : item.unit);
        etQty.setText(Fmt.num(item.qty));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.stock_edit)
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
            double qty = parseNumber(etQty);
            if (Double.isNaN(qty) || qty < 0) {
                tilQty.setError(getString(R.string.error_invalid_number));
                etQty.requestFocus();
                return;
            }
            String unit = Fmt.clean(etUnit.getText().toString());
            if (unit.isEmpty()) unit = "pcs";
            StockItem seed = new StockItem();
            seed.id = item.id;
            seed.name = name;
            seed.category = StockListActivity.CAT_KEYS[catIndex[0]];
            seed.unit = unit;
            seed.qty = qty;
            Bg.io(() -> {
                dao.updateStockItem(seed);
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
