/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.Adler32;

/**
 * Tells whether a KiriKiri archive (.xp3) stores its files as they are, or locked with a game's own key. KiriKiri
 * keeps, for each file, the Adler-32 sum of its real content ({@link AgvnXp3.Entry#adler}): the app unpacks a few
 * small files and compares. A sum that differs means the content is scrambled: only the game's own exe (on Windows)
 * can read it, and AGVN's KiriKiri engine ({@link AgvnKrkr2Game}) cannot. Nothing is guessed from the game's name,
 * and the app holds no key. Pure Java (JVM-testable).
 */
final class AgvnXp3Lock {
    /** PLAIN: checked, readable. LOCKED: scrambled. STRANGE: not an archive the app reads. UNCHECKED: no small file. */
    enum State { PLAIN, LOCKED, STRANGE, UNCHECKED }

    /** The script KiriKiri starts a game with; an archive that holds it is one the engine can start from. */
    static final String STARTUP = "startup.tjs";
    private static final int FILE_LIMIT = 4 << 20, CHECKED = 3;

    private AgvnXp3Lock() {}

    /** True when the archive is one a game starts from: its index is readable and names startup.tjs at its root. */
    static boolean holdsStartup(File xp3) {
        try {
            for (AgvnXp3.Entry e : AgvnXp3.find(xp3, STARTUP)) if (isStartup(e)) return true;
        } catch (IOException | RuntimeException strange) {
            return false;
        }
        return false;
    }

    private static boolean isStartup(AgvnXp3.Entry e) {
        return STARTUP.equalsIgnoreCase(e.path);
    }

    /** Unpacks startup.tjs when it is there and the smallest files, up to three, and compares their sums. */
    static State check(File xp3) {
        try {
            if (!marked(xp3)) return State.STRANGE;
            List<AgvnXp3.Entry> small = new ArrayList<>();
            for (AgvnXp3.Entry e : AgvnXp3.find(xp3, null)) {
                if (e.adler != null && e.size > 0 && e.size <= FILE_LIMIT) small.add(e);
            }
            small.sort((a, b) -> isStartup(a) != isStartup(b) ? (isStartup(a) ? -1 : 1) : Long.compare(a.size, b.size));
            if (small.isEmpty()) return State.UNCHECKED;
            for (AgvnXp3.Entry e : small.subList(0, Math.min(CHECKED, small.size()))) {
                byte[] content = content(xp3, e);
                if (content == null) return State.LOCKED;
                Adler32 sum = new Adler32();
                sum.update(content, 0, content.length);
                if ((int) sum.getValue() != e.adler) return State.LOCKED;
                if (isStartup(e) && !AgvnKrkr2Game.looksLikeScript(content)) return State.LOCKED;
            }
            return State.PLAIN;
        } catch (IOException | RuntimeException e) {
            return State.STRANGE;
        }
    }

    private static boolean marked(File xp3) throws IOException {
        byte[] mark = new byte[AgvnXp3.MARK.length];
        try (RandomAccessFile f = new RandomAccessFile(xp3, "r")) {
            if (f.length() < mark.length) return false;
            f.readFully(mark);
        }
        return Arrays.equals(mark, AgvnXp3.MARK);
    }

    /** The file's real content, or null when what is stored does not unpack to a file of the size the index names. */
    private static byte[] content(File xp3, AgvnXp3.Entry e) {
        try {
            byte[] content = AgvnXp3.read(xp3, e, FILE_LIMIT);
            return content != null && content.length == e.size ? content : null;
        } catch (IOException notWhatTheIndexSays) {
            return null;
        }
    }
}
