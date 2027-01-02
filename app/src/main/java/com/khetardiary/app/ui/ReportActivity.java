package com.khetardiary.app.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Partner;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.ReportData;
import com.khetardiary.app.util.ReportPdf;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Profit & loss report with crop-wise breakdown, bhagiya (partner) settlement and PDF / text sharing. */
public class ReportActivity extends BaseActivity {

    public static final String EXTRA_CROP_ID = "cropId";

    private MaterialAutoCompleteTextView actReportCrop;
    private TextView tvReportTitle, tvReportSub, tvReportIncome, tvReportOther, tvReportWages;
    private TextView tvReportTotalExpense, tvReportNet, tvReportNetStatus, tvReportHint;
    private TextView tvReportUnpaidExpense, tvReportUnpaidIncome, tvNoMonths;
    private MaterialCardView cardBreakdown;
    private LinearLayout breakdownContainer, cropwiseContainer, partnersContainer, monthlyContainer;
    private View cardCropwise, tvNoCrops;
    private MaterialCardView cardBhagiya;
    private MaterialButton btnAddPartner, btnSharePdf, btnShareText, btnShareWhatsapp;
    private TextView tvNoPartners, tvBhagiyaHint;

    private int selectedCropId = 0;
    private final List<Crop> crops = new ArrayList<>();
    private ReportData lastData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);
        setupToolbar();

        selectedCropId = getIntent().getIntExtra(EXTRA_CROP_ID, 0);

        actReportCrop = findViewById(R.id.actReportCrop);
        tvReportTitle = findViewById(R.id.tvReportTitle);
        tvReportSub = findViewById(R.id.tvReportSub);
        tvReportIncome = findViewById(R.id.tvReportIncome);
        tvReportOther = findViewById(R.id.tvReportOther);
        tvReportWages = findViewById(R.id.tvReportWages);
        tvReportTotalExpense = findViewById(R.id.tvReportTotalExpense);
        tvReportNet = findViewById(R.id.tvReportNet);
        tvReportNetStatus = findViewById(R.id.tvReportNetStatus);
        tvReportHint = findViewById(R.id.tvReportHint);
        tvReportUnpaidExpense = findViewById(R.id.tvReportUnpaidExpense);
        tvReportUnpaidIncome = findViewById(R.id.tvReportUnpaidIncome);
        monthlyContainer = findViewById(R.id.monthlyContainer);
        tvNoMonths = findViewById(R.id.tvNoMonths);
        cardBreakdown = findViewById(R.id.cardBreakdown);
        breakdownContainer = findViewById(R.id.breakdownContainer);
        cardCropwise = findViewById(R.id.cardCropwise);
        cropwiseContainer = findViewById(R.id.cropwiseContainer);
        tvNoCrops = findViewById(R.id.tvNoCrops);
        cardBhagiya = findViewById(R.id.cardBhagiya);
        btnAddPartner = findViewById(R.id.btnAddPartner);
        partnersContainer = findViewById(R.id.partnersContainer);
        tvNoPartners = findViewById(R.id.tvNoPartners);
        tvBhagiyaHint = findViewById(R.id.tvBhagiyaHint);
        btnSharePdf = findViewById(R.id.btnSharePdf);
        btnShareText = findViewById(R.id.btnShareText);
        btnShareWhatsapp = findViewById(R.id.btnShareWhatsapp);

        actReportCrop.setInputType(InputType.TYPE_NULL);
        actReportCrop.setOnItemClickListener((p, v, pos, id) -> {
            int newId;
            if (pos == 0) newId = 0;
            else {
                int idx = pos - 1;
                newId = (idx >= 0 && idx < crops.size()) ? crops.get(idx).id : 0;
            }
            if (newId != selectedCropId) {
                selectedCropId = newId;
                load();
            }
        });

        btnAddPartner.setOnClickListener(v -> {
            if (selectedCropId != 0) showPartnerDialog(null);
        });
        btnSharePdf.setOnClickListener(v -> sharePdfClicked());
        btnShareText.setOnClickListener(v -> shareTextClicked());
        btnShareWhatsapp.setOnClickListener(v -> shareWhatsApp());
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        final int requested = selectedCropId;
        Bg.io(() -> {
            List<Crop> cs = dao.getAllCropsPlain();
            int cropId = requested;
            boolean found = cropId == 0;
            for (Crop c : cs) {
                if (c.id == cropId) found = true;
            }
            if (!found) cropId = 0;
            final int resolved = cropId;
            ReportData rd = ReportData.load(dao, resolved == 0 ? null : resolved);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                crops.clear();
                crops.addAll(cs);
                selectedCropId = resolved;

                List<String> labels = new ArrayList<>();
                labels.add(getString(R.string.report_all_crops));
                int selIdx = 0;
                for (int i = 0; i < cs.size(); i++) {
                    labels.add(cs.get(i).name);
                    if (cs.get(i).id == selectedCropId) selIdx = i + 1;
                }
                actReportCrop.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
                actReportCrop.setText(labels.get(selIdx), false);

                bind(rd);
            });
        });
    }

    private void bind(ReportData rd) {
        lastData = rd;
        int pos = ContextCompat.getColor(this, R.color.amountIncome);
        int neg = ContextCompat.getColor(this, R.color.amountExpense);
        boolean single = selectedCropId != 0 && rd.crops.size() == 1;
        ReportData.CropTotals crop = single ? rd.crops.get(0) : null;

        // ---- Title / subtitle
        if (single) {
            tvReportTitle.setText(crop.crop.name);
            String sub = Fmt.season(this, crop.crop.season) + " • " + Fmt.date(crop.crop.startDate);
            if (!Fmt.isBlank(crop.farmName)) sub = crop.farmName + " • " + sub;
            tvReportSub.setText(sub);
        } else {
            tvReportTitle.setText(R.string.report_all_crops);
            tvReportSub.setText(getString(R.string.crops_title) + ": " + rd.crops.size());
        }

        // ---- Summary
        tvReportIncome.setText(Fmt.money(rd.income));
        tvReportOther.setText(Fmt.money(rd.otherExpense));
        tvReportWages.setText(Fmt.money(rd.wages));
        tvReportTotalExpense.setText(Fmt.money(rd.totalExpense));
        int warn = ContextCompat.getColor(this, R.color.statusUnpaid);
        tvReportUnpaidExpense.setText(Fmt.money(rd.unpaidExpense));
        tvReportUnpaidExpense.setTextColor(rd.unpaidExpense > 0 ? warn
                : themeColor(com.google.android.material.R.attr.colorOnSurface));
        tvReportUnpaidIncome.setText(Fmt.money(rd.unpaidIncome));
        tvReportUnpaidIncome.setTextColor(rd.unpaidIncome > 0 ? warn
                : themeColor(com.google.android.material.R.attr.colorOnSurface));
        tvReportNet.setText(Fmt.signedMoney(rd.net));
        boolean profit = rd.net >= 0;
        tvReportNet.setTextColor(profit ? pos : neg);
        tvReportNetStatus.setText(profit ? R.string.report_profit : R.string.report_loss);
        tvReportNetStatus.setTextColor(profit ? pos : neg);
        tvReportHint.setVisibility(rd.income == 0 && rd.totalExpense == 0 ? View.VISIBLE : View.GONE);

        // ---- Expense breakdown (single crop only)
        cardBreakdown.setVisibility(single ? View.VISIBLE : View.GONE);
        breakdownContainer.removeAllViews();
        if (single) {
            boolean any = false;
            for (Map.Entry<String, Double> e : crop.expenseByType.entrySet()) {
                addBreakdownRow(Fmt.expenseType(this, e.getKey()), e.getValue(), false, 8);
                any = true;
            }
            if (crop.wages > 0) {
                addBreakdownRow(getString(R.string.report_labour_wages), crop.wages, false, 8);
                any = true;
            }
            if (!any) {
                addBreakdownRow(getString(R.string.report_total_expense), 0, true, 8);
            }
        }

        // ---- Crop-wise list (all mode)
        cardCropwise.setVisibility(single ? View.GONE : View.VISIBLE);
        if (!single) {
            cropwiseContainer.removeAllViews();
            LayoutInflater inflater = LayoutInflater.from(this);
            tvNoCrops.setVisibility(rd.crops.isEmpty() ? View.VISIBLE : View.GONE);
            if (rd.crops.isEmpty()) {
                // nothing to add
            } else {
                for (ReportData.CropTotals t : rd.crops) {
                    View row = inflater.inflate(R.layout.item_crop_pl, cropwiseContainer, false);
                    ((TextView) row.findViewById(R.id.tvCropName)).setText(t.crop.name);
                    String meta = Fmt.season(this, t.crop.season) + " • " + Fmt.date(t.crop.startDate);
                    if (!Fmt.isBlank(t.farmName)) meta = t.farmName + " • " + meta;
                    ((TextView) row.findViewById(R.id.tvCropMeta)).setText(meta);
                    String nums = getString(R.string.report_investment) + " " + Fmt.money(t.totalExpense)
                            + "  |  " + getString(R.string.report_income) + " " + Fmt.money(t.income);
                    ((TextView) row.findViewById(R.id.tvCropNums)).setText(nums);
                    TextView tvNet = row.findViewById(R.id.tvCropNet);
                    tvNet.setText(Fmt.signedMoney(t.net));
                    tvNet.setTextColor(t.net >= 0 ? pos : neg);
                    final int cid = t.crop.id;
                    row.setOnClickListener(v -> selectCrop(cid));
                    cropwiseContainer.addView(row);
                }
            }
        }

        // ---- Monthly report
        monthlyContainer.removeAllViews();
        tvNoMonths.setVisibility(rd.months.isEmpty() ? View.VISIBLE : View.GONE);
        if (!rd.months.isEmpty()) {
            LayoutInflater inflater = LayoutInflater.from(this);
            for (ReportData.MonthTotals m : rd.months) {
                View row = inflater.inflate(R.layout.item_month_pl, monthlyContainer, false);
                ((TextView) row.findViewById(R.id.tvMonth)).setText(Fmt.monthLabel(m.year, m.month));
                ((TextView) row.findViewById(R.id.tvMonthIncome)).setText(
                        getString(R.string.month_income, Fmt.money(m.income)));
                ((TextView) row.findViewById(R.id.tvMonthExpense)).setText(
                        getString(R.string.month_expense, Fmt.money(m.expense)));
                TextView tvMonthNet = row.findViewById(R.id.tvMonthNet);
                tvMonthNet.setText(Fmt.signedMoney(m.net()));
                tvMonthNet.setTextColor(m.net() >= 0 ? pos : neg);
                monthlyContainer.addView(row);
            }
        }

        // ---- Bhagiya section
        cardBhagiya.setVisibility(View.VISIBLE);
        if (single) {
            btnAddPartner.setVisibility(View.VISIBLE);
            tvBhagiyaHint.setVisibility(View.GONE);
            partnersContainer.removeAllViews();
            tvNoPartners.setVisibility(crop.partners.isEmpty() ? View.VISIBLE : View.GONE);
            tvNoPartners.setText(R.string.report_no_partners);
            LayoutInflater inflater = LayoutInflater.from(this);
            for (ReportData.PartnerShare ps : crop.partners) {
                View row = inflater.inflate(R.layout.item_partner, partnersContainer, false);
                bindPartnerRow(row, ps, pos, neg);
                partnersContainer.addView(row);
            }
        } else {
            btnAddPartner.setVisibility(View.GONE);
            partnersContainer.removeAllViews();
            tvNoPartners.setVisibility(View.GONE);
            tvBhagiyaHint.setVisibility(View.VISIBLE);
        }
    }

    private void selectCrop(int cropId) {
        selectedCropId = cropId;
        load();
    }

    private void addBreakdownRow(String label, double value, boolean bold, int topDp) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(topDp);
        row.setLayoutParams(rp);

        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextSize(14);
        tvLabel.setTextColor(themeColor(com.google.android.material.R.attr.colorOnSurfaceVariant));
        row.addView(tvLabel, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvValue = new TextView(this);
        tvValue.setText(Fmt.money(value));
        tvValue.setTextSize(14);
        if (bold) tvValue.setTypeface(tvLabel.getTypeface(), android.graphics.Typeface.BOLD);
        tvValue.setTextColor(themeColor(com.google.android.material.R.attr.colorOnSurface));
        row.addView(tvValue);

        breakdownContainer.addView(row);
    }

    private void bindPartnerRow(View row, ReportData.PartnerShare ps, int posColor, int negColor) {
        final Partner p = ps.partner;
        ((TextView) row.findViewById(R.id.tvPartnerName)).setText(p.name);
        ((TextView) row.findViewById(R.id.tvIncomeShare)).setText(
                getString(R.string.report_partner_income_amount, Fmt.money(ps.incomeShare))
                        + "  (" + Fmt.percent(p.incomeSharePercent) + ")");
        ((TextView) row.findViewById(R.id.tvExpenseShare)).setText(
                getString(R.string.report_partner_expense_amount, Fmt.money(ps.expenseShare))
                        + "  (" + Fmt.percent(p.expenseSharePercent) + ")");
        ((TextView) row.findViewById(R.id.tvTaken)).setText(
                getString(R.string.report_amount_taken) + ": " + Fmt.money(p.amountTaken));

        TextView tvSettlement = row.findViewById(R.id.tvSettlement);
        if (ps.net >= 0) {
            tvSettlement.setText(getString(R.string.report_pay_to_partner) + ": " + Fmt.money(ps.net));
            tvSettlement.setTextColor(negColor);
        } else {
            tvSettlement.setText(getString(R.string.report_recover_from_partner) + ": " + Fmt.money(-ps.net));
            tvSettlement.setTextColor(posColor);
        }

        row.findViewById(R.id.btnEdit).setOnClickListener(v -> showPartnerDialog(p));
        row.findViewById(R.id.btnDelete).setOnClickListener(v ->
                confirm(R.string.report_partner_delete_title, R.string.report_partner_delete_msg, () ->
                        Bg.io(() -> {
                            dao.deletePartner(p);
                            Bg.ui(() -> {
                                if (isFinishing() || isDestroyed()) return;
                                toast(R.string.deleted);
                                load();
                            });
                        })));
    }

    // ------------------------------------------------------------------ Partner dialog

    private void showPartnerDialog(Partner existing) {
        if (selectedCropId == 0) return;
        final int cropId = selectedCropId;
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_partner, null);
        TextInputLayout tilName = view.findViewById(R.id.tilPartnerName);
        TextInputLayout tilIncome = view.findViewById(R.id.tilPartnerIncome);
        TextInputLayout tilExpense = view.findViewById(R.id.tilPartnerExpense);
        TextInputLayout tilTaken = view.findViewById(R.id.tilPartnerTaken);
        EditText etName = view.findViewById(R.id.etPartnerName);
        EditText etIncome = view.findViewById(R.id.etPartnerIncome);
        EditText etExpense = view.findViewById(R.id.etPartnerExpense);
        EditText etTaken = view.findViewById(R.id.etPartnerTaken);

        if (existing != null) {
            etName.setText(existing.name);
            etIncome.setText(Fmt.num(existing.incomeSharePercent));
            etExpense.setText(Fmt.num(existing.expenseSharePercent));
            etTaken.setText(existing.amountTaken > 0 ? Fmt.num(existing.amountTaken) : "");
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? R.string.report_partner_add : R.string.report_partner_edit)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            tilName.setError(null);
            tilIncome.setError(null);
            tilExpense.setError(null);
            tilTaken.setError(null);

            String name = Fmt.clean(etName.getText().toString());
            if (name.isEmpty()) {
                tilName.setError(getString(R.string.report_partner_name_required));
                etName.requestFocus();
                return;
            }
            double income = parseNumber(etIncome);
            if (Double.isNaN(income) || income < 0 || income > 100) {
                tilIncome.setError(getString(R.string.error_invalid_share));
                etIncome.requestFocus();
                return;
            }
            double expense = parseNumber(etExpense);
            if (Double.isNaN(expense) || expense < 0 || expense > 100) {
                tilExpense.setError(getString(R.string.error_invalid_share));
                etExpense.requestFocus();
                return;
            }
            double taken = 0;
            if (!Fmt.clean(etTaken.getText().toString()).isEmpty()) {
                taken = parseNumber(etTaken);
                if (Double.isNaN(taken) || taken < 0) {
                    tilTaken.setError(getString(R.string.error_invalid_number));
                    etTaken.requestFocus();
                    return;
                }
            }

            final Partner p = existing != null ? existing : new Partner();
            p.cropId = cropId;
            p.name = name;
            p.incomeSharePercent = income;
            p.expenseSharePercent = expense;
            p.amountTaken = taken;

            Bg.io(() -> {
                if (p.id == 0) dao.insertPartner(p);
                else dao.updatePartner(p);
                Bg.ui(() -> {
                    dialog.dismiss();
                    if (isFinishing() || isDestroyed()) return;
                    toast(R.string.saved);
                    load();
                });
            });
        }));
        dialog.show();
    }

    // ------------------------------------------------------------------ Sharing

    private void sharePdfClicked() {
        btnSharePdf.setEnabled(false);
        final int cropId = selectedCropId;
        Bg.io(() -> {
            try {
                ReportData rd = ReportData.load(dao, cropId == 0 ? null : cropId);
                File file = ReportPdf.generate(ReportActivity.this, rd);
                Bg.ui(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    btnSharePdf.setEnabled(true);
                    shareFile(file, "application/pdf", getString(R.string.report_share_pdf_title));
                });
            } catch (Exception e) {
                Bg.ui(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    btnSharePdf.setEnabled(true);
                    toast(R.string.report_pdf_error);
                });
            }
        });
    }

    private void shareFile(File file, String mime, String chooserTitle) {
        try {
            Uri uri = FileProvider.getUriForFile(this, FILE_PROVIDER_AUTHORITY, file);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType(mime);
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, chooserTitle));
        } catch (Exception e) {
            toast(R.string.error_generic);
        }
    }

    private void shareTextClicked() {
        String text = buildReportText();
        if (text == null) return;
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_header));
            send.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(send, getString(R.string.report_choose_share)));
        } catch (Exception e) {
            toast(R.string.error_generic);
        }
    }

    private void shareWhatsApp() {
        String text = buildReportText();
        if (text == null) return;
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.setPackage("com.whatsapp");
            send.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(send);
        } catch (Exception e) {
            try {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_TEXT, text);
                startActivity(Intent.createChooser(send, getString(R.string.report_share_whatsapp)));
            } catch (Exception e2) {
                toast(R.string.error_generic);
            }
        }
    }

    private String buildReportText() {
        ReportData rd = lastData;
        if (rd == null) return null;
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.share_header)).append("\n\n");
        boolean single = selectedCropId != 0 && rd.crops.size() == 1;

        if (single) {
            appendCropSummary(sb, rd.crops.get(0), true);
        } else {
            sb.append(getString(R.string.share_line_income, Fmt.money(rd.income))).append("\n");
            sb.append(getString(R.string.share_line_expense, Fmt.money(rd.totalExpense))).append("\n");
            sb.append(getString(R.string.share_line_net,
                    getString(rd.net >= 0 ? R.string.report_profit : R.string.report_loss),
                    Fmt.signedMoney(rd.net))).append("\n");
            for (ReportData.CropTotals t : rd.crops) {
                sb.append("\n");
                appendCropSummary(sb, t, false);
            }
        }
        if (rd.unpaidExpense > 0) {
            sb.append("\n").append(getString(R.string.report_unpaid_expense)).append(": ")
                    .append(Fmt.money(rd.unpaidExpense));
        }
        if (rd.unpaidIncome > 0) {
            sb.append("\n").append(getString(R.string.report_unpaid_income)).append(": ")
                    .append(Fmt.money(rd.unpaidIncome));
        }
        if (!rd.months.isEmpty()) {
            sb.append("\n\n").append(getString(R.string.report_monthly_title)).append("\n");
            for (ReportData.MonthTotals m : rd.months) {
                sb.append(getString(R.string.share_line_month, Fmt.monthLabel(m.year, m.month),
                        Fmt.money(m.income), Fmt.money(m.expense), Fmt.signedMoney(m.net()))).append("\n");
            }
        }
        sb.append("\n").append(getString(R.string.share_footer));
        return sb.toString();
    }

    private void appendCropSummary(StringBuilder sb, ReportData.CropTotals t, boolean withPartners) {
        sb.append(getString(R.string.share_line_crop, t.crop.name, Fmt.season(this, t.crop.season))).append("\n");
        sb.append(getString(R.string.share_line_income, Fmt.money(t.income))).append("\n");
        sb.append(getString(R.string.share_line_expense, Fmt.money(t.totalExpense))).append("\n");
        sb.append(getString(R.string.share_line_net,
                getString(t.net >= 0 ? R.string.report_profit : R.string.report_loss),
                Fmt.signedMoney(t.net))).append("\n");
        if (withPartners && !t.partners.isEmpty()) {
            sb.append("\n").append(getString(R.string.report_bhagiya_section)).append("\n");
            for (ReportData.PartnerShare ps : t.partners) {
                if (ps.net >= 0) {
                    sb.append(getString(R.string.share_line_partner_pay, ps.partner.name, Fmt.money(ps.net)));
                } else {
                    sb.append(getString(R.string.share_line_partner_recover, ps.partner.name, Fmt.money(-ps.net)));
                }
                sb.append("\n");
            }
        }
    }
}
