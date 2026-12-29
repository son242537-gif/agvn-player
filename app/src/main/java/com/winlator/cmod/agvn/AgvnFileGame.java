/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.regex.Pattern;

/**
 * A game that is a file the player tapped in "Chọn thư mục khác", in a folder "Thêm game" takes for no game: a page
 * without package.json (a Twine story, under whatever name; a game exported for the web), a Godot pack or a KiriKiri
 * archive that came without its .exe, a Flash movie once Ruffle is published. The lightest games there are could not be added at all. Its card starts that very
 * file, on "Chạy nhẹ" only: Windows has no program to run. The search itself takes none of them: a page alone may be a
 * manual, and what starts nothing here is said when it is tapped. Pure Java.
 */
final class AgvnFileGame {
    private static final Pattern PAGE = Pattern.compile("(?i).+\\.html?");
    /** Pages that come with a game or a program, to be read. */
    private static final Pattern TEXT = Pattern.compile("(?i)(read[ _-]?me|licen[sc]e|change[ _-]?log|credits|manual|eula|third[ _-]?party).*");

    private AgvnFileGame() {}

    /** True for a card's file ({@code path}, or its name) that "Chạy nhẹ" opens and Windows does not. */
    static boolean is(String path) {
        return PAGE.matcher(path).matches() || ends(path, ".pck") || ends(path, ".xp3") || movie(path);
    }

    private static boolean movie(String path) {
        return AgvnRuffle.PART.published() && AgvnFlashGame.isMovie(path);
    }

    /** True when the folder browser offers the file {@code name}. */
    static boolean offered(String name) {
        return is(name) && !TEXT.matcher(name).matches();
    }

    /**
     * The file a card for {@code picked} starts, as a path below {@code dir}, its folder ({@link AgvnLightGame#folderOf});
     * null when the tap stands for the game "Thêm game" finds there: one with its .exe, or one "Chạy nhẹ" knows by itself.
     * A folder like Download has no game of its own, whatever .exe lies in it.
     */
    static String of(File dir, File picked) {
        if (!is(picked.getName()) || AgvnElectronGame.gameDirOf(picked) != null) return null;
        GameExeResolver.Engine engine = GameExeResolver.detectEngine(dir);
        if (movie(picked.getName())) // one of several, or beside another game's exe: the one that was tapped
            return !AgvnNoMedia.shared(dir) && picked.equals(AgvnHtmlGame.indexFor(dir, engine)) ? null : AgvnProfileSettings.relative(dir, picked);
        boolean story = PAGE.matcher(picked.getName()).matches() && !index(picked.getName());
        boolean whole = AgvnLightGame.canRun(dir, engine) || GameExeResolver.resolveExe(dir, engine) != null && !AgvnNoMedia.shared(dir);
        if (story ? picked.equals(AgvnHtmlGame.indexFor(dir, engine)) : whole) return null;
        File start = ends(picked.getName(), ".xp3") ? AgvnKrkr2Game.startup(dir) : null; // a patch was tapped: the game
        return AgvnProfileSettings.relative(dir, start != null && start.isFile() ? start : picked);
    }

    /** How the card of {@code file} runs; null when "Chạy nhẹ" cannot open it (a locked archive, a Godot 3 pack). */
    static AgvnRunMode.Light light(File gameDir, File file) {
        if (PAGE.matcher(file.getName()).matches() || movie(file.getName())) return new AgvnRunMode.Light(AgvnHtmlGame.RUNNER_HTML, file.getAbsolutePath());
        if (ends(file.getName(), ".pck")) return AgvnGodotLight.fit(AgvnGodotPack.open(file)) == AgvnGodotLight.Fit.OK
                ? new AgvnRunMode.Light(AgvnHtmlGame.RUNNER_GODOT, null) : null;
        return AgvnKrkr2Game.canRun(gameDir) ? new AgvnRunMode.Light(AgvnHtmlGame.RUNNER_KRKR2, null) : null;
    }

    /** The engine of the card of {@code file}; {@code folder}: that of its folder, which may be Download with another game in it. */
    static GameExeResolver.Engine engine(String file, GameExeResolver.Engine folder) {
        if (!is(file)) return folder;
        return ends(file, ".pck") ? GameExeResolver.Engine.GODOT : ends(file, ".xp3") ? GameExeResolver.Engine.KIRIKIRI
                : GameExeResolver.Engine.UNKNOWN;
    }

    /** True when {@code file} has a name every such game's has, "index.html" or "data.xp3": the folder names the game. */
    static boolean unnamed(String file) {
        return is(file) && !movie(file) && (index(file) || !PAGE.matcher(file).matches());
    }

    private static boolean index(String path) {
        return path.substring(path.lastIndexOf('/') + 1).matches("(?i)index\\.html?");
    }

    private static boolean ends(String path, String end) {
        return path.regionMatches(true, path.length() - end.length(), end, 0, end.length());
    }
}
