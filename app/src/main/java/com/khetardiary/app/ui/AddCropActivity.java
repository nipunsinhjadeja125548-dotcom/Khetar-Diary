package com.khetardiary.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Farm;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.CropTemplates;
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

    private TextInputLayout tilName, tilBudget;
    private EditText etName, etStartDate, etBudget;
    private TextView tvBudgetSuggest;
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
        tilBudget = findViewById(R.id.tilBudget);
        etName = findViewById(R.id.etName);
        etStartDate = findViewById(R.id.etStartDate);
        etBudget = findViewById(R.id.etBudget);
        tvBudgetSuggest = findViewById(R.id.tvBudgetSuggest);
        actFarm = findViewById(R.id.actFarm);
        actSeason = findViewById(R.id.actSeason);

        etName.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { updateBudgetSuggestion(); }
        });
        tvBudgetSuggest.setOnClickListener(v -> {
            if (tvBudgetSuggest.getTag() instanceof Double) {
                double v2 = (Double) tvBudgetSuggest.getTag();
                if (v2 > 0) etBudget.setText(Fmt.num(v2));
            }
        });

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
        actFarm.setOnItemClickListener((p, v, pos, id) -> {
            selectedFarmIndex = pos;
            updateBudgetSuggestion();
        });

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
                if (c != null && c.budget > 0) etBudget.setText(Fmt.num(c.budget));
                updateBudgetSuggestion();
            });
        });
    }

    private void updateBudgetSuggestion() {
        if (tvBudgetSuggest == null || farms.isEmpty()) return;
        if (selectedFarmIndex < 0 || selectedFarmIndex >= farms.size()) {
            tvBudgetSuggest.setVisibility(TextView.GONE);
            return;
        }
        Farm farm = farms.get(selectedFarmIndex);
        String name = etName.getText() == null ? "" : etName.getText().toString();
        double suggested = CropTemplates.suggestedBudget(name, farm);
        if (suggested <= 0) {
            tvBudgetSuggest.setVisibility(TextView.GONE);
            return;
        }
        double acres = CropTemplates.toAcres(farm.area, farm.unit);
        double perAcre = CropTemplates.budgetPerAcre(name);
        tvBudgetSuggest.setTag(suggested);
        tvBudgetSuggest.setText(getString(R.string.crop_budget_suggest,
                Fmt.money(suggested), Fmt.money(perAcre), Fmt.num(acres)));
        tvBudgetSuggest.setVisibility(TextView.VISIBLE);
    }

    private void save() {
        tilName.setError(null);
        tilBudget.setError(null);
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

        double budget = 0;
        if (!Fmt.clean(etBudget.getText().toString()).isEmpty()) {
            budget = parseNumber(etBudget);
            if (Double.isNaN(budget) || budget < 0) {
                tilBudget.setError(getString(R.string.error_invalid_amount));
                etBudget.requestFocus();
                return;
            }
        }

        Crop c = editing != null ? editing : new Crop();
        c.name = name;
        c.farmId = farms.get(selectedFarmIndex).id;
        c.season = seasonKeys[seasonIndex];
        c.startDate = startDate;
        c.budget = budget;

        Bg.io(() -> {
            if (c.id == 0) {
                long newId = dao.insertCrop(c);
                c.id = (int) newId;
                CropTemplates.generateDefaultTasks(this, dao, c);
            } else {
                dao.updateCrop(c);
            }
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                toast(R.string.saved);
                finish();
            });
        });
    }
}
