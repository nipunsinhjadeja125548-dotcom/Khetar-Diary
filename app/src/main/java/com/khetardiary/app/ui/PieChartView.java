package com.khetardiary.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;

import com.khetardiary.app.R;
import com.khetardiary.app.util.Fmt;

import java.util.Locale;

/** Lightweight pie chart with a legend, used for the expense breakdown. */
public class PieChartView extends View {

    private String[] labels = new String[0];
    private double[] values = new double[0];

    private static final int[] PALETTE = {
            0xFF2E7D32, 0xFFF9A825, 0xFF1565C0, 0xFFC62828, 0xFF6A1B9A,
            0xFF00897B, 0xFFEF6C00, 0xFF6D4C41, 0xFFAD1457, 0xFF546E7A
    };

    private final Paint piePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.text.TextPaint textPaint = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);
    private int colorText, colorText2;
    private final RectF arcRect = new RectF();

    public PieChartView(Context c, @Nullable AttributeSet attrs) {
        super(c, attrs);
        setWillNotDraw(false);
        colorText = themeColor(c, com.google.android.material.R.attr.colorOnSurface);
        colorText2 = themeColor(c, com.google.android.material.R.attr.colorOnSurfaceVariant);
    }

    private static int themeColor(Context c, int attr) {
        TypedValue tv = new TypedValue();
        if (c.getTheme().resolveAttribute(attr, tv, true)) {
            if (tv.resourceId != 0) return androidx.core.content.ContextCompat.getColor(c, tv.resourceId);
            return tv.data;
        }
        return 0xFF000000;
    }

    public void setData(String[] labels, double[] values) {
        this.labels = labels == null ? new String[0] : labels;
        this.values = values == null ? new double[0] : values;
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

        double total = 0;
        for (double v : values) if (v > 0) total += v;
        textPaint.setColor(colorText2);
        textPaint.setTextSize(sp(13));
        textPaint.setTextAlign(Paint.Align.CENTER);
        if (total <= 0) {
            canvas.drawText(getContext().getString(R.string.charts_no_data), w / 2f, h / 2f, textPaint);
            return;
        }

        float radius = Math.min(h * 0.36f, w * 0.24f);
        float cx = dp(12) + radius;
        float cy = h / 2f;
        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius);

        float start = -90f;
        piePaint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < values.length; i++) {
            if (values[i] <= 0) continue;
            float sweep = (float) (values[i] / total * 360.0);
            piePaint.setColor(PALETTE[i % PALETTE.length]);
            canvas.drawArc(arcRect, start, sweep, true, piePaint);
            start += sweep;
        }
        // donut hole
        piePaint.setColor(themeColor(getContext(), com.google.android.material.R.attr.colorSurfaceContainerLow));
        canvas.drawCircle(cx, cy, radius * 0.45f, piePaint);

        // legend
        float lx = cx + radius + dp(18);
        float maxTextW = w - lx - dp(8);
        float rowH = Math.min(dp(22), (h - dp(8)) / Math.max(1, values.length));
        float ly = (h - rowH * values.length) / 2f + rowH * 0.72f;
        float textSize = sp(11.5f);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setColor(colorText);
        for (int i = 0; i < values.length; i++) {
            if (values[i] <= 0) continue;
            piePaint.setColor(PALETTE[i % PALETTE.length]);
            canvas.drawRoundRect(new RectF(lx, ly - dp(9), lx + dp(10), ly + dp(1)), dp(2), dp(2), piePaint);

            String label = labels.length > i && labels[i] != null ? labels[i] : "";
            String pct = String.format(Locale.US, "%.1f%%", values[i] * 100.0 / total);
            String line = label + "  " + Fmt.money(values[i]) + " (" + pct + ")";
            // shrink text if too wide
            textPaint.setTextSize(textSize);
            float tw = textPaint.measureText(line);
            if (tw > maxTextW && maxTextW > dp(40)) {
                float scaled = textSize * (maxTextW / tw);
                textPaint.setTextSize(Math.max(scaled, sp(8.5f)));
                line = android.text.TextUtils.ellipsize(line, textPaint, maxTextW,
                        android.text.TextUtils.TruncateAt.END).toString();
            }
            canvas.drawText(line, lx + dp(15), ly, textPaint);
            ly += rowH;
        }
    }
}
