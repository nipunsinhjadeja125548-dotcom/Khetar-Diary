package com.khetardiary.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.CropWithFarm;
import com.khetardiary.app.data.Farm;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.ReportData;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** List of crops: either all crops or the crops of one farm. */
public class CropListActivity extends BaseActivity {

    public static final String EXTRA_FARM_ID = "farmId";
    public static final String EXTRA_FARM_NAME = "farmName";

    private static class Row {
        CropWithFarm cwf;
        double net;
        double investment;
    }

    private int farmId;
    private String farmName;
    private SimpleAdapter<Row> adapter;
    private RecyclerView rvList;
    private View emptyView;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_crop_list);
        setupToolbar();

        farmId = getIntent().getIntExtra(EXTRA_FARM_ID, 0);
        farmName = getIntent().getStringExtra(EXTRA_FARM_NAME);
        if (farmId != 0 && !Fmt.isBlank(farmName)) {
            ((MaterialToolbar) findViewById(R.id.toolbar)).setTitle(getString(R.string.crops_of_farm, farmName));
        }

        rvList = findViewById(R.id.rvList);
        emptyView = findViewById(R.id.emptyView);
        tvEmpty = findViewById(R.id.tvEmpty);
        rvList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter<>(R.layout.item_crop, this::bindRow);
        rvList.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> onAddClicked());
    }

    private void onAddClicked() {
        Bg.io(() -> {
            List<Farm> farms = dao.getAllFarms();
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (farms.isEmpty()) {
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.crop_no_farm)
                            .setMessage(R.string.crop_no_farm_msg)
                            .setNegativeButton(R.string.cancel, null)
                            .setPositiveButton(R.string.dash_onboard_button, (d, w) ->
                                    startActivity(new Intent(this, AddFarmActivity.class)))
                            .show();
                } else {
                    Intent i = new Intent(this, AddCropActivity.class);
                    if (farmId != 0) i.putExtra(AddCropActivity.EXTRA_FARM_ID, farmId);
                    startActivity(i);
                }
            });
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            List<CropWithFarm> crops = farmId != 0 ? dao.getCropsByFarm(farmId) : dao.getAllCropsWithFarm();
            ReportData rd = ReportData.load(dao, null);
            Map<Integer, Double> netByCrop = new HashMap<>();
            Map<Integer, Double> invByCrop = new HashMap<>();
            for (ReportData.CropTotals t : rd.crops) {
                netByCrop.put(t.crop.id, t.net);
                invByCrop.put(t.crop.id, t.totalExpense);
            }
            List<Row> rows = new ArrayList<>();
            for (CropWithFarm c : crops) {
                Row r = new Row();
                r.cwf = c;
                Double n = netByCrop.get(c.crop.id);
                r.net = n == null ? 0 : n;
                Double inv = invByCrop.get(c.crop.id);
                r.investment = inv == null ? 0 : inv;
                rows.add(r);
            }
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.submit(rows);
                emptyView.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                rvList.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
                tvEmpty.setText(farmId != 0 ? R.string.crops_empty_farm : R.string.crops_empty);
            });
        });
    }

    private void bindRow(View v, Row row, int position) {
        Crop crop = row.cwf.crop;
        ((TextView) v.findViewById(R.id.tvAvatar)).setText(avatarLetter(crop.name));
        ((TextView) v.findViewById(R.id.tvName)).setText(crop.name);

        String meta = getString(R.string.crop_meta, Fmt.season(this, crop.season), Fmt.date(crop.startDate));
        if (!Fmt.isBlank(row.cwf.farmName)) meta = row.cwf.farmName + " • " + meta;
        ((TextView) v.findViewById(R.id.tvMeta)).setText(meta);

        TextView tvNet = v.findViewById(R.id.tvNet);
        tvNet.setText(getString(R.string.crop_net, Fmt.signedMoney(row.net)));
        tvNet.setTextColor(ContextCompat.getColor(this,
                row.net >= 0 ? R.color.amountIncome : R.color.amountExpense));

        TextView tvInvestment = v.findViewById(R.id.tvInvestment);
        tvInvestment.setText(getString(R.string.crop_investment, Fmt.money(row.investment)));

        v.setOnClickListener(x -> {
            Intent i = new Intent(this, CropDetailActivity.class);
            i.putExtra(CropDetailActivity.EXTRA_CROP_ID, crop.id);
            startActivity(i);
        });
        v.findViewById(R.id.btnEdit).setOnClickListener(x -> {
            Intent i = new Intent(this, AddCropActivity.class);
            i.putExtra(AddCropActivity.EXTRA_CROP_ID, crop.id);
            startActivity(i);
        });
        v.findViewById(R.id.btnDelete).setOnClickListener(x ->
                confirm(R.string.crop_delete_title, R.string.crop_delete_msg, () ->
                        Bg.io(() -> {
                            Crop dbCrop = dao.getCrop(crop.id);
                            if (dbCrop != null) dao.deleteCrop(dbCrop);
                            Bg.ui(() -> {
                                toast(R.string.deleted);
                                load();
                            });
                        })));
    }
}
