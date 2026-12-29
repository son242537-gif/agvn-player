/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "Chạy nhẹ" for Ren'Py: a Ren'Py 8 game (Python 3) runs on Ren'Py 8.5.3 built for Android ({@link AgvnRenpyActivity},
 * app/agvn-renpy.gradle) instead of Wine: far lighter, cooler and kinder to the battery. Ren'Py 6 and 7 games
 * (Python 2) run in Wine, unless the player tries them on "Chạy nhẹ" ({@link AgvnRenpyPy2}; for a new one,
 * {@link AgvnRenpy7Default}). The game's files are read where they are; nothing in the game folder is changed except
 * what Ren'Py itself writes there on a PC (saves, cache, log) and, on the lower "Đồ họa" steps, the image cache cap
 * that Wine writes too ({@link AgvnRenpyCache}). A game made with a later Ren'Py than that: {@link AgvnRenpy86}. Pure
 * Java (JVM-testable) except start().
 */
public final class AgvnRenpyGame {
    /** game/script_version.txt, which Ren'Py's build writes: "(8, 3, 7)", the Ren'Py the game was made with. */
    private static final Pattern SCRIPT_VERSION = Pattern.compile("^\\s*\\(?\\s*(\\d+)");

    private AgvnRenpyGame() {}

    /** The Python of a Ren'Py game: 3 for Ren'Py 8, 2 for Ren'Py 6 and 7, 0 when its folder does not tell. */
    static int pythonOf(File gameDir) {
        boolean py2 = false;
        for (File f : list(new File(gameDir, "lib"))) {
            if (!f.isDirectory()) continue;
            String n = f.getName().toLowerCase(Locale.ROOT);
            // Ren'Py 8: lib/py3-windows-x86_64, lib/python3.9 ... lib/python3.12
            if (n.startsWith("py3-") || n.startsWith("python3")) return 3;
            // Ren'Py 7.4+: lib/py2-*, lib/python2.7; older: lib/windows-i686, lib/pythonlib2.7, lib/darwin-x86_64
            if (n.startsWith("py2-") || n.startsWith("python2") || n.startsWith("pythonlib2") || n.startsWith("windows-")
                    || n.startsWith("linux-") || n.startsWith("darwin-") || n.startsWith("mac-")) py2 = true;
        }
        if (py2) return 2;
        File renpy = new File(gameDir, "renpy");
        if (new File(renpy, "__pycache__").isDirectory()) return 3; // Python 3 keeps compiled modules there
        for (File f : list(renpy)) {
            String n = f.getName().toLowerCase(Locale.ROOT);
            if (n.endsWith(".pyo") || n.endsWith(".pyc")) return 2; // Python 2 keeps them next to the sources
        }
        // a folder copied without lib/ and renpy/ (03/11/2026): the Ren'Py its build had says it; "Chạy nhẹ" brings its own
        int major = scriptMajor(FileUtils.readString(new File(gameDir, "game/script_version.txt")));
        return major >= 8 ? 3 : major == 6 || major == 7 ? 2 : 0;
    }

    /** The major version in script_version.txt's {@code text} ("(8, 3, 7)" gives 8), 0 when there is none. */
    static int scriptMajor(String text) {
        Matcher m = text == null ? null : SCRIPT_VERSION.matcher(text);
        if (m == null || !m.find()) return 0;
        try {
            return Integer.parseInt(m.group(1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * True when lib/ holds the Python that Ren'Py's Windows launcher (MyGame.exe) runs: lib/py3-windows-x86_64 for
     * Ren'Py 8, lib/py2-windows-* or lib/windows-i686 for 6 and 7. Without it the game shows nothing in Wine.
     */
    static boolean hasWindowsPython(File gameDir) {
        for (File f : list(new File(gameDir, "lib"))) {
            if (f.isDirectory() && f.getName().toLowerCase(Locale.ROOT).contains("windows-")) return true;
        }
        return false;
    }

    /**
     * True when "Chạy nhẹ" can run the game: a Ren'Py 8 game with its game/ folder, not one left to Windows for being
     * too new ({@link AgvnRenpyNewer}).
     */
    public static boolean canRun(File gameDir) {
        return gameDir != null && new File(gameDir, "game").isDirectory() && pythonOf(gameDir) == 3
                && !AgvnRenpyNewer.needsWindows(gameDir);
    }

    /**
     * The runner at import, as AgvnHtmlGame.useHtml: "Chạy nhẹ" whenever it can run the game, unless the profile says
     * Wine; for a Ren'Py 6 or 7 game only when the profile asks for it ("runner": "renpy", {@link AgvnRenpyPy2}).
     */
    public static boolean useRenpy(AgvnProfile profile, GameExeResolver.Engine engine, File gameDir) {
        if (engine != GameExeResolver.Engine.RENPY) return false;
        String asked = profile != null ? profile.runner : null;
        if (canRun(gameDir)) return !AgvnHtmlGame.RUNNER_WINE.equals(asked);
        return AgvnHtmlGame.RUNNER_RENPY.equals(asked) && AgvnRenpyPy2.canTry(gameDir);
    }

    /** The game's start file name (MyGame.py next to MyGame.exe), which Ren'Py uses to find game/; else "main". */
    static String scriptName(File gameDir) {
        File[] files = list(gameDir);
        Arrays.sort(files);
        for (File f : files) {
            String n = f.getName();
            if (f.isFile() && n.toLowerCase(Locale.ROOT).endsWith(".py") && n.length() > 3) return n.substring(0, n.length() - 3);
        }
        return "main";
    }

    /**
     * Where Ren'Py writes this game's log.txt and traceback.txt on "Chạy nhẹ", and a Ren'Py 6 or 7 game its saves:
     * AGVN-Player/renpy/<game folder>, or the game's own name beside another folder of that one ({@link AgvnGameIds}).
     */
    static File publicDir(File agvnPlayerDir, File gameDir) {
        return new File(agvnPlayerDir, "renpy/" + (gameDir != null ? AgvnGameIds.of(agvnPlayerDir, gameDir) : "_"));
    }

    /**
     * The error of the traceback.txt Ren'Py wrote in {@code publicDir} ({@link #publicDir}) since {@code sinceMs}
     * ("ModuleNotFoundError: No module named 'saga'"), or null when it wrote none then.
     */
    static String errorSince(File publicDir, long sinceMs) {
        File traceback = new File(publicDir, "traceback.txt");
        if (!traceback.isFile() || traceback.lastModified() < sinceMs - AgvnEngineLogs.OLD_SLACK_MS) return null;
        return AgvnCrashScan.renpyError(FileUtils.readString(traceback));
    }

    /**
     * The engine's environment: librenpython.so and Ren'Py read the ANDROID_* ones, AGVN's main.py the AGVN_RENPY_* ones.
     * Ren'Py saves in the first of OLD_PUBLIC/game/saves, PRIVATE/saves and PUBLIC/saves that is a writable folder,
     * so with game/saves made beforehand the saves stay in the game folder, where a PC and "Chạy bằng Windows" keep
     * them too. PUBLIC also gets log.txt and traceback.txt.
     */
    static Map<String, String> environment(File engine, File gameDir, File publicDir, String apk, File quitFile,
            boolean py2) { // py2: a Ren'Py 6/7 game on trial on Ren'Py 8, its saves in the app's folder (AgvnRenpyPy2)
        return environment(engine, gameDir, publicDir, apk, quitFile, py2, null);
    }

    /** As above; {@code savesHome}: the folder whose game/saves Ren'Py saves in (Ren'Py 7, AgvnRenpy7.home), or null. */
    static Map<String, String> environment(File engine, File gameDir, File publicDir, String apk, File quitFile,
            boolean py2, File savesHome) {
        Map<String, String> env = new LinkedHashMap<>();
        env.put("ANDROID_PRIVATE", engine.getPath());
        env.put("ANDROID_PUBLIC", publicDir.getPath());
        env.put("ANDROID_OLD_PUBLIC", savesHome != null ? savesHome.getPath()
                : py2 ? publicDir.getPath() : gameDir.getPath());
        if (py2) env.put("AGVN_RENPY_PY2", "1");
        env.put("ANDROID_APK", apk);
        env.put("AGVN_RENPY_BASEDIR", gameDir.getPath());
        env.put("AGVN_RENPY_NAME", scriptName(gameDir));
        env.put("AGVN_RENPY_QUIT_FILE", quitFile.getPath());
        return env;
    }

    /**
     * Called by AgvnHtmlGame.redirect for a shortcut set to "Chạy nhẹ" Ren'Py: a Ren'Py 8 game, or a Ren'Py 6 or 7 one
     * on trial (only the player or the profile sets that runner for it). Returns false, so the game runs in Wine, when
     * its folder moved, no longer holds a Ren'Py game or holds one too new ({@link AgvnRenpyNewer}).
     */
    static boolean start(Activity activity, Intent from, Map<String, String> extras) {
        String dir = extras.get(AgvnGameImporter.EXTRA_GAME_DIR);
        File gameDir = dir != null && !dir.isEmpty() ? new File(dir) : null;
        if (!canRun(gameDir) && !AgvnRenpyPy2.canTry(gameDir)) return false;
        AgvnMemorySaver.applyRenpyLight(activity, gameDir, extras.get(AgvnQuality.EXTRA_QUALITY),
                extras.get(AgvnGameImporter.EXTRA_TIER_RULES), "1".equals(extras.get(AgvnMemorySaver.EXTRA_RAM_SHORT)));
        Intent intent = new Intent(activity, onRenpy7(activity, gameDir) ? AgvnRenpy7Activity.class
                : AgvnRenpy86.asks(gameDir) ? AgvnRenpy86Gate.class : AgvnRenpyActivity.class);
        if (from.getExtras() != null) intent.putExtras(from.getExtras());
        intent.putExtra(AgvnRenpyActivity.EXTRA_GAME_DIR, gameDir.getPath());
        AgvnRenpyVolume.take(activity, from, extras, intent); // "Đặt lại âm lượng của game", once
        activity.startActivity(intent);
        return true;
    }

    /** A Ren'Py 6/7 game runs on Ren'Py 7 itself, unless its trial on Ren'Py 8 has saves, which Ren'Py 7 cannot read. */
    static boolean onRenpy7(Context ctx, File gameDir) {
        File trialSaves = AgvnRenpyPy2.savesDir(publicDir(new File(SettingsFragment.DEFAULT_WINLATOR_PATH), gameDir));
        return AgvnRenpy7.wanted(AgvnRenpyFiles.bundled(ctx, 7), pythonOf(gameDir), AgvnRenpy7.hasFiles(trialSaves));
    }

    private static File[] list(File dir) {
        File[] files = dir != null ? dir.listFiles() : null;
        return files != null ? files : new File[0];
    }
}
