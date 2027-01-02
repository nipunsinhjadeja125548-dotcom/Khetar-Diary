package com.khetardiary.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.khetardiary.app.util.LocaleHelper;

/** Entry point for launcher shortcuts and home-screen widget taps. */
public class ShortcutActivity extends AppCompatActivity {

    public static final String EXTRA_DEST = "dest";

    @Override
    protected void attachBaseContext(android.content.Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String dest = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_DEST);
        try {
            if ("expense".equals(dest)) {
                Intent i = new Intent(this, TransactionEditActivity.class);
                i.putExtra(TransactionEditActivity.EXTRA_MODE, "expense");
                startActivity(i);
            } else if ("income".equals(dest)) {
                Intent i = new Intent(this, TransactionEditActivity.class);
                i.putExtra(TransactionEditActivity.EXTRA_MODE, "income");
                startActivity(i);
            } else if ("report".equals(dest)) {
                startActivity(new Intent(this, ReportActivity.class));
            } else if ("labour".equals(dest)) {
                startActivity(new Intent(this, LabourActivity.class));
            } else {
                startActivity(new Intent(this, MainActivity.class));
            }
        } catch (Exception ignored) {
        }
        finish();
    }
}
