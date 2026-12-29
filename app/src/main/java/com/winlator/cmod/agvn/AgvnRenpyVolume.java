/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.Intent;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.Map;

/**
 * "Đặt lại âm lượng của game" for a Ren'Py game in "Chạy nhẹ": Ren'Py keeps the player's sound levels with the
 * game, so one set to nothing (or a mixer muted) stays so at every start, and the game is silent though the phone
 * plays sound. Champion Of Realms (nubia NX769J, 09/12/2026) lost every sound as its music slider was dragged, and
 * kept none; "Tự sửa lỗi" had nothing for a "Chạy nhẹ" game's sound ("Không có tiếng…" offered Wine's ways only).
 * The fix asks the next start to put every level back to full and nothing muted (app/src/main/renpy/agvn_volume.py),
 * once. Every start also writes the levels to the game's log.txt.
 */
public final class AgvnRenpyVolume {
    static final String FIX = "renpy-volume";
    /** Shortcut extra: "1" until the next start puts the levels back. */
    static final String EXTRA = "agvnRenpyVolumeReset";
    /** On the runner's intent, and the environment main.py reads. */
    static final String INTENT = "agvnRenpyVolumeReset", ENV = "AGVN_RENPY_RESET_VOLUME";

    private AgvnRenpyVolume() {}

    /** The fix for a Ren'Py game set to "Chạy nhẹ"; else null. */
    static AgvnFixes.Fix fix(Context a, Shortcut s) {
        if (!applies(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER), s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR))) return null;
        return new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_fix_renpy_volume), "1");
    }

    /** Pure: the game starts on "Chạy nhẹ" ({@link AgvnRenpyGame#start}), on Ren'Py 8 or 7: both read the request. */
    static boolean applies(String runner, String gameDir) {
        if (!AgvnHtmlGame.RUNNER_RENPY.equals(runner) || gameDir.isEmpty()) return false;
        File dir = new File(gameDir);
        return AgvnRenpyGame.canRun(dir) || AgvnRenpyPy2.canTry(dir);
    }

    /** Applies the fix: the next start resets the levels; the caller saves. */
    static void apply(Shortcut s) {
        s.putExtra(EXTRA, "1");
    }

    /**
     * As the runner starts ({@code extras}: the shortcut's): true when this start resets the levels, put on {@code to}.
     * The shortcut forgets the request, so it happens once.
     */
    static boolean take(Context ctx, Intent from, Map<String, String> extras, Intent to) {
        if (!"1".equals(extras.get(EXTRA))) return false;
        to.putExtra(INTENT, true);
        Shortcut s = shortcutOf(ctx, from);
        if (s != null) {
            s.putExtra(EXTRA, null);
            s.saveData();
        }
        return true;
    }

    /** The shortcut the intent started, as AgvnHtmlGame.toWindows finds it; null when it is gone. */
    private static Shortcut shortcutOf(Context ctx, Intent from) {
        String path = from.getStringExtra("shortcut_path");
        if (path == null) return null;
        int id = from.getIntExtra("container_id", 0);
        if (id == 0) id = AgvnHtmlGame.containerIdIn(new File(path));
        Container container = new ContainerManager(ctx).getContainerById(id);
        return container != null ? new Shortcut(container, new File(path)) : null;
    }
}
