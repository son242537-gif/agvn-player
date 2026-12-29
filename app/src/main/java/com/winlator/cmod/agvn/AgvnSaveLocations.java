/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.GameSaveManager;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Where a game keeps its saves, for "Nhập save" / "Xuất save" in the library menu. Game-folder places come first,
 * because most visual novel and RPG engines save next to the game:
 * <ul>
 *   <li>Ren'Py game/saves; RPG Maker MV www/save and MZ save; Wolf RPG Save; KiriKiri and Siglus savedata;</li>
 *   <li>RPG Maker XP/VX/Ace (Save*.rxdata/rvdata/rvdata2) and 2000/2003 (Save*.lsd, on Windows and on EasyRPG), and
 *       NScripter (save*.dat, gloval.sav, kidoku.dat, envdata): only those files, directly in the game folder;</li>
 *   <li>the engines of {@link AgvnNovelEngine}: the folder their maker named, once it is there.</li>
 * </ul>
 * Then folders in the container's Windows user folder (users/xuser): Unity AppData/LocalLow/&lt;company&gt;/&lt;product&gt;,
 * Unreal AppData/Local/&lt;project&gt;/Saved/SaveGames, Godot's user:// ({@link AgvnGodotUserDir}, the same on "Chạy
 * nhẹ"), and those {@link GameSaveManager} finds by the game's name. Ren'Py 8 and RPG Maker games on "Chạy nhẹ" save in
 * the game folder as on a PC, RPG Maker MV/MZ ones through {@link AgvnHtmlSaves}; Ren'Py 6 and 7 ones in folders of the
 * app ({@link AgvnRenpySaves}); other page games have what their page keeps in a file ({@link AgvnHtmlStorePlace}). Of an
 * engine the app does not know, what the player has told ({@link AgvnSaveSpots}).
 * Unity PlayerPrefs, which live in the registry, are handled by {@link AgvnSavePrefs}.
 */
final class AgvnSaveLocations {
    /** Also what EasyRPG and the DynRPG and Maniacs patches write beside a Save01.lsd: Save01.dyn, Save.lgs. */
    static final Pattern RPGMAKER_SAVES = Pattern.compile("(?i)save\\d*\\.(rxdata|rvdata2?|lsd|dyn|lgs)");
    static final Pattern NSCRIPTER_SAVES = Pattern.compile("(?i)save\\d+\\.dat|glo[bv]al\\.sav|kidoku\\.dat|envdata");

    /** A folder whose files are saves: all of them (recursively), or only those directly in it matching {@link #files}. */
    static final class Location {
        final File dir;
        /** Where the files go in an exported zip: "game/...", "profile/..." or a folder of {@link AgvnRenpySaves}. */
        final String zipPath;
        final Pattern files;
        /** False for a folder that is only called much like the game ({@link AgvnSaveOwners#keep}). */
        final boolean sure;

        Location(File dir, String zipPath, Pattern files) {
            this(dir, zipPath, files, true);
        }

        Location(File dir, String zipPath, Pattern files, boolean sure) {
            this.dir = dir;
            this.zipPath = zipPath;
            this.files = files;
            this.sure = sure;
        }

        boolean takes(String name) {
            return files == null || files.matcher(name).matches();
        }
    }

    private AgvnSaveLocations() {}

    /** Every place the shortcut's game may keep saves; the first one is where "Nhập save" puts plain files. */
    static List<Location> find(Shortcut shortcut) {
        String engine = shortcut.getExtra(AgvnGameImporter.EXTRA_ENGINE);
        String unix = AgvnExeRedirect.toUnixPath(shortcut.path, shortcut.container); // a Windows path: its drive's folder
        File exe = new File(unix != null ? unix : shortcut.path.replace("\"", ""));
        String gameDirPath = shortcut.getExtra(AgvnGameImporter.EXTRA_GAME_DIR);
        File gameDir = !gameDirPath.isEmpty() ? new File(gameDirPath) : exe.isAbsolute() ? exe.getParentFile() : null;
        List<Location> out = new ArrayList<>();
        if (gameDir != null) out.addAll(inGameFolder(gameDir, engine));
        if (gameDir != null && "RENPY".equals(engine)) AgvnRenpySaves.add(out, gameDir,
                AgvnRenpyGame.publicDir(new File(SettingsFragment.DEFAULT_WINLATOR_PATH), gameDir), AgvnRunMode.isLight(shortcut));
        File profile = new File(shortcut.container.getRootDir(), ".wine/drive_c/users/" + ImageFs.USER);
        List<String> found = GameSaveManager.getSaveRoots(shortcut);
        List<String> sure = found.isEmpty() ? found : AgvnSaveOwners.of(shortcut).keep(found);
        for (String rel : inProfile(exe, gameDir, engine, found))
            out.add(new Location(new File(profile, rel), "profile/" + rel, null, !found.contains(rel) || sure.contains(rel)));
        AgvnHtmlStorePlace.add(out, AgvnHtmlStorePlace.pageOf(shortcut), new File(SettingsFragment.DEFAULT_WINLATOR_PATH),
                AgvnRunMode.isLight(shortcut));
        AgvnHtmlDisk.add(out, shortcut.getExtra(AgvnHtmlGame.EXTRA_INDEX), new File(SettingsFragment.DEFAULT_WINLATOR_PATH),
                AgvnRunMode.isLight(shortcut)); // what a page game writes itself
        AgvnSaveSpots.add(out, AgvnSaveSpots.places(shortcut.getExtra(AgvnSaveSpots.EXTRA), gameDir, profile)); // the player knows
        return out;
    }

    /** False when none of {@code places} is known to be read as the game runs now: Windows does not read a page's file. */
    static boolean known(List<Location> places, boolean light) {
        return !places.isEmpty() && (light || !AgvnHtmlStorePlace.ZIP.equals(places.get(0).zipPath));
    }

    /** Save places inside the game folder for {@code engine} (a {@link GameExeResolver.Engine} name). */
    static List<Location> inGameFolder(File gameDir, String engine) {
        List<Location> out = new ArrayList<>();
        switch (engine) {
            case "RENPY": folder(out, gameDir, "game/saves"); break;
            case "RPGMAKER_MV":
                File files = AgvnWebPack.filesOf(gameDir), www = new File(files, "www");
                out.add(AgvnHtmlSaves.place(gameDir, www.isDirectory() ? www : files));
                break;
            case "WOLFRPG":
            case "SRPG_STUDIO": folder(out, gameDir, "Save"); break;
            case "KIRIKIRI":
            case "SIGLUS": folder(out, gameDir, "savedata"); break;
            case "RPGMAKER": out.add(new Location(gameDir, "game", RPGMAKER_SAVES)); break;
            case "NSCRIPTER":
                out.add(new Location(gameDir, "game", NSCRIPTER_SAVES));
                folder(out, gameDir, AgvnOnsGame.SAVES); // of "Chạy nhẹ"
                break;
            default:
                File own = AgvnNovelEngine.is(engine) ? AgvnNovelEngine.saves(gameDir) : null;
                if (own != null) folder(out, gameDir, own.getName());
                break;
        }
        return out;
    }

    private static void folder(List<Location> out, File gameDir, String rel) {
        out.add(new Location(new File(gameDir, rel), "game/" + rel, null));
    }

    /** Save folders relative to users/xuser: the engine's own first, then {@code discovered} ones not inside it. */
    static List<String> inProfile(File exe, File gameDir, String engine, List<String> discovered) {
        List<String> rels = new ArrayList<>();
        if ("UNITY".equals(engine)) {
            String rel = unityFolder(unityNames(exe));
            if (rel != null) rels.add(rel);
        } else if ("GODOT".equals(engine)) {
            String userDir = AgvnGodotUserDir.of(exe);
            if (userDir != null) rels.add(userDir);
        } else if ("UNREAL".equals(engine) && gameDir != null) {
            String exePath = exe.getPath(), base = gameDir.getPath() + "/";
            String relative = exePath.startsWith(base) ? exePath.substring(base.length()) : exe.getName();
            rels.add("AppData/Local/" + UeIniWriter.projectName(gameDir, relative) + "/Saved/SaveGames");
        }
        for (String rel : discovered) {
            boolean covered = false;
            for (String kept : rels)
                if (rel.equals(kept) || rel.startsWith(kept + "/") || kept.startsWith(rel + "/")) covered = true;
            if (!covered) rels.add(rel);
        }
        return rels;
    }

    /**
     * The Unity game's folder under users/xuser for {company, product}, or null: Windows, and Wine, create a folder
     * without the dots and spaces that end its name, so "CheeseBugerSt." keeps Player.log in "CheeseBugerSt" (Body
     * Pay OMG, 05/11/2026). The PlayerPrefs key keeps the names as they are.
     */
    static String unityFolder(String[] names) {
        return names != null ? "AppData/LocalLow/" + folderName(names[0]) + "/" + folderName(names[1]) : null;
    }

    /** {@code name} as Windows names a folder made with it: without its last dots and spaces (unless that is all). */
    static String folderName(String name) {
        String trimmed = name.replaceAll("[. ]+$", "");
        return trimmed.isEmpty() ? name : trimmed;
    }

    /** {company, product} of a Unity game from its {@code <exe>_Data/app.info}, or null. */
    static String[] unityNames(File exe) {
        try {
            File appInfo = AgvnUnityQuality.findAppInfo(exe);
            return appInfo != null ? AgvnUnityQuality.companyProduct(appInfo) : null;
        } catch (Exception e) {
            return null;
        }
    }
}
