/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The saves a Ren'Py 6 or 7 game makes on "Chạy nhẹ". Its Windows version cannot read them, so they are in the app's
 * folder for the game: Ren'Py 7's ({@link AgvnRenpy7#home}) and those of the trial on Ren'Py 8
 * ({@link AgvnRenpyPy2#savesDir}). "Xuất save", "Nhập save" and a new version of the game knew game/saves only, which
 * such a game reads once, at its first start: an export left out what was played, and an import said it was done while
 * the game showed its old saves. Pure Java.
 */
final class AgvnRenpySaves {
    /** The two folders in an exported zip ({@link AgvnSaveLocations.Location#zipPath}). */
    static final String SEVEN = "renpy7", EIGHT = "renpy8";
    /** game/saves there: where the Windows version saves, and a game made with Ren'Py 8. */
    static final String GAME = "game/game/saves";
    /** The Windows version's other folder, in the user folder: the only one "Sao lưu" keeps. */
    private static final Pattern WINDOWS = Pattern.compile("(?i)(AppData/Roaming/RenPy/[^/]+)/.+");

    private AgvnRenpySaves() {}

    /** True for the path of a place, or of a save in a zip, that only "Chạy nhẹ" reads. */
    static boolean light(String zipPath) {
        return (zipPath + "/").startsWith(SEVEN + "/") || (zipPath + "/").startsWith(EIGHT + "/");
    }

    /**
     * Adds the two folders to {@code places}, those in the game's own folder. The one the game reads now goes first; not
     * while it is empty, as the game's first start fills it from game/saves ({@link AgvnRenpyPy2#prepareSaves}).
     */
    static void add(List<AgvnSaveLocations.Location> places, File gameDir, File publicDir, boolean onLight) {
        File seven = AgvnRenpyPy2.savesDir(AgvnRenpy7.home(publicDir)), eight = AgvnRenpyPy2.savesDir(publicDir);
        // as AgvnRenpyGame.start: a game whose trial has saves stays on Ren'Py 8
        boolean py2 = AgvnRenpyPy2.canTry(gameDir), on8 = AgvnRenpy7.hasFiles(eight), on7 = AgvnRenpyPy2.inUse(seven);
        if (py2 || on7)
            places.add(onLight && py2 && on7 && !on8 ? 0 : places.size(), new AgvnSaveLocations.Location(seven, SEVEN, null));
        if (py2 || on8)
            places.add(onLight && py2 && on8 ? 0 : places.size(), new AgvnSaveLocations.Location(eight, EIGHT, null));
    }

    /** True when {@code places} hold saves that only "Chạy nhẹ" reads, a page game's ({@link AgvnHtmlStorePlace}) too. */
    static boolean any(List<AgvnSaveLocations.Location> places) {
        for (AgvnSaveLocations.Location p : places) {
            if (light(p.zipPath) && AgvnRenpy7.hasFiles(p.dir)) return true;
            if (AgvnHtmlStorePlace.ZIP.equals(p.zipPath) && new File(p.dir, AgvnHtmlStoreFile.NAME).isFile()) return true;
        }
        return false;
    }

    /**
     * The saves of {@code zip} that go to the first of {@code places} too, the one the game reads, or null. The zip has none
     * for it when it was made where the game ran another way. {@code own}: where the zip's files go by themselves;
     * {@code onLight}: the game runs on "Chạy nhẹ".
     */
    static String forFirst(AgvnSaveTransfer.Source zip, List<AgvnSaveLocations.Location> places, AgvnSaveTransfer.Target own,
                           boolean onLight) throws IOException {
        AgvnSaveLocations.Location first = places.isEmpty() ? null : places.get(0);
        if (first == null || !light(first.zipPath) && !GAME.equals(first.zipPath)) return null; // no Ren'Py game
        List<String> sets = new ArrayList<>(); // in the zip's order: first the one the game read where it was made
        for (String entry : AgvnSaveTransfer.names(zip)) {
            String set = setOf(entry);
            // a backup of the whole Windows user folder has other games' saves too
            if (set != null && !sets.contains(set) && (light(set) || own.of(entry) != null)) sets.add(set);
        }
        return forFirst(first, sets, onLight);
    }

    /** Copies the saves {@code set} there ({@link #forFirst}); returns how many have a place of their own as well. */
    static int toFirst(AgvnSaveTransfer.Source zip, String set, List<AgvnSaveLocations.Location> places, AgvnSaveCopy copy)
            throws IOException {
        AgvnSaveLocations.Location first = places.get(0);
        int before = copy.count();
        AgvnSaveTransfer.unzip(zip, entry -> set.equals(setOf(entry))
                ? AgvnSaveTransfer.inside(first.dir, path(entry).substring(set.length() + 1)) : null, new ArrayList<>(), copy);
        boolean ownPlace = !light(set); // a game made with Ren'Py 8 has none for the saves of Ren'Py 7
        for (AgvnSaveLocations.Location p : places) ownPlace |= p.zipPath.equals(set);
        return ownPlace ? copy.count() - before : 0;
    }

    /** The one of a zip's {@code sets} that goes to {@code first} too, or null. */
    private static String forFirst(AgvnSaveLocations.Location first, List<String> sets, boolean onLight) {
        String own = first.zipPath, best = sets.isEmpty() ? null : sets.get(0);
        // a game made with Ren'Py 8 has this one place, and like the trial it reads the saves of every Ren'Py
        boolean game8 = GAME.equals(own) && AgvnRenpyGame.canRun(first.dir.getParentFile().getParentFile());
        if (best == null || best.equals(own) || !game8 && sets.contains(own)) return null;
        if (WINDOWS.matcher(best + "/f").matches()) return onLight && sets.size() == 1 ? best : null; // two: which game's?
        if (game8 || EIGHT.equals(own)) return best;
        // Ren'Py 7 reads the Windows version's; with saves of the trial in the zip, the game goes on there
        return SEVEN.equals(own) && GAME.equals(best) && !sets.contains(EIGHT) ? GAME : null;
    }

    /** The set of saves an entry of a zip of the app belongs to, or null. */
    private static String setOf(String entry) {
        for (String set : new String[]{SEVEN, EIGHT, GAME}) if (entry.startsWith(set + "/")) return set;
        String path = path(entry);
        Matcher windows = path != null ? WINDOWS.matcher(path) : null;
        return windows != null && windows.matches() ? windows.group(1) : null;
    }

    private static String path(String entry) {
        return light(entry) || entry.startsWith("game/") ? entry : AgvnSavePutBack.inProfile(entry);
    }
}
