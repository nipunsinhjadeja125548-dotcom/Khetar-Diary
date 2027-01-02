package com.khetardiary.app.ui;

import androidx.appcompat.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Reminder;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Prefs;
import com.khetardiary.app.util.ReminderScheduler;
import com.khetardiary.app.util.ThemeHelper;

/** Language, theme, PIN lock, backup shortcut, reset data and about. */
public class SettingsActivity extends BaseActivity {

    private boolean binding;
    private TextView tvPinStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        setupToolbar();

        RadioGroup rgLanguage = findViewById(R.id.rgLanguage);
        RadioGroup rgTheme = findViewById(R.id.rgTheme);
        TextView tvVersion = findViewById(R.id.tvVersion);
        tvPinStatus = findViewById(R.id.tvPinStatus);

        // ---- initial state
        binding = true;
        String langNow = Prefs.getLanguage(this);
        int langId = "gu".equals(langNow) ? R.id.rbGujarati
                : "hi".equals(langNow) ? R.id.rbHindi
                : "mr".equals(langNow) ? R.id.rbMarathi : R.id.rbEnglish;
        ((android.widget.RadioButton) findViewById(langId)).setChecked(true);
        int theme = Prefs.getTheme(this);
        int themeId = theme == Prefs.THEME_LIGHT ? R.id.rbThemeLight
                : theme == Prefs.THEME_DARK ? R.id.rbThemeDark : R.id.rbThemeSystem;
        ((android.widget.RadioButton) findViewById(themeId)).setChecked(true);
        binding = false;

        // ---- language
        rgLanguage.setOnCheckedChangeListener((group, checkedId) -> {
            if (binding) return;
            String lang = checkedId == R.id.rbGujarati ? "gu"
                    : checkedId == R.id.rbHindi ? "hi"
                    : checkedId == R.id.rbMarathi ? "mr" : "en";
            if (lang.equals(Prefs.getLanguage(this))) return;
            Prefs.setLanguage(this, lang);
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finishAffinity();
        });

        // ---- theme
        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            if (binding) return;
            int mode = checkedId == R.id.rbThemeLight ? Prefs.THEME_LIGHT
                    : checkedId == R.id.rbThemeDark ? Prefs.THEME_DARK : Prefs.THEME_SYSTEM;
            if (mode == Prefs.getTheme(this)) return;
            Prefs.setTheme(this, mode);
            ThemeHelper.apply(this);
        });

        // ---- PIN lock
        findViewById(R.id.rowPin).setOnClickListener(v -> onPinRow());

        // ---- data
        findViewById(R.id.rowBackup).setOnClickListener(v ->
                startActivity(new Intent(this, BackupRestoreActivity.class)));
        findViewById(R.id.rowReset).setOnClickListener(v ->
                confirm(R.string.settings_reset_title, R.string.settings_reset_msg, R.string.delete, () ->
                        Bg.io(() -> {
                            for (Reminder r : dao.getAllReminders()) {
                                ReminderScheduler.cancel(getApplicationContext(), r.id);
                            }
                            db.runInTransaction(() -> dao.clearAll());
                            Bg.ui(() -> {
                                if (isFinishing() || isDestroyed()) return;
                                toast(R.string.settings_reset_done);
                            });
                        })));

        // ---- version
        String version = "";
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            version = pi.versionName == null ? "" : pi.versionName;
        } catch (Exception ignored) {
        }
        tvVersion.setText(getString(R.string.settings_version, version));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPinStatus();
    }

    private void refreshPinStatus() {
        if (tvPinStatus != null) {
            tvPinStatus.setText(Prefs.hasPin(this) ? R.string.settings_pin_on : R.string.settings_pin_off);
        }
    }

    private void onPinRow() {
        if (!Prefs.hasPin(this)) {
            showPinDialog(false, false);
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.settings_pin)
                .setItems(new String[]{getString(R.string.pin_action_change), getString(R.string.pin_action_remove)},
                        (d, which) -> {
                            if (which == 0) showPinDialog(true, false);
                            else showPinDialog(false, true);
                        })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** One small numeric password field for the PIN dialogs. */
    private EditText pinField(int hintRes) {
        EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        et.setHint(hintRes);
        et.setSingleLine(true);
        et.setTextSize(18);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        int m = Math.round(8 * getResources().getDisplayMetrics().density);
        lp.setMargins(m, m, m, 0);
        et.setLayoutParams(lp);
        return et;
    }

    /**
     * @param askCurrent true when a PIN already exists and must be verified first
     * @param removeOnly true to remove the PIN (asks only current PIN)
     */
    private void showPinDialog(boolean askCurrent, boolean removeOnly) {
        final boolean hasPin = Prefs.hasPin(this);
        if (hasPin && !askCurrent && !removeOnly) askCurrent = true;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(8 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, 0);

        final EditText etCurrent = (hasPin && (askCurrent || removeOnly)) ? pinField(R.string.pin_enter_current) : null;
        final EditText etNew = removeOnly ? null : pinField(R.string.pin_enter_new);
        final EditText etConfirm = removeOnly ? null : pinField(R.string.pin_confirm);
        if (etCurrent != null) box.addView(etCurrent);
        if (etNew != null) box.addView(etNew);
        if (etConfirm != null) box.addView(etConfirm);

        int titleRes = removeOnly ? R.string.pin_disable_title
                : (hasPin ? R.string.pin_change_title : R.string.pin_set_title);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(titleRes)
                .setView(box)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (etCurrent != null) {
                String cur = etCurrent.getText().toString().trim();
                if (cur.length() != 4) {
                    etCurrent.setError(getString(R.string.pin_format));
                    return;
                }
                if (!Prefs.checkPin(this, cur)) {
                    etCurrent.setError(getString(R.string.pin_wrong));
                    return;
                }
            }
            if (removeOnly) {
                Prefs.clearPin(this);
                dialog.dismiss();
                refreshPinStatus();
                toast(R.string.pin_removed_done);
                return;
            }
            String pin = etNew.getText().toString().trim();
            String again = etConfirm.getText().toString().trim();
            if (pin.length() != 4) {
                etNew.setError(getString(R.string.pin_format));
                return;
            }
            if (!pin.equals(again)) {
                etConfirm.setError(getString(R.string.pin_mismatch));
                return;
            }
            Prefs.setPin(this, pin);
            Prefs.setBackgroundAt(this, 0);
            dialog.dismiss();
            refreshPinStatus();
            toast(hasPin ? R.string.pin_changed_done : R.string.pin_set_done);
        }));
        dialog.show();
    }
}
