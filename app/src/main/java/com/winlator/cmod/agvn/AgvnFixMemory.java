/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * What ended a problem on this phone before: the next game with the same problem tries that first. A driver's fault
 * shows in game after game, and each of them went through the same fixes that do not help here, a start of the game
 * each. Only the order changes: every fix is still there, and nothing is put on a game by it. One file for the whole
 * phone, beside the games' own ({@link AgvnGoodConfig}); it stays on the phone.
 * <p>One that does not help another game is forgotten: it was that game, not the phone.
 */
final class AgvnFixMemory {
    static final String FILE = "agvn/doctor/phone.properties"; // the games' files begin with their container's number
    private static final String WORKED = "worked.";
    /** A game's state: the problem a button of the library's box was pressed for, and that fix; until a session ran. */
    private static final String PRESSED = "fixFor", PRESSED_KEY = "fixForKey";
    /**
     * The fixes that depend on the phone's GPU, driver or sound. Not those that go by the game (its language, mods,
     * exe, "Chạy nhẹ", settings that ran well), nor the slow ones: a game that a cheap fix mends would stay slow.
     */
    static final List<String> OF_THE_PHONE = Arrays.asList("dxvk-other", "dxvk-old", "dxvk-arm64ec", "driver-other",
            "render-sysmem", "render-gmem", "render-auto", "turnip-nolrz", "turnip-noubwc", AgvnTurnipChips.EARLY, AgvnTurnipChips.HINT, "async-off",
            "present-sync", AgvnPresentSync.FIX_NO_WAIT, "bcn-full", "wrapper-constants", "wrapper-clip", AgvnGpuAlloc.FIX,
            AgvnMemoryType.FIX_OPAQUE, AgvnMemoryType.FIX_AHB, AgvnBcnLayer.FIX, "bcn-cpu", "audio-other",
            AgvnDirectAudio.FIX);

    private AgvnFixMemory() {}

    /** {@code fixes} of {@code problem} with the one that worked on this phone first. */
    static void order(Context ctx, String problem, List<AgvnFixes.Fix> fixes) {
        order(load(ctx), problem, fixes);
    }

    static void order(Properties phone, String problem, List<AgvnFixes.Fix> fixes) {
        String worked = phone.getProperty(WORKED + problem);
        if (worked == null) return;
        for (int i = 1; i < fixes.size(); i++) {
            AgvnFixes.Fix fix = fixes.get(i);
            if (!worked.equals(AgvnFailedFix.key(fix.id, fix.to)) || !OF_THE_PHONE.contains(fix.id)) continue;
            fixes.remove(i); // behind a new start alone, which changes nothing and may be all it takes
            fixes.add(AgvnStartHang.FIX.equals(fixes.get(0).id) ? 1 : 0, fix);
            return;
        }
    }

    /** The trial in {@code state} ended {@code helped} or not ({@link AgvnRepair}): before the state forgets it. */
    static void trial(Context ctx, Properties state, boolean helped) {
        String fix = AgvnRepair.trying(state);
        if (!fix.isEmpty()) note(ctx, AgvnRepair.symptom(state), AgvnFailedFix.key(fix, state.getProperty(AgvnRepair.TO)), helped);
    }

    /** A button of the library's box over {@code problem} put {@code fix} on the game. The caller saves {@code state}. */
    static void pressed(Properties state, String problem, AgvnFixes.Fix fix) {
        state.setProperty(PRESSED, problem);
        state.setProperty(PRESSED_KEY, AgvnFailedFix.key(fix.id, fix.to));
    }

    /**
     * A session with the settings {@code ran} ended {@code well}, or with {@code problem} (null: none known), before
     * {@link AgvnFailedFix#ended} reads it: did the button pressed help?
     */
    static void afterGame(Context ctx, Properties state, Map<String, String> ran, boolean well, String problem) {
        Boolean helped = helped(state, ran, well, problem);
        String about = (String) state.remove(PRESSED), key = (String) state.remove(PRESSED_KEY);
        if (helped != null) note(ctx, about, key, helped);
    }

    /** Pure: null when the session does not tell, or the game ran without the button's fix. */
    static Boolean helped(Properties state, Map<String, String> ran, boolean well, String problem) {
        String about = state.getProperty(PRESSED), key = state.getProperty(PRESSED_KEY);
        if (about == null || key == null || !key.equals(AgvnFailedFix.ranWith(state, ran))) return null;
        return well ? Boolean.TRUE : about.equals(problem) ? Boolean.FALSE : null;
    }

    private static void note(Context ctx, String problem, String key, boolean helped) {
        Properties phone = load(ctx);
        if (!note(phone, problem, key, helped)) return;
        File f = new File(ctx.getFilesDir(), FILE), dir = f.getParentFile();
        if (dir != null) dir.mkdirs();
        AgvnPropsFile.store(phone, f, "AGVN Player: the fix that ended a problem on this phone");
    }

    /** Pure: true when {@code phone} changed. */
    static boolean note(Properties phone, String problem, String key, boolean helped) {
        String name = WORKED + problem;
        if (!helped) return key.equals(phone.getProperty(name)) && phone.remove(name) != null;
        return OF_THE_PHONE.contains(key.substring(0, key.indexOf('='))) && !key.equals(phone.setProperty(name, key));
    }

    static Properties load(Context ctx) {
        return AgvnPropsFile.load(new File(ctx.getFilesDir(), FILE));
    }
}
