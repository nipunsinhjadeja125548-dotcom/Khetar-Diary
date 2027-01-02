package com.khetardiary.app.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.khetardiary.app.R;
import com.khetardiary.app.data.Attendance;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.Expense;
import com.khetardiary.app.data.Income;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.ReportData;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Charts & year-wise report: monthly bars, expense pie, crop profit and yearly summary. */
public class ChartsActivity extends BaseActivity {

    private BarChartView barMonthly, barCrops;
    private PieChartView pieExpense;
    private LinearLayout yearlyContainer;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_charts);
        setupToolbar();

        barMonthly = findViewById(R.id.barMonthly);
        barCrops = findViewById(R.id.barCrops);
        pieExpense = findViewById(R.id.pieExpense);
        yearlyContainer = findViewById(R.id.yearlyContainer);
        tvEmpty = findViewById(R.id.tvChartsEmpty);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private static class ChartData {
        String[] monthLabels;
        double[] monthIncome, monthExpense;
        String[] pieLabels;
        double[] pieValues;
        String[] cropLabels;
        double[] cropNet;
        List<long[]> years = new ArrayList<>(); // not used
        TreeMap<Integer, double[]> yearTotals = new TreeMap<>(); // year -> [income, expense]
        boolean empty;
    }

    private void load() {
        Bg.io(() -> {
            ChartData cd = new ChartData();
            ReportData rd = ReportData.load(dao, null);

            // ---- last 6 months
            Map<Integer, double[]> months = new HashMap<>();
            for (Expense e : dao.getAllExpenses()) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(e.date);
                int key = c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH);
                double[] arr = months.get(key);
                if (arr == null) {
                    arr = new double[2];
                    months.put(key, arr);
                }
                arr[1] += e.amount;
            }
            for (Income i : dao.getAllIncomes()) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(i.date);
                int key = c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH);
                double[] arr = months.get(key);
                if (arr == null) {
                    arr = new double[2];
                    months.put(key, arr);
                }
                arr[0] += i.amount;
            }
            for (Attendance a : dao.getAllAttendancePlain()) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(a.date);
                int key = c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH);
                double[] arr = months.get(key);
                if (arr == null) {
                    arr = new double[2];
                    months.put(key, arr);
                }
                arr[1] += a.wage;
            }
            Calendar now = Calendar.getInstance();
            int curKey = now.get(Calendar.YEAR) * 12 + now.get(Calendar.MONTH);
            cd.monthLabels = new String[6];
            cd.monthIncome = new double[6];
            cd.monthExpense = new double[6];
            for (int i = 0; i < 6; i++) {
                int key = curKey - (5 - i);
                int y = key / 12;
                int m = key % 12;
                cd.monthLabels[i] = Fmt.monthLabel(y, m);
                double[] arr = months.get(key);
                if (arr != null) {
                    cd.monthIncome[i] = arr[0];
                    cd.monthExpense[i] = arr[1];
                }
            }

            // ---- pie: expense breakdown
            Map<String, Double> byType = new java.util.LinkedHashMap<>();
            for (ReportData.CropTotals t : rd.crops) {
                for (Map.Entry<String, Double> en : t.expenseByType.entrySet()) {
                    Double old = byType.get(en.getKey());
                    byType.put(en.getKey(), (old == null ? 0 : old) + en.getValue());
                }
            }
            List<String> pieL = new ArrayList<>();
            List<Double> pieV = new ArrayList<>();
            for (Map.Entry<String, Double> en : byType.entrySet()) {
                if (en.getValue() > 0) {
                    pieL.add(Fmt.expenseType(this, en.getKey()));
                    pieV.add(en.getValue());
                }
            }
            if (rd.wages > 0) {
                pieL.add(getString(R.string.charts_wages));
                pieV.add(rd.wages);
            }
            cd.pieLabels = pieL.toArray(new String[0]);
            cd.pieValues = new double[pieV.size()];
            for (int i = 0; i < pieV.size(); i++) cd.pieValues[i] = pieV.get(i);

            // ---- crop profit
            List<String> cropL = new ArrayList<>();
            List<Double> cropV = new ArrayList<>();
            for (ReportData.CropTotals t : rd.crops) {
                if (t.income > 0 || t.totalExpense > 0) {
                    cropL.add(t.crop.name);
                    cropV.add(t.net);
                }
            }
            cd.cropLabels = cropL.toArray(new String[0]);
            cd.cropNet = new double[cropV.size()];
            for (int i = 0; i < cropV.size(); i++) cd.cropNet[i] = cropV.get(i);

            // ---- year-wise
            for (Expense e : dao.getAllExpenses()) {
                int y = yearOf(e.date);
                double[] a = cd.yearTotals.get(y);
                if (a == null) {
                    a = new double[2];
                    cd.yearTotals.put(y, a);
                }
                a[1] += e.amount;
            }
            for (Attendance a : dao.getAllAttendancePlain()) {
                int y = yearOf(a.date);
                double[] v = cd.yearTotals.get(y);
                if (v == null) {
                    v = new double[2];
                    cd.yearTotals.put(y, v);
                }
                v[1] += a.wage;
            }
            for (Income i : dao.getAllIncomes()) {
                int y = yearOf(i.date);
                double[] a = cd.yearTotals.get(y);
                if (a == null) {
                    a = new double[2];
                    cd.yearTotals.put(y, a);
                }
                a[0] += i.amount;
            }
            cd.empty = cd.yearTotals.isEmpty() && rd.crops.isEmpty();

            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                bind(cd);
            });
        });
    }

    private static int yearOf(long date) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(date);
        return c.get(Calendar.YEAR);
    }

    private void bind(ChartData cd) {
        tvEmpty.setVisibility(cd.empty ? View.VISIBLE : View.GONE);

        barMonthly.setTwoSeries(cd.monthLabels, cd.monthIncome, cd.monthExpense,
                getString(R.string.charts_income), getString(R.string.charts_expense));
        pieExpense.setData(cd.pieLabels, cd.pieValues);
        barCrops.setSignedSeries(cd.cropLabels, cd.cropNet);

        yearlyContainer.removeAllViews();
        if (cd.yearTotals.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText(R.string.charts_no_data);
            tv.setTextColor(themeColor(com.google.android.material.R.attr.colorOnSurfaceVariant));
            tv.setTextSize(13);
            yearlyContainer.addView(tv);
            return;
        }
        for (Map.Entry<Integer, double[]> en : cd.yearTotals.descendingMap().entrySet()) {
            int year = en.getKey();
            double income = en.getValue()[0];
            double expense = en.getValue()[1];
            double net = income - expense;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            lp.bottomMargin = dp(4);
            row.setLayoutParams(lp);

            TextView tvYear = new TextView(this);
            tvYear.setText(getString(R.string.charts_year) + ": " + year);
            tvYear.setTypeface(Typeface.DEFAULT_BOLD);
            tvYear.setTextSize(14);
            tvYear.setTextColor(themeColor(com.google.android.material.R.attr.colorOnSurface));
            row.addView(tvYear);

            TextView tvLine = new TextView(this);
            tvLine.setText(getString(R.string.charts_income) + ": " + Fmt.money(income)
                    + " • " + getString(R.string.charts_expense) + ": " + Fmt.money(expense)
                    + "\n" + getString(R.string.charts_net) + ": " + Fmt.signedMoney(net));
            tvLine.setTextSize(13);
            tvLine.setTextColor(ContextCompat.getColor(this,
                    net >= 0 ? R.color.amountIncome : R.color.amountExpense));
            row.addView(tvLine);

            yearlyContainer.addView(row);
        }
    }
}
