package com.khetardiary.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.inputmethod.EditorInfo;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.util.Prefs;

/**
 * Asks for the 4-digit app PIN.
 * Opened from Splash (goMain = true) or as a lock overlay when the app returns from background.
 * On success it opens the dashboard (goMain) or simply closes to reveal the previous screen.
 */
public class PinLockActivity extends BaseActivity {

    public static final String EXTRA_GO_MAIN = "goMain";

    private TextInputLayout tilPin;
    private TextInputEditText etPin;
    private android.widget.TextView tvPinError;
    private boolean goMain;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        goMain = getIntent().getBooleanExtra(EXTRA_GO_MAIN, false);
        if (!Prefs.hasPin(this)) {
            if (goMain) openMain();
            else finish();
            return;
        }
        setContentView(R.layout.activity_pin_lock);

        tilPin = findViewById(R.id.tilPin);
        etPin = findViewById(R.id.etPin);
        tvPinError = findViewById(R.id.tvPinError);
        MaterialButton btnUnlock = findViewById(R.id.btnUnlock);

        etPin.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tvPinError.setVisibility(android.view.View.GONE);
                tilPin.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        etPin.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                tryUnlock();
                return true;
            }
            return false;
        });
        btnUnlock.setOnClickListener(v -> tryUnlock());
        etPin.requestFocus();
    }

    @Override
    public void onBackPressed() {
        // Do not reveal whatever is behind the lock screen.
        moveTaskToBack(true);
    }

    private void tryUnlock() {
        String pin = etPin.getText() == null ? "" : etPin.getText().toString().trim();
        if (pin.length() != 4) {
            showError(R.string.pin_format);
            return;
        }
        if (Prefs.checkPin(this, pin)) {
            Prefs.setBackgroundAt(this, 0);
            if (goMain) openMain();
            else finish();
        } else {
            etPin.setText(""); // clears the error via the watcher, so show it afterwards
            showError(R.string.pin_wrong);
        }
    }

    /** Shown above the field so it stays visible while the keyboard is open. */
    private void showError(int res) {
        tvPinError.setText(res);
        tvPinError.setVisibility(android.view.View.VISIBLE);
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
