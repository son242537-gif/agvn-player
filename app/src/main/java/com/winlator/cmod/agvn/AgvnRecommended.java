/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * "Về khuyến nghị của AGVN" in a game's settings: the same as "Về cấu hình gốc của AGVN" of "Tự sửa lỗi"
 * ({@link AgvnFixApply#reset}). What it would give is worked out on a copy of the game's entry, so that the screen can
 * mark the settings that differ, and the mark never says otherwise than the button does.
 */
public final class AgvnRecommended {
    private AgvnRecommended() {}

    /** False for an entry the app did not add as a game: it does not know what to recommend. */
    public static boolean known(Shortcut s) {
        return !s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR).isEmpty();
    }

    public static void apply(Context ctx, Shortcut s) {
        AgvnFixApply.reset(ctx, s);
    }

    /** {@code s} with the recommended settings, as an entry of its own in the cache; reads files, not for the UI thread. */
    public static Shortcut of(Context ctx, Shortcut s) {
        File copy = new File(ctx.getCacheDir(), "agvn-recommended/entry.desktop");
        copy.getParentFile().mkdirs();
        AgvnLibraryFile.write(copy, withoutPictures(AgvnLibraryFile.read(s.file)));
        Shortcut best = new Shortcut(s.container, copy);
        AgvnFixApply.reset(ctx, best);
        return best;
    }

    /** The entry's text without its cover and icon, which would be read for nothing. */
    static String withoutPictures(String entry) {
        StringBuilder sb = new StringBuilder();
        for (String line : entry.split("\n", -1))
            if (!line.startsWith("customCoverArtPath=") && !line.startsWith("Icon=")) sb.append(line).append('\n');
        return sb.toString();
    }
}
