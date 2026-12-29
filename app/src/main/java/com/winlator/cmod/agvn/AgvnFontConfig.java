/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.core.FileUtils;

import java.io.File;

/**
 * "Tự sửa lỗi" for a Windows game whose text is missing: a fontconfig setup that finds the app's fonts. The system
 * files Wine runs on (imagefs) have fontconfig's rules in conf.avail but no conf.d that switches any of them on, and
 * their fonts.conf names the font folders of another app. So Wine sees none of the 20 fonts under usr/share/fonts, the
 * Chinese, Japanese and Korean ones among them, and gets no word on smoothing. Another Winlator put conf.d back for old
 * games that showed no text (hostei33/winlator-cn, 23/12/2026; the idea only).
 *
 * <p>It may change the look of the text, so it is a setting of the one game that needs it ({@link #EXTRA}); without it
 * nothing changes. Wine 9, 10 and 11 all read fontconfig (win32u.so).
 */
public final class AgvnFontConfig {
    static final String FIX = "font-config", EXTRA = "agvnFontConfig", ENV = "FONTCONFIG_FILE";
    /** The rules switched on: smoothed in grey, not in colours, and which font stands in for which. */
    static final String[] RULES = {"10-antialias", "10-no-sub-pixel", "30-metric-aliases", "40-nonlatin", "45-generic",
            "45-latin", "49-sansserif", "60-generic", "60-latin", "65-nonlatin"};
    private static volatile String note;

    private AgvnFontConfig() {}

    static AgvnFixes.Fix fix(Context a, Shortcut s) {
        return "1".equals(s.getExtra(EXTRA)) ? null
                : new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_fix_fonts), "1");
    }

    /** At launch, after the game's own variables; a FONTCONFIG_FILE of the player's stays. {@code root}: imagefs. */
    public static void apply(EnvVars env, Shortcut s, File root) {
        note = null;
        if (s == null || !"1".equals(s.getExtra(EXTRA)) || env.has(ENV)) return;
        File conf = new File(root, "usr/etc/fonts/agvn.conf");
        boolean written = FileUtils.writeString(conf, text(root));
        if (written) env.put(ENV, conf.getPath());
        note = written ? "Phông: game thấy thêm phông của app và dùng quy tắc làm mịn chữ (" + conf + ")"
                : "Phông: không ghi được " + conf;
    }

    /** Pure: the setup for the app's files under {@code root}. */
    static String text(File root) {
        String usr = root.getPath().replace('\\', '/') + "/usr/";
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\"?>\n<!DOCTYPE fontconfig SYSTEM \"fonts.dtd\">\n<fontconfig>\n");
        xml.append("<dir>").append(usr).append("share/fonts</dir>\n");
        for (String rule : RULES)
            xml.append("<include ignore_missing=\"yes\">").append(usr).append("etc/fonts/conf.avail/").append(rule).append(".conf</include>\n");
        return xml.append("<cachedir>").append(usr).append("var/cache/fontconfig</cachedir>\n</fontconfig>\n").toString();
    }

    /** The line for the session's events, once; null when the fix is off. */
    static String takeNote() {
        String n = note;
        note = null;
        return n;
    }
}
