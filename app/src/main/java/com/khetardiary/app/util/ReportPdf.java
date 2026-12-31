package com.khetardiary.app.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import com.khetardiary.app.R;
import com.khetardiary.app.util.ReportData.CropTotals;
import com.khetardiary.app.util.ReportData.PartnerShare;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/** Builds a shareable A4 PDF of the profit & loss report using android.graphics.pdf.PdfDocument. */
public final class ReportPdf {

    private static final int PAGE_W = 595;
    private static final int PAGE_H = 842;
    private static final float MARGIN = 40f;
    private static final float BOTTOM = 790f;

    private static final int C_GREEN = 0xFF1B5E20;
    private static final int C_INCOME = 0xFF1B7F3B;
    private static final int C_EXPENSE = 0xFFC62828;
    private static final int C_TEXT = 0xFF1A1A1A;
    private static final int C_GREY = 0xFF666666;
    private static final int C_LINE = 0xFFCCCCCC;

    private final Context ctx;
    private final ReportData data;

    private final Paint titleP = paint(20, true, C_GREEN);
    private final Paint subP = paint(11, false, C_GREY);
    private final Paint headP = paint(14, true, C_TEXT);
    private final Paint sectionP = paint(12, true, C_GREEN);
    private final Paint bodyP = paint(11, false, C_TEXT);
    private final Paint bodyGreyP = paint(10, false, C_GREY);
    private final Paint boldP = paint(11, true, C_TEXT);
    private final Paint rightP = paint(11, false, C_TEXT);
    private final Paint rightBoldP = paint(11, true, C_TEXT);
    private final Paint rightIncomeP = paint(12, true, C_INCOME);
    private final Paint rightExpenseP = paint(12, true, C_EXPENSE);
    private final Paint footerP = paint(8, false, C_GREY);
    private final Paint lineP = new Paint();

    private final PdfDocument doc = new PdfDocument();
    private PdfDocument.Page page;
    private Canvas canvas;
    private float y;

    private ReportPdf(Context ctx, ReportData data) {
        this.ctx = ctx;
        this.data = data;
        rightP.setTextAlign(Paint.Align.RIGHT);
        rightBoldP.setTextAlign(Paint.Align.RIGHT);
        rightIncomeP.setTextAlign(Paint.Align.RIGHT);
        rightExpenseP.setTextAlign(Paint.Align.RIGHT);
        footerP.setTextAlign(Paint.Align.CENTER);
        lineP.setColor(C_LINE);
        lineP.setStrokeWidth(0.8f);
    }

    private static Paint paint(float size, boolean bold, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setColor(color);
        p.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return p;
    }

    /** Generates the PDF in cache/reports and returns the file. */
    public static File generate(Context ctx, ReportData data) throws IOException {
        File dir = new File(ctx.getCacheDir(), "reports");
        if (!dir.exists()) dir.mkdirs();
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File file = new File(dir, "Khetar_Report_" + stamp + ".pdf");

        ReportPdf g = new ReportPdf(ctx, data);
        g.build();
        try (FileOutputStream out = new FileOutputStream(file)) {
            g.doc.writeTo(out);
        } finally {
            g.doc.close();
        }
        return file;
    }

    private void startPage() {
        if (page != null) {
            drawFooter();
            doc.finishPage(page);
        }
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, doc.getPages().size() + 1).create();
        page = doc.startPage(info);
        canvas = page.getCanvas();
        y = 58f;
    }

    private void drawFooter() {
        String tag = ctx.getString(R.string.pdf_footer);
        canvas.drawText(tag, PAGE_W / 2f, PAGE_H - 24f, footerP);
    }

    private void ensure(float needed) {
        if (y + needed > BOTTOM) startPage();
    }

    private void gap(float h) {
        y += h;
    }

    private void rule() {
        ensure(8);
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, lineP);
        y += 6f;
    }

    private void section(String text) {
        ensure(34);
        y += 8f;
        canvas.drawText(fit(text, sectionP, PAGE_W - 2 * MARGIN), MARGIN, y, sectionP);
        y += 6f;
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, lineP);
        y += 16f;
    }

    private void row(String label, String value, Paint valuePaint) {
        ensure(20);
        canvas.drawText(fit(label, bodyP, (PAGE_W - 2 * MARGIN) * 0.68f), MARGIN, y, bodyP);
        canvas.drawText(value, PAGE_W - MARGIN, y, valuePaint);
        y += 18f;
    }

    private void line(String text, Paint p) {
        ensure(18);
        canvas.drawText(fit(text, p, PAGE_W - 2 * MARGIN), MARGIN, y, p);
        y += 16f;
    }

    private static String fit(String s, Paint p, float maxWidth) {
        if (s == null) return "";
        if (p.measureText(s) <= maxWidth) return s;
        String dots = "…";
        int end = s.length();
        while (end > 1 && p.measureText(s.substring(0, end) + dots) > maxWidth) end--;
        return s.substring(0, end) + dots;
    }

    private void build() {
        startPage();

        // Header
        canvas.drawText(ctx.getString(R.string.app_name), MARGIN, y, titleP);
        y += 20f;
        canvas.drawText(ctx.getString(R.string.pdf_report_title), MARGIN, y, subP);
        y += 16f;
        canvas.drawText(ctx.getString(R.string.pdf_generated_on, Fmt.dateTime(System.currentTimeMillis())), MARGIN, y, subP);
        y += 12f;
        rule();

        if (data.crops.size() == 1) {
            buildSingleCrop(data.crops.get(0));
        } else {
            buildAllCrops();
        }
        buildMonthly();

        drawFooter();
        doc.finishPage(page);
        page = null;
    }

    private void buildSingleCrop(CropTotals t) {
        ensure(50);
        canvas.drawText(fit(t.crop.name, headP, PAGE_W - 2 * MARGIN), MARGIN, y, headP);
        y += 20f;
        String meta = Fmt.season(ctx, t.crop.season) + "  •  " + Fmt.date(t.crop.startDate) + "  •  " + t.farmName;
        line(meta, bodyGreyP);
        gap(4f);

        section(ctx.getString(R.string.pdf_pl_section));
        line(ctx.getString(R.string.pdf_header_particulars), boldP);
        rule();
        row(ctx.getString(R.string.report_income), Fmt.money(t.income), rightP);
        for (Map.Entry<String, Double> e : t.expenseByType.entrySet()) {
            row("   " + Fmt.expenseType(ctx, e.getKey()), Fmt.money(e.getValue()), rightP);
        }
        if (t.wages > 0) {
            row("   " + ctx.getString(R.string.report_labour_wages), Fmt.money(t.wages), rightP);
        }
        rule();
        row(ctx.getString(R.string.report_total_expense), Fmt.money(t.totalExpense), rightBoldP);
        if (t.unpaidExpense > 0) {
            row("   " + ctx.getString(R.string.report_unpaid_expense), Fmt.money(t.unpaidExpense), rightP);
        }
        if (t.unpaidIncome > 0) {
            row("   " + ctx.getString(R.string.report_unpaid_income), Fmt.money(t.unpaidIncome), rightP);
        }
        gap(4f);
        boolean profit = t.net >= 0;
        ensure(28);
        canvas.drawText(ctx.getString(R.string.report_net), MARGIN, y + 4, boldP);
        String netText = (profit ? ctx.getString(R.string.report_profit) : ctx.getString(R.string.report_loss))
                + ": " + Fmt.signedMoney(t.net);
        canvas.drawText(netText, PAGE_W - MARGIN, y + 4, profit ? rightIncomeP : rightExpenseP);
        y += 26f;

        if (!t.partners.isEmpty()) {
            section(ctx.getString(R.string.report_bhagiya_section));
            for (PartnerShare ps : t.partners) {
                ensure(86);
                canvas.drawText(fit(ps.partner.name, boldP, PAGE_W - 2 * MARGIN), MARGIN, y, boldP);
                y += 16f;
                row("   " + ctx.getString(R.string.pdf_partner_income_share, Fmt.percent(ps.partner.incomeSharePercent)),
                        Fmt.money(ps.incomeShare), rightP);
                row("   " + ctx.getString(R.string.pdf_partner_expense_share, Fmt.percent(ps.partner.expenseSharePercent)),
                        Fmt.money(ps.expenseShare), rightP);
                row("   " + ctx.getString(R.string.report_amount_taken), Fmt.money(ps.partner.amountTaken), rightP);
                ensure(20);
                boolean pay = ps.net >= 0;
                String label = pay ? ctx.getString(R.string.report_pay_to_partner) : ctx.getString(R.string.report_recover_from_partner);
                canvas.drawText(label, MARGIN, y, boldP);
                canvas.drawText(Fmt.money(Math.abs(ps.net)), PAGE_W - MARGIN, y,
                        pay ? rightExpenseP : rightIncomeP);
                y += 18f;
                rule();
            }
        } else {
            gap(4f);
            line(ctx.getString(R.string.report_no_partners), bodyGreyP);
        }
    }

    private void buildAllCrops() {
        section(ctx.getString(R.string.pdf_overall_section));
        row(ctx.getString(R.string.report_income), Fmt.money(data.income), rightP);
        row(ctx.getString(R.string.report_other_expense), Fmt.money(data.otherExpense), rightP);
        row(ctx.getString(R.string.report_labour_wages), Fmt.money(data.wages), rightP);
        rule();
        row(ctx.getString(R.string.report_total_expense), Fmt.money(data.totalExpense), rightBoldP);
        if (data.unpaidExpense > 0) {
            row("   " + ctx.getString(R.string.report_unpaid_expense), Fmt.money(data.unpaidExpense), rightP);
        }
        if (data.unpaidIncome > 0) {
            row("   " + ctx.getString(R.string.report_unpaid_income), Fmt.money(data.unpaidIncome), rightP);
        }
        gap(2f);
        boolean profit = data.net >= 0;
        ensure(26);
        canvas.drawText(ctx.getString(R.string.report_net), MARGIN, y, boldP);
        canvas.drawText((profit ? ctx.getString(R.string.report_profit) : ctx.getString(R.string.report_loss))
                + ": " + Fmt.signedMoney(data.net), PAGE_W - MARGIN, y, profit ? rightIncomeP : rightExpenseP);
        y += 24f;

        section(ctx.getString(R.string.pdf_cropwise_section));
        if (data.crops.isEmpty()) {
            line(ctx.getString(R.string.report_no_crops), bodyGreyP);
            return;
        }
        for (CropTotals t : data.crops) {
            ensure(74);
            canvas.drawText(fit(t.crop.name + "  (" + t.farmName + ")", boldP, PAGE_W - 2 * MARGIN), MARGIN, y, boldP);
            y += 16f;
            line(Fmt.season(ctx, t.crop.season) + "  •  " + Fmt.date(t.crop.startDate), bodyGreyP);
            row("   " + ctx.getString(R.string.report_income), Fmt.money(t.income), rightP);
            row("   " + ctx.getString(R.string.report_total_expense), Fmt.money(t.totalExpense), rightP);
            ensure(20);
            boolean p = t.net >= 0;
            canvas.drawText("   " + (p ? ctx.getString(R.string.report_profit) : ctx.getString(R.string.report_loss)),
                    MARGIN, y, boldP);
            canvas.drawText(Fmt.signedMoney(t.net), PAGE_W - MARGIN, y, p ? rightIncomeP : rightExpenseP);
            y += 18f;
            rule();
        }
    }

    private void buildMonthly() {
        section(ctx.getString(R.string.report_monthly_title));
        if (data.months.isEmpty()) {
            line(ctx.getString(R.string.report_no_months), bodyGreyP);
            return;
        }
        for (ReportData.MonthTotals m : data.months) {
            ensure(76);
            canvas.drawText(Fmt.monthLabel(m.year, m.month), MARGIN, y, boldP);
            y += 16f;
            row("   " + ctx.getString(R.string.report_income_short), Fmt.money(m.income), rightP);
            row("   " + ctx.getString(R.string.report_expense_short), Fmt.money(m.expense), rightP);
            double net = m.net();
            boolean p = net >= 0;
            ensure(20);
            canvas.drawText("   " + ctx.getString(R.string.report_net), MARGIN, y, boldP);
            canvas.drawText(Fmt.signedMoney(net), PAGE_W - MARGIN, y, p ? rightIncomeP : rightExpenseP);
            y += 18f;
            rule();
        }
    }
}
