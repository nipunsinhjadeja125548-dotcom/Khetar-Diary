package com.khetardiary.app.util;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/** Applies the chosen app language (English / Gujarati) to any Context. */
public final class LocaleHelper {

    private LocaleHelper() {
    }

    public static Context wrap(Context base) {
        String lang = Prefs.getLanguage(base);
        Locale locale = new Locale(lang);
        Locale.setDefault(locale);
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        return base.createConfigurationContext(config);
    }

    /** BCP-47 tag used for the speech recognizer. */
    public static String speechTag(Context c) {
        return "gu".equals(Prefs.getLanguage(c)) ? "gu-IN" : "en-IN";
    }
}
