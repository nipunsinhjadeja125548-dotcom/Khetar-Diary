package com.khetardiary.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.khetardiary.app.R;
import com.khetardiary.app.data.AppDatabase;
import com.khetardiary.app.data.KhetarDao;
import com.khetardiary.app.util.LocaleHelper;
import com.khetardiary.app.util.ThemeHelper;

/** Common base for all screens: locale, theme, database access and small UI helpers. */
public abstract class BaseActivity extends AppCompatActivity {

    public static final String FILE_PROVIDER_AUTHORITY = "com.khetardiary.app.fileprovider";

    protected AppDatabase db;
    protected KhetarDao dao;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        ThemeHelper.apply(this);
        super.onCreate(savedInstanceState);
        db = AppDatabase.get(this);
        dao = db.dao();
    }

    /** Tints the navigation icon of R.id.toolbar so it stays visible in dark mode and finishes on click. */
    protected void setupToolbar() {
        MaterialToolbar tb = findViewById(R.id.toolbar);
        if (tb == null) return;
        if (tb.getNavigationIcon() != null) {
            tb.setNavigationIconTint(themeColor(com.google.android.material.R.attr.colorOnSurface));
        }
        tb.setNavigationOnClickListener(v -> finish());
    }

    protected int themeColor(int attr) {
        TypedValue tv = new TypedValue();
        if (getTheme().resolveAttribute(attr, tv, true)) {
            if (tv.resourceId != 0) {
                return ContextCompat.getColor(this, tv.resourceId);
            }
            return tv.data;
        }
        return 0xFF000000;
    }

    protected int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    protected void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    protected void toast(@StringRes int res) {
        Toast.makeText(this, res, Toast.LENGTH_SHORT).show();
    }

    protected void toastLong(@StringRes int res) {
        Toast.makeText(this, res, Toast.LENGTH_LONG).show();
    }

    protected void confirm(@StringRes int title, @StringRes int msg, Runnable onYes) {
        confirm(title, msg, R.string.delete, onYes);
    }

    protected void confirm(@StringRes int title, @StringRes int msg, @StringRes int positive, Runnable onYes) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(msg)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(positive, (d, w) -> onYes.run())
                .show();
    }

    /** First letter of a name in upper case, used for avatar circles. */
    protected static String avatarLetter(String name) {
        if (name == null) return "?";
        String t = name.trim();
        if (t.isEmpty()) return "?";
        return t.substring(0, 1).toUpperCase();
    }

    /** Parses a decimal number from an EditText; returns NaN when empty or invalid. */
    protected static double parseNumber(EditText et) {
        if (et == null || et.getText() == null) return Double.NaN;
        String s = et.getText().toString().trim().replace(",", "");
        if (s.isEmpty()) return Double.NaN;
        try {
            double v = Double.parseDouble(s);
            if (Double.isNaN(v) || Double.isInfinite(v)) return Double.NaN;
            return v;
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    protected static void bindText(TextView tv, CharSequence text) {
        tv.setText(text);
    }

    protected static void tintText(TextView tv, int color) {
        tv.setTextColor(color);
        tv.setCompoundDrawableTintList(ColorStateList.valueOf(color));
    }

    protected static void setVisible(View v, boolean visible) {
        v.setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
