/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.LocaleManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;
import android.os.LocaleList;
import android.preference.PreferenceManager;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;

import java.util.Locale;

/**
 * The app's language, picked in Cài đặt ("Ngôn ngữ · Language"): Vietnamese, English, Thai, Indonesian, Filipino,
 * Simplified Chinese, or the phone's own. Vietnamese until the player picks another, whatever the phone's language:
 * many Vietnamese players keep their phone in English, and the app is made for them first. Each activity takes it in
 * attachBaseContext ({@link #wrap}), so it stays through a turn of the screen, and so does the app's own context
 * (AgvnApp); a new pick restarts the screen it was made on. A language the app has no text for shows Vietnamese.
 * <p>On Android 13 and later the pick is also Android's own language for the app ({@link #toAndroid}), which every
 * screen and the app's texts then take from Android itself: with {@link #wrap} alone, a POCO F8 Pro (HyperOS 3,
 * 09/11/2026) showed its screens in Chinese while Tiếng Việt was picked, and another pick changed nothing.
 * <p>Phones sold in China opened the app in Chinese and no pick changed it (02/12/2026): an Android before 13 has
 * only {@link #wrap}, which those ROMs do not keep to, and one that will not take the app's language from
 * {@link #toAndroid} is left the same way. So the pick is also put on the texts of every screen as it is made
 * ({@link #enforce}, AgvnLanguageGuard), and it is Android's language for the app from the first start, before the
 * player picks: Vietnamese, as said above.
 */
public final class AgvnLanguage {
    static final String PREF = "agvn_language", SYSTEM = "system", VIETNAMESE = "vi";
    /** The choices: Android's code (values-&lt;code&gt;), and the name in that language. */
    static final String[][] CHOICES = {{"vi", "Tiếng Việt"}, {"en", "English"}, {"th", "ไทย"},
            {"in", "Bahasa Indonesia"}, {"tl", "Filipino"}, {"zh-CN", "简体中文"}};

    private AgvnLanguage() {}

    /** The code picked: one of {@link #CHOICES}, or {@link #SYSTEM}; Vietnamese when none was. */
    static String picked(Context ctx) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx);
        return prefs.getString(PREF, VIETNAMESE);
    }

    /** True once the player picked a language: the first start asks (AgvnLanguageActivity). */
    public static boolean chosen(Context ctx) {
        return PreferenceManager.getDefaultSharedPreferences(ctx).contains(PREF);
    }

    /**
     * Keeps {@code code} as the app's language, for the screens opened from now on and for the app's own texts (its
     * context was wrapped as the app started, AgvnApp); the screen showing gets it once it is made again: by Android
     * when this returns true ({@link #toAndroid}), else by the caller.
     */
    static boolean choose(Context ctx, String code) {
        PreferenceManager.getDefaultSharedPreferences(ctx).edit().putString(PREF, code).commit();
        AgvnDoctor.forgetCatalog(); // its texts are the old language's
        boolean remade = toAndroid(ctx, code);
        enforce(ctx, ctx.getApplicationContext().getResources()); // the app's own texts, where Android did not
        return remade;
    }

    /**
     * Puts the language picked on {@code res} where it shows another: the texts of a screen as it is made, the app's
     * own. Nothing is done when the language is the one picked already, which is so wherever {@link #wrap} or
     * Android's own language for the app was kept to. True when it changed the texts' language.
     */
    static boolean enforce(Context ctx, android.content.res.Resources res) {
        try {
            Locale want = locale(picked(ctx), Locale.getDefault());
            Configuration now = res.getConfiguration();
            if (sameLanguage(now.getLocales().get(0), want)) return false;
            Configuration config = new Configuration(now);
            config.setLocale(want);
            config.setLocales(new LocaleList(want));
            res.updateConfiguration(config, res.getDisplayMetrics());
            return true;
        } catch (RuntimeException e) {
            return false; // the phone's language, rather than no screen
        }
    }

    /** True when texts for {@code shown} are those for {@code want}: one language, by any of its names. */
    static boolean sameLanguage(Locale shown, Locale want) {
        return shown != null && want != null && folder(shown.getLanguage()).equals(folder(want.getLanguage()));
    }

    /** A language under the name Android's folders have it: "id" is "in", "fil" is "tl". */
    private static String folder(String language) {
        return language.equals("id") ? "in" : language.equals("fil") ? "tl" : language;
    }

    /**
     * Android 13+: {@code code} as Android's language for the app (LocaleManager; none for {@link #SYSTEM}, which is the
     * phone's). True when that changed it: Android then makes the app's screens again in it.
     */
    static boolean toAndroid(Context ctx, String code) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false;
        try {
            LocaleManager manager = ctx.getSystemService(LocaleManager.class);
            if (manager == null) return false;
            LocaleList want = SYSTEM.equals(code) ? LocaleList.getEmptyLocaleList()
                    : new LocaleList(locale(code, Locale.getDefault()));
            if (want.equals(manager.getApplicationLocales())) return false;
            manager.setApplicationLocales(want);
            return true;
        } catch (RuntimeException e) {
            return false; // wrap() still gives the screens the language
        }
    }

    /**
     * At the app's start (AgvnApp): Android's language for the app is the one picked, also after an update, and
     * Vietnamese before the player has picked.
     */
    public static void sync(Context ctx) {
        toAndroid(ctx, picked(ctx));
    }

    /** The locale for {@code code}; for {@link #SYSTEM}, the phone's, under the codes the app's folders use. */
    static Locale locale(String code, Locale phone) {
        if (SYSTEM.equals(code)) {
            String lang = phone.getLanguage();
            if (lang.equals("fil")) return new Locale("tl", phone.getCountry());
            if (lang.equals("id")) return new Locale("in", phone.getCountry());
            return phone;
        }
        if ("zh-CN".equals(code)) return Locale.SIMPLIFIED_CHINESE;
        return new Locale(code);
    }

    /** "en", "th", "in", "tl", "zh" or "vi": the language whose texts show (game-problems-&lt;it&gt;.json). */
    static String textLanguage(Context ctx) {
        String lang = ctx.getResources().getConfiguration().getLocales().get(0).getLanguage();
        if (lang.equals("fil")) return "tl";
        if (lang.equals("id")) return "in";
        for (String[] c : CHOICES) if (c[0].startsWith(lang)) return lang;
        return VIETNAMESE;
    }

    /** {@code base} showing the language picked: for attachBaseContext of every activity and of the app. */
    public static Context wrap(Context base) {
        try {
            Locale locale = locale(picked(base), Locale.getDefault());
            Configuration config = new Configuration(); // the language only: the rest follows the phone (a turn)
            config.setLocale(locale);
            config.setLocales(new LocaleList(locale));
            return base.createConfigurationContext(config);
        } catch (RuntimeException e) {
            return base; // the phone's language, rather than no screen
        }
    }

    /** The picked language's name, for Cài đặt. */
    public static String summary(Context ctx) {
        String code = picked(ctx);
        for (String[] c : CHOICES) if (c[0].equals(code)) return c[1];
        return ctx.getString(R.string.agvn_language_system);
    }

    /** Cài đặt's choice: the languages, then the phone's; a new pick restarts {@code a} in it. */
    public static void showPicker(Activity a) {
        String[] names = new String[CHOICES.length + 1];
        for (int i = 0; i < CHOICES.length; i++) names[i] = CHOICES[i][1];
        names[CHOICES.length] = a.getString(R.string.agvn_language_system);
        String now = picked(a);
        int checked = CHOICES.length;
        for (int i = 0; i < CHOICES.length; i++) if (CHOICES[i][0].equals(now)) checked = i;
        new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_language_title)
                .setSingleChoiceItems(names, checked, (dialog, which) -> {
                    dialog.dismiss();
                    String code = which < CHOICES.length ? CHOICES[which][0] : SYSTEM;
                    if (code.equals(now)) return;
                    // Android makes the screen again when it took the language; where it did not, this does
                    if (!choose(a, code) || enforce(a, a.getResources())) a.recreate();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
