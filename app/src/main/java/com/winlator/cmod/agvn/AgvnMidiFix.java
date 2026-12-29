/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.midi.MidiManager;

import java.io.File;
import java.util.AbstractMap;
import java.util.Locale;
import java.util.Map;

/**
 * A Windows game with MIDI files is silent where its music goes a way that ends nowhere (docs/agvn/nhac-midi.md).
 * There are two such ways, told apart by the game's files, and each is a fix over "Không có tiếng" only:
 * <ul>
 *   <li>winmm's midiOut (RPG Maker 2000 and 2003, old engines): the app's own MIDI player, "MIDI SoundFont" in the
 *   settings, which is off for every game ({@link #FIX});</li>
 *   <li>DirectMusic playing the file itself (RPG Maker XP, VX): Proton 9 plays none of it, Proton 10 does
 *   ({@link #needsNewerWine}, for {@link AgvnWine10Fix}).</li>
 * </ul>
 * A game of no known maker is offered both.
 */
final class AgvnMidiFix {
    static final String FIX = "midi-on", EXTRA = "midiSoundFont";
    /** Music lies in "Music", "Audio/BGM", "data/bgm": this deep and no deeper, and not in a folder of thousands. */
    private static final int DEPTH = 3, MOST = 5000;
    /** The folder searched last, and whether it has MIDI files. */
    private static volatile Map.Entry<File, Boolean> searched;

    /** What is to run after the last {@link #search} asked for: the player may have asked again meanwhile. */
    private static Runnable next;

    private AgvnMidiFix() {}

    /**
     * On the UI thread, before the fixes for {@code symptom} are asked for: the game's folder is searched on another
     * thread when they depend on it, then {@code then} runs on the UI thread; at once for any other problem.
     */
    static void search(Activity a, Shortcut s, String symptom, Runnable then) {
        if (!AgvnWine11Fix.SOUND.equals(symptom) || AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER))) {
            then.run();
            return;
        }
        next = then;
        new Thread(() -> {
            search(AgvnEngineLogs.gameDir(s));
            a.runOnUiThread(() -> {
                if (next != then) return;
                next = null;
                if (!a.isFinishing() && !a.isDestroyed()) then.run();
            });
        }, "AgvnMidiFix").start();
    }

    /** Thousands of files on a phone's shared storage: off the UI thread. The answer stands until the next search. */
    static void search(File gameDir) {
        searched = new AbstractMap.SimpleImmutableEntry<>(gameDir, hasMidi(gameDir));
    }

    private static boolean midi(File gameDir) {
        Map.Entry<File, Boolean> last = searched;
        return last != null && gameDir != null && gameDir.equals(last.getKey()) ? last.getValue() : hasMidi(gameDir);
    }

    /** The app's MIDI player for a game that has MIDI files and does not use it; else null. After {@link #search}. */
    static AgvnFixes.Fix fix(Context a, Shortcut s) {
        if (!s.getExtra(EXTRA, s.container.getMIDISoundFont()).isEmpty()) return null;
        File dir = AgvnEngineLogs.gameDir(s);
        return AgvnRgssGame.canRun(dir) || !midi(dir) ? null
                : new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_fix_midi), MidiManager.DEFAULT_SF2_FILE);
    }

    /** The game's MIDI files may go to DirectMusic, which plays them from Proton 10 on. */
    static boolean needsNewerWine(File gameDir) {
        return !AgvnEasyRpgGame.canRun(gameDir) && midi(gameDir);
    }

    static boolean hasMidi(File gameDir) {
        return gameDir != null && find(gameDir, DEPTH, new int[]{MOST});
    }

    private static boolean find(File dir, int deeper, int[] left) {
        File[] files = AgvnRgssGame.list(dir);
        for (File f : files) {
            String name = f.getName().toLowerCase(Locale.ROOT);
            if (name.endsWith(".mid") || name.endsWith(".midi")) return true;
            if (--left[0] <= 0) return false;
        }
        if (deeper > 0) for (File f : files) {
            if (f.isDirectory() && find(f, deeper - 1, left)) return true;
            if (left[0] <= 0) return false;
        }
        return false;
    }
}
