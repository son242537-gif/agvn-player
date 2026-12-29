/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * The .exe of its folder a game starts, when it is not the one the app would choose. An exe picked by hand beside a
 * folder's own game (a settings program, a patched copy of the game) has a card of its own; with "Đổi file chạy"
 * ({@link AgvnExePick}) the folder's own card starts another one. Pure Java.
 */
final class AgvnExeChoice {
    /** Shortcut extra, "1": the card of an exe picked by hand beside its folder's own game, which has another card. */
    static final String EXTRA_BESIDE = "agvnExeBeside";
    /** Shortcut extra: the exe, below the game's folder, the player has the game start with; none: the app's own choice. */
    static final String EXTRA_CHOSEN = "agvnExeChosen";

    private AgvnExeChoice() {}

    /**
     * True when {@code exe}, picked by hand in {@code dir}, is no game "Thêm game" lists the folder with. "Chạy nhẹ" goes by
     * the folder and ran its game in place of what was picked. Not so for a .NET launcher ("Choi Game.exe"): the game is what
     * it starts, and it cannot run here ({@link AgvnExeMain}); nor for Godot, whose "Chạy nhẹ" goes by the exe.
     */
    static boolean beside(File dir, GameExeResolver.Engine engine, String exe) {
        if (engine == GameExeResolver.Engine.GODOT) return false;
        for (String game : GameExeResolver.gameExes(dir, engine)) if (game.equalsIgnoreCase(exe)) return false;
        return AgvnExeMain.main(new File(dir, exe), engine.name()) == null;
    }

    /**
     * True when the folder has one card, whose exe can be another. Each game of a collection has a card of its own, by its
     * exe, and so has one in a folder like Download ({@link AgvnImportEntry#variantOf}).
     */
    static boolean oneGame(File dir, boolean hasProfile) {
        return hasProfile || !AgvnNoMedia.shared(dir)
                && GameExeResolver.gameExes(dir, GameExeResolver.detectEngine(dir)).size() <= 1;
    }

    /**
     * What the game in {@code dir} can start with: {@code own}, the app's choice, first; then the other .exe files of the
     * folder and of those in it that only hold a program ("bin/x64"); last the folder's helpers (a launcher, settings). No
     * crash handler, no installer of Windows parts. Only {@code own} for an Unreal game, which starts by its Shipping exe
     * whatever is asked; empty for a copy made for phones, without its exe.
     */
    static List<String> all(File dir, GameExeResolver.Engine engine, String own) {
        if (!new File(dir, own).isFile()) return Collections.emptyList();
        List<String> games = new ArrayList<>(), helpers = new ArrayList<>();
        games.add(own);
        if (engine != GameExeResolver.Engine.UNREAL) collect(dir, "", games, helpers);
        games.addAll(helpers);
        return games;
    }

    private static void collect(File dir, String below, List<String> games, List<String> helpers) {
        File[] files = AgvnRgssGame.list(dir);
        Arrays.sort(files);
        for (File f : files) {
            String exe = below + f.getName(), name = f.getName().toLowerCase(Locale.ROOT);
            if (!name.endsWith(".exe") || GameExeResolver.neverAGame(name) || exe.equalsIgnoreCase(games.get(0)) || !f.isFile()) continue;
            if (!GameExeResolver.isHelper(name)) games.add(exe);
            else if (below.isEmpty()) helpers.add(exe);
        }
        for (File f : files)
            if (AgvnGameTitle.PARTS.contains(f.getName().toLowerCase(Locale.ROOT)) && f.isDirectory())
                collect(f, below + f.getName() + "/", games, helpers);
    }

    /** True when a card written anew starts by the choice it had ({@code was}, "" for none; {@code now}, null for none). */
    static boolean same(String was, String now) {
        return (was != null ? was : "").equals(now != null ? now : "");
    }
}
