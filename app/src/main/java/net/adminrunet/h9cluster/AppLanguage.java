package net.adminrunet.h9cluster;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.LocaleList;

import java.util.Locale;

/**
 * Language chosen inside H9 Cluster: follow the head unit, or force Russian or
 * English. Russian is the default resource set, so a head unit set to a
 * language the app does not ship (for example Arabic) shows Russian unless the
 * driver picks English here.
 */
public final class AppLanguage {
    public static final String FOLLOW_SYSTEM = "system";
    public static final String RUSSIAN = "ru";
    public static final String ENGLISH = "en";

    static final String KEY_LANGUAGE = "app_language";

    private AppLanguage() {
    }

    /** Unknown or missing values mean "follow the system". */
    public static String normalize(String tag) {
        if (RUSSIAN.equals(tag)) {
            return RUSSIAN;
        }
        if (ENGLISH.equals(tag)) {
            return ENGLISH;
        }
        return FOLLOW_SYSTEM;
    }

    public static String get(Context context) {
        return normalize(preferences(context).getString(KEY_LANGUAGE, null));
    }

    public static void set(Context context, String tag) {
        preferences(context)
                .edit()
                .putString(KEY_LANGUAGE, normalize(tag))
                .apply();
    }

    /**
     * Returns a context whose resources use the chosen language. With "follow
     * system" the context is returned unchanged, so existing behaviour stays
     * exactly as before until the driver picks a language.
     */
    public static Context wrap(Context base) {
        if (base == null) {
            return null;
        }
        String tag = get(base);
        if (FOLLOW_SYSTEM.equals(tag)) {
            return base;
        }
        Configuration configuration =
                new Configuration(base.getResources().getConfiguration());
        configuration.setLocales(new LocaleList(new Locale(tag)));
        return base.createConfigurationContext(configuration);
    }

    static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(
                SkinPreferences.PREFERENCES_NAME,
                Context.MODE_PRIVATE);
    }
}
