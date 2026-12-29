/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * "Chạy nhẹ" for RPG Maker 2000 and 2003: the game runs on EasyRPG Player built for Android
 * ({@link AgvnEasyRpgActivity}, scripts/agvn/easyrpg) instead of Wine. The game folder is read where it is, and the
 * game saves there (Save01.lsd ...) as RPG_RT.exe does, so both ways of running share the saves. RPG Maker XP, VX and
 * VX Ace are {@link AgvnRgssGame}'s. Pure Java (JVM-testable).
 */
public final class AgvnEasyRpgGame {
    /** The game's database and map tree: what makes a folder an RPG Maker 2000/2003 game, under any letter case. */
    static final String DATABASE = "RPG_RT.ldb", MAP_TREE = "RPG_RT.lmt";
    /** The log EasyRPG Player writes of a run, in {@link #publicDir}. */
    static final String PLAYER_LOG = "easyrpg-player.log";
    /** Shortcut extra: "1" for a game added since EasyRPG Player 0.8.2 ({@link #battlesAsBefore}). */
    static final String EXTRA_OWN_BATTLES = "agvnEasyRpgOwnBattles";
    /** What RPG_RT.exe plays as a movie, from the game's folder "Movie". */
    private static final Pattern MOVIE = Pattern.compile("(?i).+\\.(avi|mpe?g)");

    private AgvnEasyRpgGame() {}

    /** True when "Chạy nhẹ" can run the game: the folder holds RPG_RT.ldb and RPG_RT.lmt. */
    public static boolean canRun(File gameDir) {
        return gameDir != null && isFile(AgvnRgssGame.child(gameDir, DATABASE))
                && isFile(AgvnRgssGame.child(gameDir, MAP_TREE));
    }

    private static boolean isFile(File f) {
        return f != null && f.isFile();
    }

    /** The runner at import, as AgvnRgssGame.useRgss: "Chạy nhẹ" whenever it can, unless the profile says Wine. */
    public static boolean useEasyRpg(AgvnProfile profile, GameExeResolver.Engine engine, File gameDir) {
        if (engine != GameExeResolver.Engine.RPGMAKER || !canRun(gameDir)) return false;
        return profile == null || profile.runner == null || !AgvnHtmlGame.RUNNER_WINE.equals(profile.runner);
    }

    /**
     * True when the enemies of an RPG Maker 2003 game act while the player picks a command, as until EasyRPG Player
     * 0.8.1.1. Since 0.8.2 they wait in games of the English RPG Maker 2003, as with their own RPG_RT.exe, until the
     * game or its player says otherwise. A game in the library before keeps the battles it had there.
     */
    static boolean battlesAsBefore(Map<String, String> extras) {
        return !"1".equals(extras.get(EXTRA_OWN_BATTLES));
    }

    /** True when {@code gameDir}'s game is added now, not again: it has no {@code card} in the library yet. */
    static boolean addedNow(File card, File gameDir) {
        return !card.isFile() && canRun(gameDir);
    }

    /**
     * True for a game with a movie of its own (many have an empty "Movie" folder): EasyRPG Player plays none ("Movie
     * playback is not implemented (yet)") and skips the scene, so "Thêm game" says it first ({@link AgvnImportFilms}).
     */
    static boolean hasMovies(File gameDir) {
        for (File f : AgvnRgssGame.list(AgvnRgssGame.child(gameDir, "Movie"))) {
            if (f.isFile() && MOVIE.matcher(f.getName()).matches()) return true;
        }
        return false;
    }

    /** AGVN-Player/easyrpg/&lt;game folder&gt;: EasyRPG Player's log of the last run, as Ren'Py's under renpy/. */
    static File publicDir(File agvnPlayerDir, File gameDir) {
        return new File(agvnPlayerDir, "easyrpg/" + (gameDir != null ? gameDir.getName() : "_"));
    }

    /**
     * EasyRPG Player's command line. The game saves in its own folder (no --save-path), the Player keeps its settings
     * in {@code configDir}, plays MIDI with {@code soundFont} (null: its own FM synthesizer) and writes its log to
     * {@code log}. The picture keeps its 4:3 shape with evenly sized pixels; {@code stretch} fills the screen
     * ("Toàn màn hình cho mọi game", {@link AgvnFullscreen}).
     */
    static List<String> args(File gameDir, File configDir, File soundFont, File log, boolean stretch) {
        List<String> args = new ArrayList<>();
        args.add("--project-path");
        args.add(gameDir.getAbsolutePath());
        args.add("--config-path");
        args.add(configDir.getAbsolutePath());
        args.add("--font-path"); // what its settings screen (AgvnEasyRpgHost) offers: Android's fonts, the app has none
        args.add("/system/fonts");
        if (log != null) {
            args.add("--log-file");
            args.add(log.getAbsolutePath());
        }
        if (soundFont != null) {
            args.add("--soundfont");
            args.add(soundFont.getAbsolutePath());
        }
        args.add("--fullscreen");
        args.add("--scaling");
        args.add("bilinear");
        args.add(stretch ? "--stretch" : "--no-stretch");
        return args;
    }
}
