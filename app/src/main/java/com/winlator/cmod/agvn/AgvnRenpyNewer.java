/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * A Ren'Py game made with a later Ren'Py than the one of "Chạy nhẹ". Ren'Py 8.6 writes the expressions of a compiled
 * script (.rpyc) in a way 8.5 refuses, so such a game stopped at its first script there: "Could not load file
 * …/options.rpyc.", or "Could not load from archive options.rpyc.". One that comes with its .rpy files runs, as Ren'Py
 * compiles them again. (Packages built by Ren'Py 8.6.2, tried on 8.5.3, 29/12/2026.) The others go to Windows, on the
 * Ren'Py they came with. Once the app has a later Ren'Py ({@link AgvnRenpy86}, when its part is published; for the one
 * in the APK {@link #NEWEST} follows app/agvn-renpy.gradle, AgvnRenpyNewerTest compares them), these games get "Chạy
 * nhẹ" at their next start ({@link AgvnLightRecheck}). Pure Java.
 */
final class AgvnRenpyNewer {
    /** The Ren'Py in the APK, {major, minor}: the latest whose compiled scripts it reads. */
    static final int[] NEWEST = {8, 5};

    private AgvnRenpyNewer() {}

    /** The latest Ren'Py "Chạy nhẹ" can use, {major, minor}: the APK's, or the one in the part. */
    static int[] newest() {
        return AgvnRenpy86.published() ? AgvnRenpy86.NEWEST : NEWEST;
    }

    /** True for a game left to Windows: {@link #tooNew}, and the exe and the Python that Windows needs are there. */
    static boolean needsWindows(File gameDir) {
        return needsWindows(gameDir, newest());
    }

    static boolean needsWindows(File gameDir, int[] newest) {
        return gameDir != null && AgvnRenpyGame.hasWindowsPython(gameDir) && tooNew(gameDir, newest)
                && GameExeResolver.resolveExe(gameDir, GameExeResolver.Engine.RENPY) != null;
    }

    /** True when Ren'Py {@code newest} cannot read the game's scripts: a later one compiled them, and a source is missing. */
    static boolean tooNew(File gameDir, int[] newest) {
        File game = new File(gameDir, "game");
        return later(gameDir, newest) && compiledOnly(game, game);
    }

    /** True when the game was made with a later Ren'Py than {@code than}, as its build wrote down. */
    static boolean later(File gameDir, int[] than) {
        int[] v = AgvnRenpyWine.version(FileUtils.readString(new File(gameDir, "game/script_version.txt")));
        return v != null && (v[0] > than[0] || v[0] == than[0] && v[1] > than[1]);
    }

    /**
     * True when {@code dir}, in {@code game}, has a compiled script that Ren'Py cannot make again: one without its
     * source beside it, or in an archive, where Ren'Py reads no sources (unless a loose file takes its place). An
     * archive this app cannot read counts as one. The game's scripts lie at the top in most games: looked at first.
     */
    private static boolean compiledOnly(File game, File dir) {
        String[] names = dir.list();
        if (names == null) return false;
        Set<String> here = new HashSet<>(Arrays.asList(names));
        for (String n : names) {
            if (isCompiled(n) && !here.contains(n.substring(0, n.length() - 1))
                    && !here.contains(n.replace(".rpyc", "_ren.py"))) return true;
        }
        for (String n : names) {
            File f = new File(dir, n);
            if (n.endsWith(".rpa")) {
                Map<String, AgvnRpaArchive.Entry> packed = AgvnRpaArchive.index(f);
                if (packed.isEmpty()) return true;
                for (String in : packed.keySet()) if (isCompiled(in) && !new File(game, in).isFile()) return true;
            } else if (n.indexOf('.') < 0 && compiledOnly(game, f)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isCompiled(String name) {
        return name.endsWith(".rpyc") || name.endsWith(".rpymc");
    }
}
