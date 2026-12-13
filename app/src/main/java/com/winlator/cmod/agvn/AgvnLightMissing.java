/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * The files an HTML game in "Chạy nhẹ" asked for that its folder does not have, from its last session
 * ({@link AgvnLightSession}): told in "Tự sửa lỗi" when the player reports what such files cause. Mô Phỏng Xuất Trong
 * Tha Ga (NW.js, Meizu Lucky 08, 13/12/2026) was reported black: its title picture, backgrounds and faces were not in
 * the copy on the phone, and "Tự sửa lỗi" offered only "Chạy bằng Windows", where the game closed in 22 s. No setting
 * brings back a file the copy lacks. Pure Java but {@link #note}.
 */
final class AgvnLightMissing {
    /** At most this many named. */
    static final int NAMED = 3;
    private static final String NOT_FOUND = "(not-found";

    private AgvnLightMissing() {}

    /** The files {@code p}, a session of the game named {@code game}, asked for and its folder has not; none else. */
    static List<String> files(Properties p, String game) {
        List<String> out = new ArrayList<>();
        if (p == null || game == null || !game.equals(p.getProperty(AgvnLightSession.NAME))) return out;
        Set<String> seen = new LinkedHashSet<>();
        for (String key : new String[]{AgvnLightSession.STAND_IN, AgvnLightSession.MISSING}) {
            for (String item : p.getProperty(key, "").split(" \\| ")) {
                int cut = item.indexOf(NOT_FOUND);
                if (cut > 0) seen.add(item.substring(0, cut).trim().replaceFirst("^/", ""));
            }
        }
        out.addAll(seen);
        return out;
    }

    /** "Lần chơi trước game thiếu …" for {@code s}'s last "Chạy nhẹ" session, or null when it lacked nothing. */
    static String note(Context ctx, Shortcut s) {
        if (!AgvnHtmlGame.RUNNER_HTML.equals(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER))) return null;
        List<String> files = files(AgvnLightSession.read(ctx), s.name);
        if (files.isEmpty()) {
            File last = AgvnLightSession.lastFile(ctx);
            files = files(last.isFile() ? AgvnPropsFile.load(last) : null, s.name);
        }
        if (files.isEmpty()) return null;
        String named = String.join(", ", files.subList(0, Math.min(NAMED, files.size())));
        return ctx.getString(R.string.agvn_light_missing_note, files.size(), named);
    }
}
