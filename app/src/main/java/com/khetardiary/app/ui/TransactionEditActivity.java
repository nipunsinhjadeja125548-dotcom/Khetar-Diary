package com.khetardiary.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;

import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Expense;
import com.khetardiary.app.data.Income;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.LocaleHelper;
import com.khetardiary.app.util.VoiceParser;

import java.util.ArrayList;
import java.util.List;

/** Add or edit an expense (with voice entry) or an income / sale entry. */
public class TransactionEditActivity extends BaseActivity {

    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_CROP_ID = "cropId";
    public static final String EXTRA_ID = "id";

    private static final int REQ_MIC = 101;

    private boolean isExpense;
    private int prefillCropId;
    private int editId;

    private List<Crop> crops = new ArrayList<>();
    private int selectedCropIndex = -1;
    private String[] typeKeys;
    private int selectedTypeIndex = 0;
    private long date;
    private Expense editingExpense;
    private Income editingIncome;

    private TextInputLayout tilCrop, tilType, tilAmount;
    private MaterialAutoCompleteTextView actCrop, actType;
    private MaterialButtonToggleGroup togglePayment;
    private boolean paymentPaid = true;
    private View boxIncome, boxVoice;
    private EditText etQuantity, etRate, etAmount, etDate, etNote;
    private TextViewHolder voiceHolder;

    /** Small holder to keep the voice hint TextView typed. */
    private static class TextViewHolder {
        android.widget.TextView tv;
    }

    private android.widget.TextView tvVoiceHint;
    private MaterialButton btnSpeak;
    private SpeechRecognizer recognizer;
    private boolean listening;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_edit);
        setupToolbar();

        String mode = getIntent().getStringExtra(EXTRA_MODE);
        isExpense = !"income".equals(mode);
        prefillCropId = getIntent().getIntExtra(EXTRA_CROP_ID, 0);
        editId = getIntent().getIntExtra(EXTRA_ID, 0);

        ((MaterialToolbar) findViewById(R.id.toolbar)).setTitle(
                isExpense ? (editId == 0 ? R.string.expense_add : R.string.expense_edit)
                        : (editId == 0 ? R.string.income_add : R.string.income_edit));

        tilCrop = findViewById(R.id.tilCrop);
        tilType = findViewById(R.id.tilType);
        tilAmount = findViewById(R.id.tilAmount);
        actCrop = findViewById(R.id.actCrop);
        actType = findViewById(R.id.actType);
        boxIncome = findViewById(R.id.boxIncome);
        boxVoice = findViewById(R.id.boxVoice);
        etQuantity = findViewById(R.id.etQuantity);
        etRate = findViewById(R.id.etRate);
        etAmount = findViewById(R.id.etAmount);
        etDate = findViewById(R.id.etDate);
        etNote = findViewById(R.id.etNote);
        tvVoiceHint = findViewById(R.id.tvVoiceHint);
        btnSpeak = findViewById(R.id.btnSpeak);
        togglePayment = findViewById(R.id.togglePayment);

        togglePayment.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) paymentPaid = checkedId == R.id.btnPaid;
        });

        boxIncome.setVisibility(isExpense ? View.GONE : View.VISIBLE);
        boxVoice.setVisibility(isExpense ? View.VISIBLE : View.GONE);
        tilType.setVisibility(isExpense ? View.VISIBLE : View.GONE);
        TextInputLayout tilNote = findViewById(R.id.tilNote);
        tilNote.setPlaceholderText(getString(isExpense ? R.string.tx_note_hint : R.string.tx_income_note_hint));

        date = Dates.today();
        etDate.setText(Fmt.date(date));
        etDate.setOnClickListener(v -> Dates.pickDate(this, date, ms -> {
            date = Dates.normalize(ms);
            etDate.setText(Fmt.date(date));
        }));

        typeKeys = Fmt.expenseTypeKeys();
        List<String> typeLabels = new ArrayList<>();
        for (String k : typeKeys) typeLabels.add(Fmt.expenseType(this, k));
        actType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, typeLabels));
        actType.setInputType(InputType.TYPE_NULL);
        actType.setOnItemClickListener((p, v, pos, id) -> selectedTypeIndex = pos);
        actType.setText(typeLabels.get(0), false);

        actCrop.setInputType(InputType.TYPE_NULL);
        actCrop.setOnItemClickListener((p, v, pos, id) -> selectedCropIndex = pos);

        if (!isExpense) {
            TextWatcher amountWatcher = new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    recalcIncomeAmount();
                }
            };
            etQuantity.addTextChangedListener(amountWatcher);
            etRate.addTextChangedListener(amountWatcher);
        }

        btnSpeak.setOnClickListener(v -> onSpeakClicked());
        findViewById(R.id.btnSave).setOnClickListener(v -> save());

        loadInitial();
    }

    private void recalcIncomeAmount() {
        double q = parseNumber(etQuantity);
        double r = parseNumber(etRate);
        if (!Double.isNaN(q) && !Double.isNaN(r) && q > 0 && r > 0) {
            etAmount.setText(Fmt.num(q * r));
        }
    }

    private void loadInitial() {
        Bg.io(() -> {
            List<Crop> cs = dao.getAllCropsPlain();
            Expense e = null;
            Income inc = null;
            if (editId != 0) {
                if (isExpense) e = dao.getExpense(editId);
                else inc = dao.getIncome(editId);
            }
            final Expense fe = e;
            final Income finc = inc;
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                crops = cs;
                if (editId != 0 && fe == null && finc == null) {
                    finish();
                    return;
                }
                if (crops.isEmpty() && editId == 0) {
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.tx_no_crop)
                            .setMessage(R.string.tx_no_crop_msg)
                            .setCancelable(false)
                            .setNegativeButton(R.string.cancel, (d, w) -> finish())
                            .setPositiveButton(R.string.crop_add, (d, w) -> {
                                startActivity(new Intent(this, AddCropActivity.class));
                                finish();
                            })
                            .show();
                    return;
                }

                List<String> labels = new ArrayList<>();
                for (Crop c : crops) labels.add(c.name);
                actCrop.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));

                int wantCropId = 0;
                if (fe != null) {
                    wantCropId = fe.cropId;
                } else if (finc != null) {
                    wantCropId = finc.cropId;
                } else if (prefillCropId != 0) {
                    wantCropId = prefillCropId;
                }
                selectedCropIndex = 0;
                for (int i = 0; i < crops.size(); i++) {
                    if (crops.get(i).id == wantCropId) selectedCropIndex = i;
                }
                if (!labels.isEmpty()) actCrop.setText(labels.get(selectedCropIndex), false);

                if (fe != null) {
                    editingExpense = fe;
                    etAmount.setText(Fmt.num(fe.amount));
                    date = Dates.normalize(fe.date);
                    etDate.setText(Fmt.date(date));
                    etNote.setText(fe.note == null ? "" : fe.note);
                    String canonical = Fmt.canonicalExpenseType(fe.type);
                    for (int i = 0; i < typeKeys.length; i++) {
                        if (typeKeys[i].equals(canonical)) selectedTypeIndex = i;
                    }
                    actType.setText(Fmt.expenseType(this, typeKeys[selectedTypeIndex]), false);
                    paymentPaid = !Fmt.isUnpaid(fe.paymentStatus);
                    togglePayment.check(paymentPaid ? R.id.btnPaid : R.id.btnUnpaid);
                } else if (finc != null) {
                    editingIncome = finc;
                    etQuantity.setText(finc.quantity > 0 ? Fmt.num(finc.quantity) : "");
                    etRate.setText(finc.rate > 0 ? Fmt.num(finc.rate) : "");
                    etAmount.setText(Fmt.num(finc.amount));
                    date = Dates.normalize(finc.date);
                    etDate.setText(Fmt.date(date));
                    etNote.setText(finc.note == null ? "" : finc.note);
                    paymentPaid = !Fmt.isUnpaid(finc.paymentStatus);
                    togglePayment.check(paymentPaid ? R.id.btnPaid : R.id.btnUnpaid);
                }
            });
        });
    }

    private void save() {
        tilCrop.setError(null);
        tilAmount.setError(null);

        if (crops.isEmpty() || selectedCropIndex < 0 || selectedCropIndex >= crops.size()) {
            toast(R.string.tx_crop_required);
            return;
        }
        double amount = parseNumber(etAmount);
        if (Double.isNaN(amount) || amount <= 0) {
            tilAmount.setError(getString(R.string.error_invalid_amount));
            etAmount.requestFocus();
            return;
        }
        final int cropId = crops.get(selectedCropIndex).id;
        final String note = Fmt.clean(etNote.getText().toString());

        if (isExpense) {
            Expense e = editingExpense != null ? editingExpense : new Expense();
            e.cropId = cropId;
            e.type = typeKeys[selectedTypeIndex];
            e.amount = amount;
            e.date = date;
            e.paymentStatus = paymentPaid ? "paid" : "unpaid";
            e.note = note;
            Bg.io(() -> {
                if (e.id == 0) dao.insertExpense(e);
                else dao.updateExpense(e);
                Bg.ui(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    toast(R.string.saved);
                    finish();
                });
            });
        } else {
            double q = parseNumber(etQuantity);
            double r = parseNumber(etRate);
            Income inc = editingIncome != null ? editingIncome : new Income();
            inc.cropId = cropId;
            inc.amount = amount;
            inc.quantity = Double.isNaN(q) || q < 0 ? 0 : q;
            inc.rate = Double.isNaN(r) || r < 0 ? 0 : r;
            inc.date = date;
            inc.paymentStatus = paymentPaid ? "paid" : "unpaid";
            inc.note = note;
            Bg.io(() -> {
                if (inc.id == 0) dao.insertIncome(inc);
                else dao.updateIncome(inc);
                Bg.ui(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    toast(R.string.saved);
                    finish();
                });
            });
        }
    }

    // ------------------------------------------------------------------ Voice entry

    private void onSpeakClicked() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        startListening();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_MIC) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startListening();
            } else {
                toast(R.string.tx_voice_permission);
            }
        }
    }

    private void startListening() {
        if (listening) {
            listening = false;
            if (recognizer != null) recognizer.cancel();
            tvVoiceHint.setText(R.string.tx_voice_note);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast(R.string.tx_voice_unavailable);
            return;
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override
                public void onReadyForSpeech(Bundle params) {
                }

                @Override
                public void onBeginningOfSpeech() {
                }

                @Override
                public void onRmsChanged(float rmsdB) {
                }

                @Override
                public void onBufferReceived(byte[] buffer) {
                }

                @Override
                public void onEndOfSpeech() {
                }

                @Override
                public void onError(int error) {
                    boolean wasListening = listening;
                    listening = false;
                    if (wasListening && !isFinishing()) {
                        tvVoiceHint.setText(R.string.tx_voice_note);
                        toast(R.string.tx_voice_error);
                    }
                }

                @Override
                public void onResults(Bundle results) {
                    listening = false;
                    ArrayList<String> list = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (list == null || list.isEmpty()) {
                        tvVoiceHint.setText(R.string.tx_voice_note);
                        toast(R.string.tx_voice_error);
                        return;
                    }
                    String heard = list.get(0);
                    applyVoiceResult(heard, VoiceParser.parse(heard));
                }

                @Override
                public void onPartialResults(Bundle partialResults) {
                }

                @Override
                public void onEvent(int eventType, Bundle params) {
                }
            });
        }
        listening = true;
        tvVoiceHint.setText(R.string.tx_listening);
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, LocaleHelper.speechTag(this));
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        try {
            recognizer.startListening(i);
        } catch (Exception e) {
            listening = false;
            tvVoiceHint.setText(R.string.tx_voice_note);
            toast(R.string.tx_voice_unavailable);
        }
    }

    private void applyVoiceResult(String heard, VoiceParser.Result r) {
        if (r.type != null) {
            for (int i = 0; i < typeKeys.length; i++) {
                if (typeKeys[i].equals(r.type)) {
                    selectedTypeIndex = i;
                    actType.setText(Fmt.expenseType(this, r.type), false);
                    break;
                }
            }
        }
        tvVoiceHint.setText(getString(R.string.tx_voice_result, heard));
        if (r.amount > 0) {
            etAmount.setText(Fmt.num(r.amount));
            tilAmount.setError(null);
            toast(R.string.tx_voice_parse_note);
        } else {
            toast(R.string.tx_voice_no_amount);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (listening && recognizer != null) {
            listening = false;
            recognizer.cancel();
        }
    }

    @Override
    protected void onDestroy() {
        if (recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }
        listening = false;
        super.onDestroy();
    }
}
