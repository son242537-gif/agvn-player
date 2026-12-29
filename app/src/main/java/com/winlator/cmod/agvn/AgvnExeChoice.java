/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;

/**
 * The .exe of its folder a game starts, when it is not the one the app would choose. An exe picked by hand beside a
 * folder's own game (a settings program, a patched copy of the game) has a card of its own. Pure Java.
 */
final class AgvnExeChoice {
    /** Shortcut extra, "1": the card of an exe picked by hand beside its folder's own game, which has another card. */
    static final String EXTRA_BESIDE = "agvnExeBeside";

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
}
