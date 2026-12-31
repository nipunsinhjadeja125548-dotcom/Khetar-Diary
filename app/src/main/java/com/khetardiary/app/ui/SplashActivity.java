package com.khetardiary.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.google.android.material.button.MaterialButton;
import com.khetardiary.app.R;
import com.khetardiary.app.util.Prefs;

/** Branded splash screen. First launch also asks for the app language. */
public class SplashActivity extends BaseActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean navigated;
    private String selected;

    private final Runnable goMain = this::openMain;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        View langBox = findViewById(R.id.langBox);
        MaterialButton btnEnglish = findViewById(R.id.btnEnglish);
        MaterialButton btnGujarati = findViewById(R.id.btnGujarati);
        MaterialButton btnContinue = findViewById(R.id.btnContinue);

        if (Prefs.hasLanguage(this)) {
            langBox.setVisibility(View.GONE);
            handler.postDelayed(goMain, 650);
            return;
        }

        selected = "en";
        updateSelection(btnEnglish, btnGujarati);
        btnEnglish.setOnClickListener(v -> {
            selected = "en";
            updateSelection(btnEnglish, btnGujarati);
        });
        btnGujarati.setOnClickListener(v -> {
            selected = "gu";
            updateSelection(btnEnglish, btnGujarati);
        });
        btnContinue.setOnClickListener(v -> {
            Prefs.setLanguage(this, selected);
            openMain();
        });
    }

    private void updateSelection(MaterialButton en, MaterialButton gu) {
        en.setAlpha("en".equals(selected) ? 1f : 0.55f);
        gu.setAlpha("gu".equals(selected) ? 1f : 0.55f);
    }

    private void openMain() {
        if (navigated || isFinishing()) return;
        navigated = true;
        if (Prefs.hasPin(this)) {
            Intent i = new Intent(this, PinLockActivity.class);
            i.putExtra(PinLockActivity.EXTRA_GO_MAIN, true);
            startActivity(i);
        } else {
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(goMain);
        super.onDestroy();
    }
}
