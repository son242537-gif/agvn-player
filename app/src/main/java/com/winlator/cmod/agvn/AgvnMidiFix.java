/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.midi.MidiManager;

import java.io.File;
import java.util.Locale;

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

    private AgvnMidiFix() {}

    /** The app's MIDI player for a game that has MIDI files and does not use it; else null. Reads the game's folder. */
    static AgvnFixes.Fix fix(Context a, Shortcut s) {
        if (!s.getExtra(EXTRA, s.container.getMIDISoundFont()).isEmpty()) return null;
        File dir = AgvnEngineLogs.gameDir(s);
        return AgvnRgssGame.canRun(dir) || !hasMidi(dir) ? null
                : new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_fix_midi), MidiManager.DEFAULT_SF2_FILE);
    }

    /** The game's MIDI files may go to DirectMusic, which plays them from Proton 10 on. */
    static boolean needsNewerWine(File gameDir) {
        return !AgvnEasyRpgGame.canRun(gameDir) && hasMidi(gameDir);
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
