/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Intent;

import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * "Chạy nhẹ": RPG Maker MV/MZ, TyranoBuilder and other NW.js page games ({@link AgvnNwjsGame}) are web pages
 * (index.html + JavaScript), so they run in an Android WebView ({@link AgvnHtmlActivity}) without Wine or Box64: far
 * lighter, cooler and kinder to the battery.
 * Ren'Py 8 games ({@link AgvnRenpyGame}), RPG Maker XP/VX/VX Ace games ({@link AgvnRgssGame}) and Godot 4 games
 * ({@link AgvnGodotLight}) have their own "Chạy nhẹ". The shortcut keeps its Wine Exec line; the extra
 * {@link #EXTRA_RUNNER} decides which one starts.
 */
public final class AgvnHtmlGame {
    public static final String EXTRA_RUNNER = "agvnRunner";
    public static final String EXTRA_INDEX = "agvnHtmlIndex";
    public static final String RUNNER_HTML = "html";
    public static final String RUNNER_RENPY = "renpy";
    public static final String RUNNER_RGSS = "rgss";
    public static final String RUNNER_GODOT = "godot";
    /** RPG Maker 2000/2003 on EasyRPG Player ({@link AgvnEasyRpgGame}). */
    public static final String RUNNER_EASYRPG = "easyrpg";
    /** KiriKiri visual novels on AGVN's build of Kirikiroid2 ({@link AgvnKrkr2Game}). */
    public static final String RUNNER_KRKR2 = "krkr2";
    /** NScripter visual novels on OnscripterYuri ({@link AgvnOnsGame}). */
    public static final String RUNNER_ONS = "onscripter";
    public static final String RUNNER_WINE = "wine";

    private AgvnHtmlGame() {}

    /**
     * index.html of a web-engine game, the page an NW.js game starts on ({@link AgvnNwjsGame}), or the movie of a Flash
     * game without an exe ({@link AgvnFlashGame}); null for other engines, or files packed into package.nw / the exe that
     * were not unpacked ({@link AgvnWebPack}).
     */
    public static File indexFor(File gameDir, GameExeResolver.Engine engine) {
        File unpacked = AgvnWebPack.folder(gameDir);
        if (unpacked != null) return indexFor(unpacked, GameExeResolver.detectEngine(unpacked));
        if (engine == GameExeResolver.Engine.UNKNOWN) {
            File page = AgvnNwjsGame.index(gameDir);
            return page != null ? page : AgvnFlashGame.movieAlone(gameDir);
        }
        if (engine == GameExeResolver.Engine.RPGMAKER_MV) {
            File www = findIndex(new File(gameDir, "www"));
            return www != null ? www : findIndex(gameDir);
        }
        if (engine == GameExeResolver.Engine.TYRANO) {
            File index = findIndex(gameDir);
            return index != null && new File(gameDir, "tyrano").isDirectory() ? index : null;
        }
        return null;
    }

    /** html when the profile says so or leaves it open and the game has an index.html; else null (Wine). */
    public static boolean useHtml(AgvnProfile profile, File index) {
        if (index == null) return false;
        return profile == null || profile.runner == null || !RUNNER_WINE.equals(profile.runner);
    }

    public static boolean isValidRunner(String runner) {
        return runner == null || RUNNER_HTML.equals(runner) || RUNNER_RENPY.equals(runner) || RUNNER_RGSS.equals(runner)
                || RUNNER_GODOT.equals(runner) || RUNNER_EASYRPG.equals(runner) || RUNNER_KRKR2.equals(runner)
                || RUNNER_ONS.equals(runner) || RUNNER_WINE.equals(runner);
    }

    /** True for "Chạy nhẹ" (HTML, Ren'Py, RGSS, Godot, EasyRPG, KiriKiri, NScripter): the game runs on Android itself, no Wine. */
    public static boolean isLight(String runner) {
        return RUNNER_HTML.equals(runner) || RUNNER_RENPY.equals(runner) || RUNNER_RGSS.equals(runner)
                || RUNNER_GODOT.equals(runner) || RUNNER_EASYRPG.equals(runner) || RUNNER_KRKR2.equals(runner)
                || RUNNER_ONS.equals(runner);
    }

    /**
     * Called first thing by XServerDisplayActivity: opens "Chạy nhẹ" instead of Wine when the shortcut asks for it.
     * Returns true when the caller must finish(). A game that moved (no index.html, no Ren'Py 8 or RGSS game) runs in Wine.
     * A Godot game imported before Godot had "Chạy nhẹ" (no runner yet) gets it as soon as Godot 4.7 runs it, and an
     * NW.js page game as soon as its page is fit ({@link AgvnNwjsLight}).
     */
    public static boolean redirect(Activity activity) {
        Intent from = activity.getIntent();
        String path = from != null ? from.getStringExtra("shortcut_path") : null;
        if (path == null || path.isEmpty()) return false;
        if (AgvnSmallWindow.busy(activity)) return true;
        Map<String, String> extras = readExtras(new File(path));
        AgvnLightRecheck.atStart(activity, from, extras); // a Ren'Py 8 or RPG Maker game that suits Chạy nhẹ only now
        AgvnFullscreen.forLight(activity, from, extras); // each runner's intent copies it from "from"
        if (RUNNER_RENPY.equals(extras.get(EXTRA_RUNNER))) return AgvnRenpyGame.start(activity, from, extras);
        if (RUNNER_RGSS.equals(extras.get(EXTRA_RUNNER))) return AgvnRgssFiles.start(activity, from, extras);
        if (RUNNER_EASYRPG.equals(extras.get(EXTRA_RUNNER))) return AgvnEasyRpgFiles.start(activity, from, extras);
        if (RUNNER_KRKR2.equals(extras.get(EXTRA_RUNNER))) return AgvnKrkr2Activity.start(activity, from, extras);
        if (RUNNER_ONS.equals(extras.get(EXTRA_RUNNER))) return AgvnOnsGame.start(activity, from, extras);
        String runner = extras.get(EXTRA_RUNNER);
        boolean godot = RUNNER_GODOT.equals(runner) || ((runner == null || runner.isEmpty())
                && GameExeResolver.Engine.GODOT.name().equals(extras.get(AgvnGameImporter.EXTRA_ENGINE)));
        if (godot) return AgvnGodotLight.start(activity, from, extras);
        // an NW.js page game imported before Chạy nhẹ took such games gets it now (AgvnNwjsLight)
        String index = RUNNER_HTML.equals(runner) ? extras.get(EXTRA_INDEX) : AgvnNwjsLight.take(activity, from, extras);
        if (index != null && !AgvnElectronGame.exists(new File(index))) AgvnWebPackPlace.mend(AgvnLightGame.folderOf(new File(index)));
        if (index == null || !AgvnElectronGame.exists(new File(index))) return false; // a page may lie in an app.asar
        Intent intent = new Intent(activity, AgvnHtmlActivity.class);
        if (from.getExtras() != null) intent.putExtras(from.getExtras());
        intent.putExtra(AgvnHtmlActivity.EXTRA_INDEX_PATH, index);
        activity.startActivity(intent);
        return true;
    }

    /**
     * "Chạy bằng Windows" from a "Chạy nhẹ" game: the shortcut remembers Wine. Returns the intent that starts the game
     * in Wine ({@code ownExtra}, the runner's own extra, left out), or null when the game is no longer in the library.
     */
    static Intent toWindows(Activity activity, String ownExtra) {
        Intent from = activity.getIntent();
        String path = from.getStringExtra("shortcut_path");
        int id = from.getIntExtra("container_id", 0);
        if (id == 0 && path != null) id = containerIdIn(new File(path));
        Container container = new ContainerManager(activity).getContainerById(id);
        if (path == null || container == null) return null;
        Shortcut shortcut = new Shortcut(container, new File(path));
        shortcut.putExtra(EXTRA_RUNNER, RUNNER_WINE);
        if (AgvnHtmlActivity.EXTRA_INDEX_PATH.equals(ownExtra)) shortcut.putExtra(AgvnPageSaveMove.EXTRA, "1"); // until they are seen to
        // from the box of a game that stopped on an error (AgvnLightSession.shown), not a choice in its menu
        boolean failed = AgvnLightSession.read(activity).containsKey(AgvnLightSession.ERROR);
        if (failed) AgvnRunMode.markLightFailed(activity, shortcut);
        shortcut.saveData();
        Intent intent = new Intent(activity, XServerDisplayActivity.class);
        if (from.getExtras() != null) intent.putExtras(from.getExtras());
        intent.removeExtra(ownExtra);
        intent.removeExtra(AgvnStartCheckActivity.EXTRA_DONE); // what Windows needs (files, RAM) was not looked at
        return intent;
    }

    /** False when the game's shortcut starts no real .exe (a copy made for phones): "Chạy bằng Windows" cannot run it. */
    static boolean hasWindowsExe(Activity activity) {
        String path = activity.getIntent().getStringExtra("shortcut_path");
        return path == null || exeExists(new File(path));
    }

    /**
     * True when the exe in the .desktop file's Exec line exists, or when the line cannot be read (nothing to hide then).
     * A page or a pack that is a game by itself is no exe.
     */
    static boolean exeExists(File desktopFile) {
        File exe = exeIn(desktopFile);
        return exe == null || exe.isFile() && !AgvnFileGame.is(exe.getName());
    }

    /** The exe in the .desktop file's Exec line (its last quoted path), or null when there is none to read. */
    static File exeIn(File desktopFile) {
        for (String line : AgvnLibraryFile.lines(desktopFile)) {
            if (!line.startsWith("Exec=")) continue;
            int end = line.lastIndexOf('"'), start = end > 0 ? line.lastIndexOf('"', end - 1) : -1;
            return start < 0 ? null : new File(line.substring(start + 1, end));
        }
        return null;
    }

    /** The "container_id:N" line launcher shortcuts rely on, or 0. */
    static int containerIdIn(File desktopFile) {
        for (String line : AgvnLibraryFile.lines(desktopFile)) {
            if (!line.startsWith("container_id:")) continue;
            try {
                return Integer.parseInt(line.substring(13).trim());
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    /** The [Extra Data] section of a .desktop file (no Container needed, unlike Shortcut). */
    static Map<String, String> readExtras(File desktopFile) {
        Map<String, String> extras = new HashMap<>();
        boolean inExtras = false;
        for (String raw : AgvnLibraryFile.lines(desktopFile)) {
            String line = raw.trim();
            if (line.startsWith("[")) {
                inExtras = line.equals("[Extra Data]");
                continue;
            }
            int eq = line.indexOf('=');
            if (inExtras && eq > 0) extras.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return extras;
    }

    /**
     * Web origin host for a game, from its folder's name so each game keeps its own saves (localStorage) even when the
     * folder moves between internal storage and the SD card, or is renamed in the file manager ({@link AgvnPageName}); a
     * game added beside another of that name has one of its own ({@link AgvnGameIds}, in {@code agvnPlayerDir}). MV's "www" folder is skipped: every MV game has one; so is an
     * Electron game's resources/app(.asar), the folder above it naming the game.
     */
    static String hostFor(File agvnPlayerDir, File index) {
        File root = AgvnLightGame.folderOf(index);
        String key = root != null ? AgvnGameIds.of(agvnPlayerDir, root).toLowerCase(Locale.ROOT) : "";
        return "g" + Integer.toHexString(key.hashCode()) + ".agvn.game";
    }

    private static File findIndex(File dir) {
        File[] children = dir.listFiles();
        if (children == null) return null;
        for (File f : children) if (f.isFile() && f.getName().equalsIgnoreCase("index.html")) return f;
        return null;
    }
}
