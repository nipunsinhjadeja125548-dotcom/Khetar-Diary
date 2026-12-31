package com.khetardiary.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.khetardiary.app.R;
import com.khetardiary.app.data.Farm;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.util.ArrayList;
import java.util.List;

/** List of all farms with crop counts, edit and delete. */
public class FarmListActivity extends BaseActivity {

    private static class Row {
        Farm farm;
        int crops;
    }

    private SimpleAdapter<Row> adapter;
    private RecyclerView rvList;
    private View emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_farm_list);
        setupToolbar();

        rvList = findViewById(R.id.rvList);
        emptyView = findViewById(R.id.emptyView);
        rvList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SimpleAdapter<>(R.layout.item_farm, this::bindRow);
        rvList.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v ->
                startActivity(new Intent(this, AddFarmActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            List<Farm> farms = dao.getAllFarms();
            List<Row> rows = new ArrayList<>();
            for (Farm f : farms) {
                Row r = new Row();
                r.farm = f;
                r.crops = dao.countCropsOfFarm(f.id);
                rows.add(r);
            }
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.submit(rows);
                emptyView.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                rvList.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
                ((TextView) findViewById(R.id.tvEmpty)).setText(R.string.farms_empty);
            });
        });
    }

    private void bindRow(View v, Row row, int position) {
        Farm f = row.farm;
        ((TextView) v.findViewById(R.id.tvAvatar)).setText(avatarLetter(f.name));
        ((TextView) v.findViewById(R.id.tvName)).setText(f.name);

        List<String> parts = new ArrayList<>();
        if (!Fmt.isBlank(f.village)) parts.add(f.village.trim());
        if (f.area > 0) {
            parts.add(getString(R.string.area_with_unit, Fmt.num(f.area), Fmt.unit(this, f.unit)));
        }
        String meta = parts.isEmpty() ? getString(R.string.farm_no_village) : TextUtils.join(" • ", parts);
        ((TextView) v.findViewById(R.id.tvMeta)).setText(meta);
        ((TextView) v.findViewById(R.id.tvCrops)).setText(getString(R.string.farm_crops_count, row.crops));

        v.setOnClickListener(x -> {
            Intent i = new Intent(this, CropListActivity.class);
            i.putExtra(CropListActivity.EXTRA_FARM_ID, f.id);
            i.putExtra(CropListActivity.EXTRA_FARM_NAME, f.name);
            startActivity(i);
        });
        v.findViewById(R.id.btnEdit).setOnClickListener(x -> {
            Intent i = new Intent(this, AddFarmActivity.class);
            i.putExtra(AddFarmActivity.EXTRA_FARM_ID, f.id);
            startActivity(i);
        });
        v.findViewById(R.id.btnDelete).setOnClickListener(x ->
                confirm(R.string.farm_delete_title, R.string.farm_delete_msg, () ->
                        Bg.io(() -> {
                            Farm dbFarm = dao.getFarm(f.id);
                            if (dbFarm != null) dao.deleteFarm(dbFarm);
                            Bg.ui(() -> {
                                toast(R.string.deleted);
                                load();
                            });
                        })));
    }
}
