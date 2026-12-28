/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.util.Log;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.Collections;
import java.util.List;

/**
 * Why Godot ended a "Chạy nhẹ" game before its first frame ({@link AgvnGodotActivity}): the error in Godot's log of
 * the run (--log-file) that says it, such as "Cannot open resource pack" or a script that does not compile; the box
 * that tells the player is {@link AgvnLightFailure}'s. Pure Java (JVM-testable) except {@link #ask}.
 */
final class AgvnGodotFailure {
    static final int MAX_LENGTH = 300;

    private AgvnGodotFailure() {}

    /** Tells the player why the game did not open; {@code windows} (null for a game without an exe) or {@code close} next. */
    static void ask(Activity activity, File gameDir, String logPath, Runnable windows, Runnable close) {
        String error = reason(logPath);
        String why = error.isEmpty() ? "Godot stopped before its first frame" : error;
        Log.w("AGVN", "Godot ended before its first frame: " + why);
        AgvnLightSession.shown(activity, why); // this dialog offers the fix; the library does not ask again
        AgvnLightFailure.ask(activity, AgvnLightFailure.reason(error), error, gameDir, windows, close);
    }

    /** The error in the log at {@code logPath} that says why, or "" when it has none (or there is no log). */
    static String reason(String logPath) {
        File log = logPath != null ? new File(logPath) : null;
        return reason(log != null && log.isFile() ? FileUtils.readLines(log) : Collections.emptyList());
    }

    /**
     * The first "ERROR:", "SCRIPT ERROR:" or "USER ERROR:" line of Godot's log with a cause the app knows, else the
     * first of all, without that word, cut short: Godot also writes errors it goes on after.
     */
    static String reason(List<String> lines) {
        String first = "";
        for (String raw : lines) {
            String line = raw.trim();
            if (!line.startsWith("ERROR:") && !line.startsWith("SCRIPT ERROR:") && !line.startsWith("USER ERROR:")) continue;
            String message = line.substring(line.indexOf(':') + 1).trim();
            if (message.isEmpty()) continue;
            String cut = message.length() > MAX_LENGTH ? message.substring(0, MAX_LENGTH) + "…" : message;
            if (AgvnLightFailure.reason(message) != AgvnLightFailure.Reason.SCRIPT) return cut;
            if (first.isEmpty()) first = cut;
        }
        return first;
    }
}
