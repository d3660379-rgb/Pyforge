package com.pyforge.app;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Arrays;
import java.util.Locale;

/** Shows Russian for CIS system languages that have no translation of their own. */
public final class LocaleHelper {
    private LocaleHelper() { }

    public static Context wrap(Context base) {
        Locale locale = base.getResources().getConfiguration().getLocales().get(0);
        if (!Arrays.asList("be", "kk", "ky", "tg").contains(locale.getLanguage())) return base;
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(new Locale("ru", locale.getCountry()));
        return base.createConfigurationContext(config);
    }
}
