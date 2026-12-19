package com.angkor.game;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;

import java.util.Locale;

/**
 * Applies the user's selected English or Khmer locale to Activity contexts.
 */
public class LocaleHelper {

    public static Context wrapContext(Context base) {
        SettingsManager settings = new SettingsManager(base);
        String lang = settings.getLanguage();
        Locale locale = new Locale(lang);
        Locale.setDefault(locale);

        Resources res = base.getResources();
        Configuration config = new Configuration(res.getConfiguration());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocale(locale);
            return base.createConfigurationContext(config);
        } else {
            config.locale = locale;
            res.updateConfiguration(config, res.getDisplayMetrics());
            return base;
        }
    }
}
