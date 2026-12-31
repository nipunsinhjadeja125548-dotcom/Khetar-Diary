package com.khetardiary.app.util;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

/** Applies the chosen light / dark / system theme. */
public final class ThemeHelper {
    private static int applied = -1;

    private ThemeHelper() {
    }

    public static void apply(Context c) {
        int mode = Prefs.getTheme(c);
        int night = mode == Prefs.THEME_LIGHT ? AppCompatDelegate.MODE_NIGHT_NO
                : mode == Prefs.THEME_DARK ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        if (applied != night) {
            applied = night;
            AppCompatDelegate.setDefaultNightMode(night);
        }
    }
}
