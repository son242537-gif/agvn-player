/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Which game folders already have a library shortcut, in any container: matched by the AGVN game-folder extra or,
 * for shortcuts made by hand, by an exe path inside the folder. Canonical paths, so /sdcard and /storage/emulated/0 agree.
 */
public final class AgvnLibraryIndex {
    /** The shortcut a game folder already has. */
    public static final class Existing {
        public final Container container;
        public final String name;
        /** How it runs now ({@link AgvnHtmlGame#EXTRA_RUNNER}). */
        final String runner;
        /** The strength it was set up for ({@link AgvnGameImporter#EXTRA_TIER}): the phone's, or one picked for this game. */
        final String tier;
        /** The engine and the LC_ALL on the card, "" for none ({@link AgvnReimport#keysOf}, {@link AgvnReimport#locale}). */
        String engine = "", locale = "";
        /** The card of an exe picked beside its folder's own game ({@link AgvnExeChoice#EXTRA_BESIDE}): not that game's. */
        boolean beside;
        /** The exe it starts by the player's choice ({@link AgvnExeChoice#EXTRA_CHOSEN}); null: the app's own choice. */
        String chosen;
        /** The player picked a game for this very card ({@link AgvnPickProgram}): it is written over, whatever it says now. */
        boolean over;

        Existing(Container container, String name, String runner, String tier) {
            this.container = container;
            this.name = name;
            this.runner = runner;
            this.tier = tier;
        }

        static Existing of(Shortcut s) {
            Existing e = new Existing(s.container, s.name, s.getExtra(AgvnHtmlGame.EXTRA_RUNNER), s.getExtra(AgvnGameImporter.EXTRA_TIER));
            e.engine = s.getExtra(AgvnGameImporter.EXTRA_ENGINE);
            e.locale = s.getExtra("lc_all");
            e.beside = !s.getExtra(AgvnExeChoice.EXTRA_BESIDE).isEmpty();
            e.chosen = s.getExtra(AgvnExeChoice.EXTRA_CHOSEN, null);
            return e;
        }

        /** How it runs, as its card is written anew from {@code p}; null when that starts another exe, for which it is found again. */
        String runner(AgvnProfile p) {
            return AgvnExeChoice.same(chosen, p.chosen) ? runner : null;
        }
    }

    private final Map<String, Existing> byGameDir = new HashMap<>();
    private final List<String> exePaths = new ArrayList<>();
    private final List<Existing> exeOwners = new ArrayList<>();

    public AgvnLibraryIndex(List<Shortcut> shortcuts) {
        for (Shortcut s : shortcuts) add(s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR), s.path, Existing.of(s));
    }

    /**
     * One shortcut: its AGVN game folder ("" for one made by hand) and the path of its Exec line. A .bat or .msi picked by
     * hand, or another exe than the game's, is an entry of its own, not the folder's game: that one, added too, would be
     * written over it.
     */
    void add(String gameDir, String execPath, Existing e) {
        String exe = unixExe(execPath);
        if (!gameDir.isEmpty() && !e.beside && (exe == null || GameExeResolver.isExe(exe)))
            byGameDir.putIfAbsent(AgvnGameScanner.canonical(new File(gameDir)), e); // X before its copy "X (2)"
        if (exe != null) {
            exePaths.add(AgvnGameScanner.canonical(new File(exe)));
            exeOwners.add(e);
        }
    }

    /** The shortcut for {@code gameDir}, or null when the game is not in the library yet. */
    public Existing find(File gameDir) {
        String key = AgvnGameScanner.canonical(gameDir);
        Existing e = byGameDir.get(key);
        if (e != null) return e;
        String prefix = key + File.separator;
        for (int i = 0; i < exePaths.size(); i++)
            if (exePaths.get(i).startsWith(prefix) && GameExeResolver.isExe(exePaths.get(i)) && !exeOwners.get(i).beside)
                return exeOwners.get(i);
        return null;
    }

    /**
     * The shortcut for one game of a folder that holds several ({@code variant}: its exe): only a shortcut that starts
     * that exe, since the folder and its other exes belong to the other games. {@code variant} null: {@link #find(File)}.
     */
    public Existing find(File gameDir, String variant) {
        if (variant == null) return find(gameDir);
        String exe = AgvnGameScanner.canonical(new File(gameDir, variant));
        for (int i = 0; i < exePaths.size(); i++) if (exePaths.get(i).equalsIgnoreCase(exe)) return exeOwners.get(i);
        return null;
    }

    /**
     * Android path of the exe in a shortcut's Exec line ("/storage/…/Game.exe"), or of the page or pack that is the game
     * ({@link AgvnFileGame}); null for Wine drive paths.
     */
    static String unixExe(String path) {
        if (path == null) return null;
        String p = path.trim(), lower = p.toLowerCase(java.util.Locale.ROOT);
        int end = lower.lastIndexOf(".exe");
        if (end < 0) end = Math.max(lower.lastIndexOf(".bat"), lower.lastIndexOf(".msi"));
        if (end < 0) {
            String file = AgvnExeRedirect.splitArgs(p.replace("\"", ""))[0];
            return file.startsWith("/") && AgvnFileGame.is(file) ? file : null;
        }
        p = p.substring(0, end + 4);
        if (p.startsWith("\"")) p = p.substring(1);
        return p.startsWith("/") ? p : null;
    }
}
