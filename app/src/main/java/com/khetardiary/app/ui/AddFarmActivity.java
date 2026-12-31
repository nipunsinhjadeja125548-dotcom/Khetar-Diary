package com.khetardiary.app.ui;

import android.os.Bundle;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.EditText;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Farm;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;

import java.util.ArrayList;
import java.util.List;

/** Add or edit a farm. */
public class AddFarmActivity extends BaseActivity {

    public static final String EXTRA_FARM_ID = "farmId";

    private int farmId;
    private Farm editing;
    private String[] unitKeys;
    private int unitIndex = 0;

    private TextInputLayout tilName, tilArea;
    private EditText etName, etArea, etVillage, etNote;
    private MaterialAutoCompleteTextView actUnit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_farm);
        setupToolbar();

        farmId = getIntent().getIntExtra(EXTRA_FARM_ID, 0);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(farmId == 0 ? R.string.farm_add : R.string.farm_edit);

        tilName = findViewById(R.id.tilName);
        tilArea = findViewById(R.id.tilArea);
        etName = findViewById(R.id.etName);
        etArea = findViewById(R.id.etArea);
        etVillage = findViewById(R.id.etVillage);
        etNote = findViewById(R.id.etNote);
        actUnit = findViewById(R.id.actUnit);

        unitKeys = Fmt.unitKeys();
        List<String> labels = new ArrayList<>();
        for (String k : unitKeys) labels.add(Fmt.unit(this, k));
        actUnit.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
        actUnit.setInputType(InputType.TYPE_NULL);
        actUnit.setOnItemClickListener((parent, view, position, id) -> unitIndex = position);
        actUnit.setText(labels.get(0), false);

        etName.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                save();
                return true;
            }
            return false;
        });

        findViewById(R.id.btnSave).setOnClickListener(v -> save());

        if (farmId != 0) {
            Bg.io(() -> {
                Farm f = dao.getFarm(farmId);
                Bg.ui(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (f == null) {
                        finish();
                        return;
                    }
                    editing = f;
                    etName.setText(f.name);
                    if (f.area > 0) etArea.setText(Fmt.num(f.area));
                    etVillage.setText(f.village == null ? "" : f.village);
                    etNote.setText(f.note == null ? "" : f.note);
                    int idx = 0;
                    for (int i = 0; i < unitKeys.length; i++) {
                        if (unitKeys[i].equals(f.unit)) idx = i;
                    }
                    unitIndex = idx;
                    actUnit.setText(Fmt.unit(this, unitKeys[idx]), false);
                });
            });
        }
    }

    private void save() {
        tilName.setError(null);
        tilArea.setError(null);

        String name = Fmt.clean(etName.getText().toString());
        if (name.isEmpty()) {
            tilName.setError(getString(R.string.farm_name_required));
            etName.requestFocus();
            return;
        }
        double area = 0;
        String areaStr = Fmt.clean(etArea.getText().toString());
        if (!areaStr.isEmpty()) {
            double v = parseNumber(etArea);
            if (Double.isNaN(v) || v < 0) {
                tilArea.setError(getString(R.string.error_invalid_number));
                etArea.requestFocus();
                return;
            }
            area = v;
        }

        Farm f = editing != null ? editing : new Farm();
        f.name = name;
        f.area = area;
        f.unit = unitKeys[unitIndex];
        f.village = Fmt.clean(etVillage.getText().toString());
        f.note = Fmt.clean(etNote.getText().toString());
        if (f.createdAt == 0) f.createdAt = System.currentTimeMillis();

        Bg.io(() -> {
            if (f.id == 0) dao.insertFarm(f);
            else dao.updateFarm(f);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                toast(R.string.saved);
                finish();
            });
        });
    }
}
