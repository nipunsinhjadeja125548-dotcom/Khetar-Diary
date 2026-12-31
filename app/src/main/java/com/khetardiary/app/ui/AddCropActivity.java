package com.khetardiary.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.EditText;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Farm;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Fmt;

import java.util.ArrayList;
import java.util.List;

/** Add or edit a crop / season. */
public class AddCropActivity extends BaseActivity {

    public static final String EXTRA_CROP_ID = "cropId";
    public static final String EXTRA_FARM_ID = "farmId";

    private int cropId;
    private int initialFarmId;
    private Crop editing;
    private List<Farm> farms = new ArrayList<>();
    private int selectedFarmIndex = -1;
    private String[] seasonKeys;
    private int seasonIndex = 0;
    private long startDate;

    private TextInputLayout tilName;
    private EditText etName, etStartDate;
    private MaterialAutoCompleteTextView actFarm, actSeason;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_crop);
        setupToolbar();

        cropId = getIntent().getIntExtra(EXTRA_CROP_ID, 0);
        initialFarmId = getIntent().getIntExtra(EXTRA_FARM_ID, 0);
        ((MaterialToolbar) findViewById(R.id.toolbar)).setTitle(cropId == 0 ? R.string.crop_add : R.string.crop_edit);

        tilName = findViewById(R.id.tilName);
        etName = findViewById(R.id.etName);
        etStartDate = findViewById(R.id.etStartDate);
        actFarm = findViewById(R.id.actFarm);
        actSeason = findViewById(R.id.actSeason);

        startDate = Dates.today();
        etStartDate.setText(Fmt.date(startDate));
        etStartDate.setOnClickListener(v -> Dates.pickDate(this, startDate, ms -> {
            startDate = Dates.normalize(ms);
            etStartDate.setText(Fmt.date(startDate));
        }));

        seasonKeys = Fmt.seasonKeys();
        List<String> seasonLabels = new ArrayList<>();
        for (String k : seasonKeys) seasonLabels.add(Fmt.season(this, k));
        actSeason.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, seasonLabels));
        actSeason.setInputType(InputType.TYPE_NULL);
        actSeason.setOnItemClickListener((p, v, pos, id) -> seasonIndex = pos);
        actSeason.setText(seasonLabels.get(0), false);

        actFarm.setInputType(InputType.TYPE_NULL);
        actFarm.setOnItemClickListener((p, v, pos, id) -> selectedFarmIndex = pos);

        findViewById(R.id.btnSave).setOnClickListener(v -> save());

        loadInitial();
    }

    private void loadInitial() {
        Bg.io(() -> {
            List<Farm> fs = dao.getAllFarms();
            Crop c = cropId != 0 ? dao.getCrop(cropId) : null;
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                farms = fs;
                if (cropId != 0 && c == null) {
                    finish();
                    return;
                }
                if (farms.isEmpty()) {
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.crop_no_farm)
                            .setMessage(R.string.crop_no_farm_msg)
                            .setCancelable(false)
                            .setNegativeButton(R.string.cancel, (d, w) -> finish())
                            .setPositiveButton(R.string.dash_onboard_button, (d, w) -> {
                                startActivity(new Intent(this, AddFarmActivity.class));
                                finish();
                            })
                            .show();
                    return;
                }

                List<String> farmLabels = new ArrayList<>();
                for (Farm f : farms) farmLabels.add(f.name);
                actFarm.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, farmLabels));

                if (c != null) {
                    editing = c;
                    etName.setText(c.name);
                    if (c.startDate > 0) {
                        startDate = Dates.normalize(c.startDate);
                        etStartDate.setText(Fmt.date(startDate));
                    }
                    for (int i = 0; i < seasonKeys.length; i++) {
                        if (seasonKeys[i].equals(c.season)) seasonIndex = i;
                    }
                    for (int i = 0; i < farms.size(); i++) {
                        if (farms.get(i).id == c.farmId) selectedFarmIndex = i;
                    }
                } else if (initialFarmId != 0) {
                    for (int i = 0; i < farms.size(); i++) {
                        if (farms.get(i).id == initialFarmId) selectedFarmIndex = i;
                    }
                }
                if (selectedFarmIndex < 0) selectedFarmIndex = 0;
                actFarm.setText(farmLabels.get(selectedFarmIndex), false);
                actSeason.setText(Fmt.season(this, seasonKeys[seasonIndex]), false);
            });
        });
    }

    private void save() {
        tilName.setError(null);
        String name = Fmt.clean(etName.getText().toString());
        if (name.isEmpty()) {
            tilName.setError(getString(R.string.crop_name_required));
            etName.requestFocus();
            return;
        }
        if (farms.isEmpty() || selectedFarmIndex < 0 || selectedFarmIndex >= farms.size()) {
            toast(R.string.crop_farm_required);
            return;
        }

        Crop c = editing != null ? editing : new Crop();
        c.name = name;
        c.farmId = farms.get(selectedFarmIndex).id;
        c.season = seasonKeys[seasonIndex];
        c.startDate = startDate;

        Bg.io(() -> {
            if (c.id == 0) dao.insertCrop(c);
            else dao.updateCrop(c);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                toast(R.string.saved);
                finish();
            });
        });
    }
}
