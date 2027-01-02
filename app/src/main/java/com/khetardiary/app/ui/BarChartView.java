package com.khetardiary.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;

import com.khetardiary.app.R;
import com.khetardiary.app.util.Fmt;

import java.util.Locale;

/** Lightweight bar chart: grouped two-series bars or a single signed series. */
public class BarChartView extends View {

    private String[] labels = new String[0];
    private double[] a = new double[0];
    private double[] b = null;
    private String legendA = "";
    private String legendB = "";
    private boolean signColored = false;
    private boolean twoSeries = false;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int colorA, colorB, colorText, colorGrid, colorSurface;

    public BarChartView(Context c, @Nullable AttributeSet attrs) {
        super(c, attrs);
        setWillNotDraw(false);
        colorA = ContextCompatColor(c, R.color.amountIncome);
        colorB = ContextCompatColor(c, R.color.amountExpense);
        colorText = themeColor(c, com.google.android.material.R.attr.colorOnSurfaceVariant);
        colorGrid = themeColor(c, com.google.android.material.R.attr.colorOutlineVariant);
        colorSurface = themeColor(c, com.google.android.material.R.attr.colorSurface);
    }

    private static int ContextCompatColor(Context c, int res) {
        return androidx.core.content.ContextCompat.getColor(c, res);
    }

    private static int themeColor(Context c, int attr) {
        TypedValue tv = new TypedValue();
        if (c.getTheme().resolveAttribute(attr, tv, true)) {
            if (tv.resourceId != 0) return androidx.core.content.ContextCompat.getColor(c, tv.resourceId);
            return tv.data;
        }
        return 0xFF000000;
    }

    /** Two positive series (e.g. income vs expense). */
    public void setTwoSeries(String[] labels, double[] a, double[] b, String legendA, String legendB) {
        this.labels = labels == null ? new String[0] : labels;
        this.a = a == null ? new double[0] : a;
        this.b = b == null ? new double[0] : b;
        this.legendA = legendA == null ? "" : legendA;
        this.legendB = legendB == null ? "" : legendB;
        this.twoSeries = true;
        this.signColored = false;
        invalidate();
    }

    /** Single series; positive bars green and negative bars red. */
    public void setSignedSeries(String[] labels, double[] values) {
        this.labels = labels == null ? new String[0] : labels;
        this.a = values == null ? new double[0] : values;
        this.b = null;
        this.twoSeries = false;
        this.signColored = true;
        invalidate();
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        textPaint.setColor(colorText);
        textPaint.setTextSize(sp(10));
        textPaint.setTextAlign(Paint.Align.CENTER);

        int n = labels.length;
        double maxV = 0, minV = 0;
        for (int i = 0; i < a.length; i++) {
            maxV = Math.max(maxV, a[i]);
            minV = Math.min(minV, a[i]);
        }
        if (b != null) {
            for (int i = 0; i < b.length; i++) {
                maxV = Math.max(maxV, b[i]);
                minV = Math.min(minV, b[i]);
            }
        }
        if (n == 0 || (maxV == 0 && minV == 0)) {
            textPaint.setTextSize(sp(13));
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(getContext().getString(R.string.charts_no_data), w / 2f, h / 2f, textPaint);
            return;
        }

        float top = dp(6);
        if (twoSeries) {
            // legend
            float lx = dp(6), ly = dp(8);
            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setTextSize(sp(10.5f));
            paint.setColor(colorA);
            RectF sw = new RectF(lx, ly - dp(8), lx + dp(10), ly + dp(2));
            canvas.drawRoundRect(sw, dp(2), dp(2), paint);
            canvas.drawText(legendA, lx + dp(14), ly, textPaint);
            float off = lx + dp(14) + textPaint.measureText(legendA) + dp(14);
            paint.setColor(colorB);
            sw = new RectF(off, ly - dp(8), off + dp(10), ly + dp(2));
            canvas.drawRoundRect(sw, dp(2), dp(2), paint);
            canvas.drawText(legendB, off + dp(14), ly, textPaint);
            top = dp(24);
        }

        float bottom = h - dp(26);
        float chartH = bottom - top;
        if (chartH <= 0) return;

        double range = maxV - minV;
        if (range <= 0) range = 1;
        // round up max a little for headroom
        double niceMax = maxV > 0 ? niceCeil(maxV) : 0;
        double niceMin = minV < 0 ? -niceCeil(-minV) : 0;
        if (niceMax == 0 && niceMin == 0) niceMax = 1;
        double total = niceMax - niceMin;
        float zeroY = (float) (top + (niceMax / total) * chartH);

        // grid lines (min, zero, max)
        paint.setStrokeWidth(dp(1));
        paint.setColor(colorGrid);
        float left = dp(2), right = w - dp(2);
        if (niceMax > 0) canvas.drawLine(left, top, right, top, paint);
        if (niceMin < 0) canvas.drawLine(left, bottom, right, bottom, paint);
        paint.setStrokeWidth(dp(1.4f));
        canvas.drawLine(left, zeroY, right, zeroY, paint);

        // y-axis max / min labels
        textPaint.setTextSize(sp(9));
        textPaint.setColor(colorText);
        textPaint.setTextAlign(Paint.Align.LEFT);
        if (niceMax > 0) canvas.drawText(compact(niceMax), left + dp(2), top + sp(10), textPaint);
        if (niceMin < 0) canvas.drawText(compact(niceMin), left + dp(2), bottom - dp(2), textPaint);

        float groupW = (right - left) / n;
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < n; i++) {
            float gx = left + i * groupW;
            float cx = gx + groupW / 2f;
            if (twoSeries) {
                double va = i < a.length ? a[i] : 0;
                double vb = b != null && i < b.length ? b[i] : 0;
                float bw = Math.min(groupW * 0.30f, dp(26));
                drawBar(canvas, cx - bw * 0.6f, zeroY, bw, va, niceMax, niceMin, chartH, top, bottom, colorA);
                drawBar(canvas, cx + bw * 0.6f, zeroY, bw, vb, niceMax, niceMin, chartH, top, bottom, colorB);
            } else {
                double v = i < a.length ? a[i] : 0;
                float bw = Math.min(groupW * 0.48f, dp(38));
                int col = v < 0 ? colorB : colorA;
                drawBar(canvas, cx, zeroY, bw, v, niceMax, niceMin, chartH, top, bottom, col);
            }
        }

        // x labels
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(sp(10));
        textPaint.setColor(colorText);
        float baseY = h - dp(8);
        for (int i = 0; i < n; i++) {
            String lbl = labels[i] == null ? "" : labels[i];
            if (lbl.length() > 9) lbl = lbl.substring(0, 8) + "…";
            float cx = left + i * groupW + groupW / 2f;
            canvas.drawText(lbl, cx, baseY, textPaint);
        }
    }

    private void drawBar(Canvas canvas, float cx, float zeroY, float bw, double v,
                         double niceMax, double niceMin, float chartH, float top, float bottom, int color) {
        if (v == 0) return;
        double total = niceMax - niceMin;
        float y = (float) (top + (niceMax - v) / total * chartH);
        float l = cx - bw / 2f;
        float r = cx + bw / 2f;
        float topY = Math.min(y, zeroY);
        float botY = Math.max(y, zeroY);
        if (botY - topY < dp(1.5f)) {
            if (v > 0) topY = botY - dp(1.5f);
            else botY = topY + dp(1.5f);
        }
        paint.setColor(color);
        RectF rect = new RectF(l, topY, r, botY);
        canvas.drawRoundRect(rect, dp(4), dp(4), paint);

        // value label for single-series (signed) chart
        if (!twoSeries) {
            textPaint.setTextSize(sp(9));
            textPaint.setColor(colorText);
            textPaint.setTextAlign(Paint.Align.CENTER);
            String txt = compact(v);
            float ly = v >= 0 ? topY - dp(3) : botY + sp(10);
            if (ly < top + sp(8)) ly = topY + sp(10);
            if (ly > bottom) ly = botY - dp(3);
            canvas.drawText(txt, cx, ly, textPaint);
        }
    }

    private static double niceCeil(double v) {
        if (v <= 0) return 0;
        double mag = Math.pow(10, Math.floor(Math.log10(v)));
        double f = v / mag;
        double nf;
        if (f <= 1) nf = 1;
        else if (f <= 2) nf = 2;
        else if (f <= 5) nf = 5;
        else nf = 10;
        return nf * mag;
    }

    private static String compact(double v) {
        double abs = Math.abs(v);
        String sign = v < 0 ? "-" : "";
        if (abs >= 10000000) return sign + "₹" + Fmt.num(abs / 10000000.0) + "Cr";
        if (abs >= 100000) return sign + "₹" + Fmt.num(abs / 100000.0) + "L";
        if (abs >= 1000) return sign + "₹" + Fmt.num(Math.round(abs / 100.0) / 10.0) + "k";
        return sign + "₹" + String.format(Locale.US, "%.0f", abs);
    }
}
