/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;

/**
 * Games "Chạy nhẹ" runs on Android itself, without Windows: RPG Maker MV/MZ and Tyrano (index.html), an NW.js page game
 * ({@link AgvnNwjsGame#index}), Ren'Py 8, RPG Maker XP/VX/VX Ace and RPG Maker 2000/2003. Copies made for phones
 * (JoiPlay packs) often come without the Windows .exe, and a web game (Cocos Creator, PixiJS, Phaser) without
 * NW.js's: a page and its package.json, which "Thêm game" refused, "Không tìm thấy file .exe" (03/11/2026). Such a folder is still a game: it
 * is imported with a placeholder exe that is never started, and "Chạy bằng Windows" is not offered for it. Pure Java
 * (JVM-testable).
 */
final class AgvnLightGame {
    private AgvnLightGame() {}

    /** True when "Chạy nhẹ" can run the folder as a game of {@code engine}, with or without an .exe. */
    static boolean canRun(File dir, GameExeResolver.Engine engine) {
        switch (engine) {
            case RPGMAKER_MV:
            case TYRANO:
            case UNKNOWN: // an NW.js page game: its page beside package.json; or a Flash game
                return AgvnHtmlGame.indexFor(dir, engine) != null;
            case RENPY:
                return AgvnRenpyGame.canRun(dir);
            case RPGMAKER:
                return AgvnRgssGame.canRun(dir) || AgvnEasyRpgGame.canRun(dir);
            default:
                return false;
        }
    }

    /**
     * The exe a game without one gets in its shortcut: what the PC copy would have (Game.exe, or MyGame.exe next to
     * MyGame.ini; RPG_RT.exe for RPG Maker 2000/2003).
     */
    static String placeholderExe(File dir, GameExeResolver.Engine engine) {
        if (engine == GameExeResolver.Engine.RPGMAKER && AgvnEasyRpgGame.canRun(dir)) return "RPG_RT.exe";
        AgvnRgssGame.Ini ini = engine == GameExeResolver.Engine.RPGMAKER ? AgvnRgssGame.readIni(dir) : null;
        return (ini != null ? ini.execName() : "Game") + ".exe";
    }

    /**
     * The game folder of a file picked in "Chọn thư mục khác" that is not an exe: index.html, Game.ini, an RPG Maker
     * archive or a file of {@link AgvnFileGame}. MV keeps index.html in www/, so a pick there means the folder above it; an Electron game its page in
     * resources/app(.asar), so one there means the folder above resources/.
     */
    static File folderOf(File picked) {
        File electron = AgvnElectronGame.gameDirOf(picked); // an Electron game's page, in its resources/app(.asar)
        if (electron != null) return electron;
        File dir = picked.getParentFile();
        if (dir != null && dir.getName().equalsIgnoreCase("www") && dir.getParentFile() != null) dir = dir.getParentFile();
        // the pages the app unpacked (AgvnWebPack): the game's folder is above, and names its saves
        return dir != null && dir.getName().equals(AgvnWebPack.FOLDER) && dir.getParentFile() != null ? dir.getParentFile() : dir;
    }

    /**
     * True for the non-exe files the folder browser offers: index.html, Game.ini, RPG Maker archives, the database
     * of an RPG Maker 2000/2003 game, those that may be a game by themselves ({@link AgvnFileGame}), and a Flash movie
     * once Ruffle is published.
     */
    static boolean isGameFile(String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        return AgvnFileGame.offered(name) || n.equals("game.ini") || n.endsWith(".rgssad") || n.endsWith(".rgss2a")
                || n.endsWith(".rgss3a") || n.equalsIgnoreCase(AgvnEasyRpgGame.DATABASE)
                || AgvnRuffle.PART.published() && AgvnFlashGame.isMovie(n);
    }
}
