package com.khetardiary.app.util;

import android.content.Context;

import com.khetardiary.app.R;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Formatting and label helpers (Indian money grouping, dates, category labels). */
public final class Fmt {

    private Fmt() {
    }

    public static String money(double v) {
        DecimalFormat df = new DecimalFormat("#,##,##0.##", DecimalFormatSymbols.getInstance(Locale.US));
        return "₹" + df.format(v);
    }

    public static String signedMoney(double v) {
        DecimalFormat df = new DecimalFormat("#,##,##0.##", DecimalFormatSymbols.getInstance(Locale.US));
        return (v < 0 ? "-₹" : "₹") + df.format(Math.abs(v));
    }

    /** Number without trailing .0 (for quantity, area). */
    public static String num(double v) {
        if (Math.abs(v - Math.rint(v)) < 0.00001) {
            return String.valueOf((long) Math.rint(v));
        }
        DecimalFormat df = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));
        return df.format(v);
    }

    public static String percent(double v) {
        return num(v) + "%";
    }

    public static String date(long millis) {
        return new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date(millis));
    }

    public static String dateShort(long millis) {
        return new SimpleDateFormat("dd MMM", Locale.getDefault()).format(new Date(millis));
    }

    public static String dateTime(long millis) {
        return new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date(millis));
    }

    public static String time(long millis) {
        return new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date(millis));
    }

    /** Month label like "Dec 2026" from a Calendar year and month (0-based). */
    public static String monthLabel(int year, int month) {
        Calendar c = Calendar.getInstance();
        c.set(year, month, 1, 0, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        return new SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(c.getTime());
    }

    // ------------------------------------------------------------ Units
    public static String[] unitKeys() {
        return new String[]{"acre", "hectare", "guntha", "bigha"};
    }

    public static String unit(Context c, String key) {
        if (key == null) return "";
        switch (key) {
            case "acre": return c.getString(R.string.unit_acre);
            case "hectare": return c.getString(R.string.unit_hectare);
            case "guntha": return c.getString(R.string.unit_guntha);
            case "bigha": return c.getString(R.string.unit_bigha);
            default: return key;
        }
    }

    // ------------------------------------------------------------ Seasons
    public static String[] seasonKeys() {
        return new String[]{"kharif", "rabi", "summer", "perennial"};
    }

    public static String season(Context c, String key) {
        if (key == null) return "";
        switch (key) {
            case "kharif": return c.getString(R.string.season_kharif);
            case "rabi": return c.getString(R.string.season_rabi);
            case "summer": return c.getString(R.string.season_summer);
            case "perennial": return c.getString(R.string.season_perennial);
            default: return key;
        }
    }

    // ------------------------------------------------------------ Expense types
    public static String[] expenseTypeKeys() {
        return new String[]{"seeds", "fertilizer", "medicine", "labour", "irrigation",
                "equipment", "transport", "land", "other"};
    }

    /** Maps old keys (pesticide / machinery) and blanks to the current canonical keys. */
    public static String canonicalExpenseType(String key) {
        if (key == null) return "other";
        switch (key) {
            case "seeds":
            case "fertilizer":
            case "medicine":
            case "labour":
            case "irrigation":
            case "equipment":
            case "transport":
            case "land":
            case "other":
                return key;
            case "pesticide":
                return "medicine";
            case "machinery":
                return "equipment";
            default:
                return "other";
        }
    }

    public static String expenseType(Context c, String key) {
        if (key == null) return "";
        switch (canonicalExpenseType(key)) {
            case "seeds": return c.getString(R.string.exp_seeds);
            case "fertilizer": return c.getString(R.string.exp_fertilizer);
            case "medicine": return c.getString(R.string.exp_medicine);
            case "labour": return c.getString(R.string.exp_labour);
            case "irrigation": return c.getString(R.string.exp_irrigation);
            case "equipment": return c.getString(R.string.exp_equipment);
            case "transport": return c.getString(R.string.exp_transport);
            case "land": return c.getString(R.string.exp_land);
            case "other":
            default: return c.getString(R.string.exp_other);
        }
    }

    // ------------------------------------------------------------ Payment status
    public static String normalizePaymentStatus(String status) {
        return "unpaid".equalsIgnoreCase(status) ? "unpaid" : "paid";
    }

    public static boolean isUnpaid(String status) {
        return "unpaid".equalsIgnoreCase(status);
    }

    public static String paymentStatus(Context c, String status) {
        return c.getString(isUnpaid(status) ? R.string.status_unpaid : R.string.status_paid);
    }

    /** Trim a string safely: null-safe. */
    public static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
