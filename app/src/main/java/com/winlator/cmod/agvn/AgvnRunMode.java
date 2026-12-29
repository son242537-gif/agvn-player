/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * Which way a game in the library runs, and the way back: "Chạy bằng Windows" was remembered for good, so a player who
 * pressed it by mistake had no way to "Chạy nhẹ" again short of removing the game ("Tự sửa lỗi" offers it only when
 * Windows fails). This finds the "Chạy nhẹ" a game has, as the importer does, for the library's "Cách chạy".
 */
public final class AgvnRunMode {
    /**
     * Shortcut extra: the app version on which the game left "Chạy nhẹ" over an error there. The slow bar and "Tự sửa
     * lỗi" have "Chạy nhẹ" first, and the fixes tried are forgotten after each session that went well: they sent such
     * a game back to the same error time and again. A later version may run it and offers it once more.
     */
    static final String EXTRA_LIGHT_FAILED = "agvnLightFailed";

    /** A game's "Chạy nhẹ": its runner and, for a page game, the page it opens. */
    public static final class Light {
        public final String runner;
        public final String index;

        Light(String runner, String index) {
            this.runner = runner;
            this.index = index;
        }
    }

    private AgvnRunMode() {}

    /**
     * True when the saves of {@code runner} on {@code index} (null for none) and of Windows stay apart: an NScripter
     * game's ({@link AgvnOnsGame#SAVES}), a WOLF RPG game's ({@link AgvnWolfSaves}), a Flash game's (Ruffle keeps them in the page).
     */
    static boolean savesApart(String runner, String index) {
        return AgvnHtmlGame.RUNNER_ONS.equals(runner) || index != null && (AgvnWolfGame.isExe(new File(index)) || AgvnFlashGame.isMovie(index));
    }

    /**
     * The "Chạy nhẹ" of the game in {@code gameDir}, in the importer's order, then the ones "Tự sửa lỗi" or "Cách chạy"
     * also know (a Ren'Py 6 or 7 game on trial, an Electron game's page, a WOLF RPG or NScripter game, a KiriKiri game the
     * app's engine can read); null when it has none or its profile says Windows.
     */
    static Light lightFor(AgvnProfile profile, GameExeResolver.Engine engine, File gameDir, File exe) {
        if (gameDir == null || !gameDir.isDirectory()) return null;
        if (saysWindows(profile)) return null;
        Light own = own(profile, engine, gameDir, exe);
        if (own != null) return own;
        if (engine == GameExeResolver.Engine.RENPY && AgvnRenpyPy2.canTry(gameDir))
            return new Light(AgvnHtmlGame.RUNNER_RENPY, null);
        File page = AgvnElectronGame.pageOf(gameDir);
        if (page == null) page = AgvnWolfGame.exe(engine, gameDir, exe); // the player's choice too
        if (page != null) return new Light(AgvnHtmlGame.RUNNER_HTML, page.getPath());
        // a KiriKiri game none of whose archives is locked: the player's choice in "Cách chạy", never the importer's
        boolean krkr2 = engine == GameExeResolver.Engine.KIRIKIRI && AgvnKrkr2Game.canRun(gameDir);
        if (AgvnOnsGame.offered(engine, gameDir)) return new Light(AgvnHtmlGame.RUNNER_ONS, null); // this one too
        return krkr2 ? new Light(AgvnHtmlGame.RUNNER_KRKR2, null) : null;
    }

    /** The "Chạy nhẹ" a game of its kind gets by itself, whichever kind it is; null when it runs on Windows. */
    private static Light own(AgvnProfile profile, GameExeResolver.Engine engine, File gameDir, File exe) {
        File index = AgvnHtmlGame.indexFor(gameDir, engine);
        if (AgvnHtmlGame.useHtml(profile, index)) return new Light(AgvnHtmlGame.RUNNER_HTML, index.getAbsolutePath());
        if (AgvnRenpyGame.useRenpy(profile, engine, gameDir)) return new Light(AgvnHtmlGame.RUNNER_RENPY, null);
        if (AgvnRgssGame.useRgss(profile, engine, gameDir)) return new Light(AgvnHtmlGame.RUNNER_RGSS, null);
        // RPG Maker 2000/2003 on EasyRPG Player; a game added before it had "Chạy nhẹ" stays on Wine (AgvnLightRecheck)
        if (AgvnEasyRpgGame.useEasyRpg(profile, engine, gameDir)) return new Light(AgvnHtmlGame.RUNNER_EASYRPG, null);
        boolean godot = exe != null && AgvnGodotLight.useGodot(profile, engine, exe);
        return godot ? new Light(AgvnHtmlGame.RUNNER_GODOT, null) : null;
    }

    /**
     * How a game runs once it is added, null for Windows: what "Thêm game" writes and what its preview says, asked here
     * by both (the preview had a list of its own, without RPG Maker 2000/2003). {@code now}: the runner the game's entry
     * has already, null or "" for a new game. A "Chạy nhẹ" picked in "Cách chạy" for a game that gets none by itself
     * (Ren'Py 6/7, KiriKiri, NScripter, Electron) stays: "Cập nhật" sent it to Windows, where a Ren'Py game's new saves are not read.
     */
    static Light atImport(AgvnProfile profile, GameExeResolver.Engine engine, File gameDir, File exe, String now) {
        if (AgvnFileGame.is(exe.getName())) return AgvnFileGame.light(gameDir, exe); // a page or a pack, no program
        if (keepsWindows(profile, exe, now)) return null;
        Light own = own(profile, engine, gameDir, exe);
        return own == null && AgvnHtmlGame.isLight(now) ? lightFor(profile, engine, gameDir, exe) : own;
    }

    /**
     * True for a game the player set to "Chạy bằng Windows": added again it stays so, unless the profile decides (a
     * game without an .exe cannot have picked Windows). Also for a .bat or .msi the player picked, or another exe than the
     * folder's game: only Windows runs it, "Chạy nhẹ" would run that game in its place. An entry already on it stays.
     */
    static boolean keepsWindows(AgvnProfile profile, File exe, String now) {
        if (!GameExeResolver.isExe(exe.getName()) || profile.beside && !AgvnHtmlGame.isLight(now)) return true;
        return profile.runner == null && AgvnHtmlGame.RUNNER_WINE.equals(now) && exe.isFile();
    }

    /** True when the game's profile says "runner": "wine": no "Chạy nhẹ" is offered, in "Cách chạy" or "Tự sửa lỗi". */
    static boolean saysWindows(AgvnProfile profile) {
        return profile != null && AgvnHtmlGame.RUNNER_WINE.equals(profile.runner);
    }

    /**
     * What "Cách chạy" shows: 0 "only Windows", 1 "no Windows exe here", 2 the choice. A game that is on "Chạy nhẹ"
     * now and has its exe always gets the choice, also when nothing offers it "Chạy nhẹ" any more ({@code hasLight}
     * false): a player who had taken "Tự sửa lỗi"'s offer for a game whose profile says Windows found only "this game
     * only runs with Windows" and an OK there, with the game still on "Chạy nhẹ" (18/12/2026).
     */
    static int ways(boolean hasLight, boolean windows, boolean nowLight) {
        if (!windows) return hasLight || nowLight ? 1 : 0;
        return hasLight || nowLight ? 2 : 0;
    }

    public static Light lightFor(Shortcut s) {
        try {
            return lightFor(AgvnQuality.profileOf(s), engine(s.getExtra(AgvnGameImporter.EXTRA_ENGINE)),
                    AgvnEngineLogs.gameDir(s), AgvnEngineLogs.exe(s));
        } catch (RuntimeException e) {
            return null; // a shortcut this cannot read keeps the way it runs
        }
    }

    static GameExeResolver.Engine engine(String name) {
        try {
            return GameExeResolver.Engine.valueOf(name);
        } catch (RuntimeException e) {
            return GameExeResolver.Engine.UNKNOWN;
        }
    }

    public static boolean isLight(Shortcut s) {
        return AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER));
    }

    /** True when the shortcut starts a real .exe, which Windows can run. */
    public static boolean hasWindows(Shortcut s) {
        return AgvnHtmlGame.exeIn(s.file) != null && AgvnHtmlGame.exeExists(s.file);
    }

    /** The next start is "Chạy nhẹ". */
    public static void toLight(Shortcut s, Light light) {
        s.putExtra(AgvnHtmlGame.EXTRA_RUNNER, light.runner);
        s.putExtra(AgvnHtmlGame.EXTRA_INDEX, light.index);
        s.putExtra(AgvnRenpy86.EXTRA_LATER, null); // the player's way back to its download
        s.saveData();
    }

    /** The next start is Windows, remembered as "Chạy bằng Windows" in game is. */
    public static void toWindows(Shortcut s) {
        s.putExtra(AgvnHtmlGame.EXTRA_RUNNER, AgvnHtmlGame.RUNNER_WINE);
        s.saveData();
    }

    /** {@code s} leaves "Chạy nhẹ" over an error there ({@link #EXTRA_LIGHT_FAILED}). The caller saves. */
    static void markLightFailed(Context ctx, Shortcut s) {
        s.putExtra(EXTRA_LIGHT_FAILED, String.valueOf(AgvnUpdater.installedCode(ctx)));
    }

    /** True when it did so on the app version that runs now: no fix offers "Chạy nhẹ"; "Cách chạy" still does. */
    static boolean lightFailed(Context ctx, Shortcut s) {
        String mark = s.getExtra(EXTRA_LIGHT_FAILED);
        return !mark.isEmpty() && failedOn(mark, AgvnUpdater.installedCode(ctx));
    }

    /** Pure: {@code mark} ({@link #EXTRA_LIGHT_FAILED}) was left by the app version {@code installed}. */
    static boolean failedOn(String mark, long installed) {
        return mark.equals(String.valueOf(installed));
    }
}
