package com.khetardiary.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Farm;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.ReportData;

/** Hub screen for one crop: summary and shortcuts to everything related to it. */
public class CropDetailActivity extends BaseActivity {

    public static final String EXTRA_CROP_ID = "cropId";

    private int cropId;
    private Crop crop;

    private TextView tvCropName, tvCropMeta, tvIncome, tvExpense, tvNet, tvWages, tvExpensesSub, tvIncomeSub, tvBudget;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_crop_detail);
        setupToolbar();

        cropId = getIntent().getIntExtra(EXTRA_CROP_ID, 0);
        tvCropName = findViewById(R.id.tvCropName);
        tvCropMeta = findViewById(R.id.tvCropMeta);
        tvIncome = findViewById(R.id.tvIncome);
        tvExpense = findViewById(R.id.tvExpense);
        tvNet = findViewById(R.id.tvNet);
        tvWages = findViewById(R.id.tvWages);
        tvExpensesSub = findViewById(R.id.tvExpensesSub);
        tvIncomeSub = findViewById(R.id.tvIncomeSub);
        tvBudget = findViewById(R.id.tvBudget);
        tvBudget.setOnClickListener(v -> {
            Intent i = new Intent(this, AddCropActivity.class);
            i.putExtra(AddCropActivity.EXTRA_CROP_ID, cropId);
            startActivity(i);
        });

        findViewById(R.id.rowExpenses).setOnClickListener(v -> {
            Intent i = new Intent(this, TransactionListActivity.class);
            i.putExtra(TransactionListActivity.EXTRA_MODE, TransactionListActivity.MODE_EXPENSE);
            i.putExtra(TransactionListActivity.EXTRA_CROP_ID, cropId);
            startActivity(i);
        });
        findViewById(R.id.rowIncome).setOnClickListener(v -> {
            Intent i = new Intent(this, TransactionListActivity.class);
            i.putExtra(TransactionListActivity.EXTRA_MODE, TransactionListActivity.MODE_INCOME);
            i.putExtra(TransactionListActivity.EXTRA_CROP_ID, cropId);
            startActivity(i);
        });
        findViewById(R.id.rowLabour).setOnClickListener(v -> {
            Intent i = new Intent(this, LabourActivity.class);
            i.putExtra(LabourActivity.EXTRA_TAB, 1);
            i.putExtra(LabourActivity.EXTRA_CROP_ID, cropId);
            startActivity(i);
        });
        findViewById(R.id.rowPhotos).setOnClickListener(v -> {
            Intent i = new Intent(this, PhotoNotesActivity.class);
            i.putExtra(PhotoNotesActivity.EXTRA_CROP_ID, cropId);
            startActivity(i);
        });
        findViewById(R.id.rowBhagiya).setOnClickListener(v -> {
            Intent i = new Intent(this, ReportActivity.class);
            i.putExtra(ReportActivity.EXTRA_CROP_ID, cropId);
            startActivity(i);
        });
        findViewById(R.id.rowAddReminder).setOnClickListener(v -> {
            Intent i = new Intent(this, AddReminderActivity.class);
            i.putExtra(AddReminderActivity.EXTRA_CROP_ID, cropId);
            startActivity(i);
        });
        findViewById(R.id.rowReport).setOnClickListener(v -> {
            Intent i = new Intent(this, ReportActivity.class);
            i.putExtra(ReportActivity.EXTRA_CROP_ID, cropId);
            startActivity(i);
        });

        findViewById(R.id.btnEditCrop).setOnClickListener(v -> {
            Intent i = new Intent(this, AddCropActivity.class);
            i.putExtra(AddCropActivity.EXTRA_CROP_ID, cropId);
            startActivity(i);
        });
        findViewById(R.id.btnDeleteCrop).setOnClickListener(v ->
                confirm(R.string.crop_delete_title, R.string.crop_delete_msg, () ->
                        Bg.io(() -> {
                            Crop c = dao.getCrop(cropId);
                            if (c != null) dao.deleteCrop(c);
                            Bg.ui(() -> {
                                toast(R.string.deleted);
                                finish();
                            });
                        })));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            Crop c = dao.getCrop(cropId);
            if (c == null) {
                Bg.ui(() -> {
                    if (!isFinishing()) finish();
                });
                return;
            }
            Farm farm = dao.getFarm(c.farmId);
            ReportData rd = ReportData.load(dao, cropId);
            int expCount = dao.countExpensesOfCrop(cropId);
            int incCount = dao.countIncomesOfCrop(cropId);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                bind(c, farm, rd, expCount, incCount);
            });
        });
    }

    private void bind(Crop c, Farm farm, ReportData rd, int expCount, int incCount) {
        crop = c;
        ((MaterialToolbar) findViewById(R.id.toolbar)).setTitle(c.name);
        tvCropName.setText(c.name);
        String meta = getString(R.string.crop_meta, Fmt.season(this, c.season), Fmt.date(c.startDate));
        if (farm != null && !Fmt.isBlank(farm.name)) meta = farm.name + " • " + meta;
        tvCropMeta.setText(meta);

        tvIncome.setText(Fmt.money(rd.income));
        tvExpense.setText(Fmt.money(rd.totalExpense));
        tvNet.setText(Fmt.signedMoney(rd.net));
        tvNet.setTextColor(ContextCompat.getColor(this,
                rd.net >= 0 ? R.color.amountIncome : R.color.amountExpense));
        tvWages.setText(getString(R.string.detail_wages_short, Fmt.money(rd.wages)));
        tvExpensesSub.setText(getString(R.string.detail_entries, expCount));
        tvIncomeSub.setText(getString(R.string.detail_entries, incCount));

        if (c.budget > 0) {
            double pct = rd.totalExpense * 100.0 / c.budget;
            String txt = getString(R.string.crop_budget_used, Fmt.money(c.budget),
                    Fmt.money(rd.totalExpense), Fmt.percent(pct));
            if (rd.totalExpense > c.budget) txt += " • " + getString(R.string.crop_budget_over);
            tvBudget.setText(txt);
            tvBudget.setVisibility(TextView.VISIBLE);
        } else {
            tvBudget.setText(R.string.crop_budget);
            tvBudget.setVisibility(TextView.VISIBLE);
        }
    }
}
