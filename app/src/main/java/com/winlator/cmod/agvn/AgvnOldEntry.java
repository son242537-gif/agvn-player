/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * A library entry the file manager made before it added games as "Thêm game" does: the exe and nothing else, so the game
 * runs without what the app sets for its kind (its profile, engine, language, screen and FPS for this phone, "Chạy
 * nhẹ"). When such a game shows a problem in the library, updating it is offered first ({@link AgvnFixes}): the
 * preview of "Thêm game", whose "Cập nhật" keeps the entry, its saves and what the player set ({@link AgvnReimport}).
 * Nothing is said while the game runs well.
 */
final class AgvnOldEntry {
    static final String FIX = "update-entry";

    private AgvnOldEntry() {}

    /** The offer for {@code s}, at the library only (the entry is written anew); null when it is no such entry. */
    static AgvnFixes.Fix fix(Activity a, Shortcut s) {
        if (!(a instanceof MainActivity)) return null;
        File exe = AgvnGameVersions.exeOf(s);
        return bare(s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR), exe)
                ? new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_fix_update_entry), exe.getPath()) : null;
    }

    /** True for an entry that does not know its game folder ({@code gameDir}: "") and starts an exe that is there. */
    static boolean bare(String gameDir, File exe) {
        return gameDir.isEmpty() && exe.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".exe") && exe.isFile();
    }

    static void open(Activity a, AgvnFixes.Fix fix) {
        AgvnImportDialog.previewFile((MainActivity) a, new File(fix.to), null);
    }
}
