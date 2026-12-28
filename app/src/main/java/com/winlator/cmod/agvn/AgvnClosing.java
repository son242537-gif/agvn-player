/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the game had said when the app asked it to close ({@link AgvnGracefulExit}): {@link AgvnDoctor} reads that and
 * nothing after it. Some games run well and crash each time they shut down, which the wait gives them the time for.
 * Counted, "Tự sửa lỗi" would ask the player, who was leaving, after every session, never keep the settings as good
 * ones, and take back a fix on trial that works. A crash that had begun by then counts, with all of its report.
 */
final class AgvnClosing {
    /** Wine's lines at that moment; null when the game was not asked, or when Wine had printed a crash by then. */
    private static List<String> said;
    /** The length of each of the game's engine logs at that moment; none when it was not asked. */
    private static Map<File, Long> logs = Collections.emptyMap();

    private AgvnClosing() {}

    /** A new game starts (AgvnSessionTrack.start). */
    static synchronized void reset() {
        said = null;
        logs = Collections.emptyMap();
    }

    /** The game of {@code s} is asked to close next: that is its end, and the player's doing. UI thread. */
    static void begin(Shortcut s) {
        AgvnSessionTrack.exitStarted();
        synchronized (AgvnClosing.class) {
            if (AgvnWineTail.get().crash().isEmpty()) said = AgvnWineTail.get().lines();
        }
        if (s != null) new Thread(() -> {
            try {
                noteLogs(AgvnEngineLogs.of(s));
            } catch (RuntimeException e) {
                Log.w("AGVN", "engine logs not measured", e); // then they are read to their end
            }
        }, "AgvnClosing").start();
    }

    static void noteLogs(List<File> files) {
        Map<File, Long> lengths = new HashMap<>();
        for (File f : files) lengths.put(f, f.length());
        synchronized (AgvnClosing.class) {
            logs = lengths;
        }
    }

    /** Wine's lines, for the doctor. */
    static synchronized List<String> lines() {
        return said != null ? said : AgvnWineTail.get().lines();
    }

    /** The crash Wine printed, for the doctor; empty when it came after the game was asked to close. */
    static synchronized List<String> crash() {
        return said != null ? Collections.emptyList() : AgvnWineTail.get().crash();
    }

    static synchronized Map<File, Long> logs() {
        return logs;
    }
}
