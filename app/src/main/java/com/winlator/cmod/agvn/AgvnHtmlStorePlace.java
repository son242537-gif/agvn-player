/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Where a page game's file of saves ({@link AgvnHtmlStoreFile}) is, for the game, and for "Xuất save", "Nhập save" and a
 * new version of it ({@link AgvnSaveLocations}).
 */
final class AgvnHtmlStorePlace {
    /** Its folder in an exported zip ({@link AgvnSaveLocations.Location#zipPath}): saves that only "Chạy nhẹ" reads. */
    static final String ZIP = "web";
    /** Also a Tyrano game's saves of a PC, which the page takes once they are put there ({@link AgvnTyranoSav#into}). */
    private static final Pattern FILE = Pattern.compile(Pattern.quote(AgvnHtmlStoreFile.NAME) + "|(?i:" + AgvnTyranoSav.FILES + ")");

    private AgvnHtmlStorePlace() {}

    /** The first page of {@code s}'s game, or null: no page game, or an RPG Maker one, which has a save folder. */
    static File pageOf(Shortcut s) {
        String page = s.getExtra(AgvnHtmlGame.EXTRA_INDEX);
        boolean rpgMaker = GameExeResolver.Engine.RPGMAKER_MV.name().equals(s.getExtra(AgvnGameImporter.EXTRA_ENGINE));
        return page.isEmpty() || rpgMaker ? null : new File(page);
    }

    /** True for a page AgvnHtmlActivity runs as RPG Maker's, in an Electron game too: its saves are files already. */
    static boolean rpgMaker(File index) {
        File root = index.getParentFile();
        return AgvnHtmlFiles.resolve(root, "/js/rpg_core.js") != null || AgvnHtmlFiles.resolve(root, "/js/rmmz_core.js") != null;
    }

    /** Adds it to {@code places} for the first page {@code index}: before all on "Chạy nhẹ", last on Windows. */
    static void add(List<AgvnSaveLocations.Location> places, File index, File agvnPlayer, boolean light) {
        if (index != null) places.add(light ? 0 : places.size(), of(index, agvnPlayer, light));
    }

    /**
     * As {@link #add}, to the {@code places} of {@code next}, a new version of {@code old}, which was on "Chạy nhẹ": an
     * Electron game is added on Windows, where {@link AgvnSaveLocations#find} knows no page of it, and once the player had
     * put it on "Chạy nhẹ" too, his saves were not there.
     */
    static void addNext(List<AgvnSaveLocations.Location> places, Shortcut old, Shortcut next) {
        AgvnRunMode.Light light = pageOf(old) != null && pageOf(next) == null ? AgvnRunMode.lightFor(next) : null;
        if (light == null || light.index == null) return;
        add(places, new File(light.index), new File(SettingsFragment.DEFAULT_WINLATOR_PATH), false);
        AgvnHtmlDisk.add(places, light.index, new File(SettingsFragment.DEFAULT_WINLATOR_PATH), false);
    }

    /** Where the game whose first page is {@code index} has its saves in files. */
    private static AgvnSaveLocations.Location of(File index, File agvnPlayer, boolean light) {
        File gameDir = AgvnLightGame.folderOf(index), root = index.getParentFile();
        if (!rpgMaker(index)) return new AgvnSaveLocations.Location(folder(gameDir, agvnPlayer), ZIP, FILE,
                light); // on Windows the game reads others, which the app may not know
        String inGame = root.getPath().substring(gameDir.getPath().length()).replace(File.separatorChar, '/'); // /resources/app
        return new AgvnSaveLocations.Location(new File(root, AgvnHtmlSaves.FOLDER), "game" + inGame + "/" + AgvnHtmlSaves.FOLDER, null);
    }

    /** Where the files go that the page of {@code index} hands to the player ({@link AgvnHtmlDownloads}). */
    static File exports(File index) {
        File gameDir = AgvnLightGame.folderOf(index), at = folder(gameDir, new File(SettingsFragment.DEFAULT_WINLATOR_PATH));
        boolean beside = at.equals(gameDir) && index.isFile() && rpgMaker(index); // where RPG Maker's saves are
        return new File(beside ? index.getParentFile() : at, AgvnHtmlDownloads.FOLDER);
    }

    /** The game's folder, or the app's for the game while nothing can be written there (a memory card on Android 9 and 10). */
    static File folder(File gameDir, File agvnPlayer) {
        File probe = new File(gameDir, ".agvn-probe");
        try {
            probe.createNewFile();
            if (probe.delete()) return gameDir;
        } catch (IOException e) {
            // no folder, or one that is only read
        }
        return own(gameDir, agvnPlayer);
    }

    /** The app's folder for the game, as a Ren'Py game has one ({@link AgvnGameIds}). */
    static File own(File gameDir, File agvnPlayer) {
        return new File(agvnPlayer, "web/" + AgvnGameIds.of(agvnPlayer, gameDir));
    }
}
