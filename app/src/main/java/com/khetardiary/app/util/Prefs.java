package com.khetardiary.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Tiny wrapper around SharedPreferences for app-wide settings. */
public final class Prefs {
    private static final String FILE = "khetar_prefs";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_THEME = "theme";
    private static final String KEY_PIN_HASH = "pin_hash";
    private static final String KEY_BG_AT = "background_at";

    public static final int THEME_SYSTEM = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static boolean hasLanguage(Context c) {
        return sp(c).contains(KEY_LANGUAGE);
    }

    public static String getLanguage(Context c) {
        return sp(c).getString(KEY_LANGUAGE, "en");
    }

    public static void setLanguage(Context c, String lang) {
        sp(c).edit().putString(KEY_LANGUAGE, lang).apply();
    }

    public static int getTheme(Context c) {
        return sp(c).getInt(KEY_THEME, THEME_SYSTEM);
    }

    public static void setTheme(Context c, int mode) {
        sp(c).edit().putInt(KEY_THEME, mode).apply();
    }

    // ------------------------------------------------------------ PIN lock

    public static boolean hasPin(Context c) {
        return !sp(c).getString(KEY_PIN_HASH, "").isEmpty();
    }

    public static void setPin(Context c, String pin) {
        sp(c).edit().putString(KEY_PIN_HASH, sha256(pin)).apply();
    }

    public static void clearPin(Context c) {
        sp(c).edit().remove(KEY_PIN_HASH).putLong(KEY_BG_AT, 0).apply();
    }

    public static boolean checkPin(Context c, String pin) {
        String saved = sp(c).getString(KEY_PIN_HASH, "");
        return !saved.isEmpty() && pin != null && saved.equals(sha256(pin));
    }

    /** Timestamp when the app last went to background (0 = none), used to re-lock after a while. */
    public static long getBackgroundAt(Context c) {
        return sp(c).getLong(KEY_BG_AT, 0);
    }

    public static void setBackgroundAt(Context c, long ms) {
        sp(c).edit().putLong(KEY_BG_AT, ms).apply();
    }

    private static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(s.hashCode());
        }
    }
}
