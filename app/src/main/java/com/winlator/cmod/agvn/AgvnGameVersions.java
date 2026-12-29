/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * A new version of a game already in the library: AGVN releases a game again in a new folder ("…-v0.7.6-VIET-…").
 * The library knows games by folder, so the new version was a new game: it went to Proton 10's container while the
 * old one was on Proton 9's, and none of the saves the old one kept in its container (Unity's LocalLow and
 * PlayerPrefs, Unreal's SaveGames, Ren'Py's AppData) were there. The player lost the save, and the first start was
 * long (a Wine of its own, no shader cache). The new version now goes to the old one's container, where those saves
 * already are, and saves kept in the old game folder (RPG Maker, Ren'Py, KiriKiri...) are copied into the new folder
 * when it has none.
 * Same game: the same exe name, and for Unity the same company and product (app.info, what Unity keys saves on), else
 * the same title without its version numbers.
 */
final class AgvnGameVersions {
    private static final String TAG = "AGVN";
    /** "v0.7.6", "1.044", "v2": a version; a lone "2" is a sequel's number and stays. */
    private static final Pattern VERSION = Pattern.compile("v\\d+([._]\\d+)*[a-z]?|\\d+([._]\\d+)+[a-z]?");

    /** Titles from a folder that a packer or the phone named. */
    private static final Pattern UNNAMED = Pattern.compile("new folder.*|download|"
            + "(?:(?:win|windows|win32|win64|ia32|x86|x64|arm64|unpacked|package|app|nw|nwjs|electron|sdk)(?: |$))+");

    /** What a new version has of the old one's saves. */
    enum Saves {
        /** All: both keep them in one folder of the container. */
        SHARED,
        /** All: they were in the old game folder, and were copied. */
        COPIED,
        /** None: the new version came with saves of its own, or keeps them elsewhere. */
        LEFT,
        /** The old version has none the app knows of. */
        NONE
    }

    private AgvnGameVersions() {}

    /** The library game that is another version of the one being added ({@code name}, {@code exe}), or null. */
    static Shortcut older(List<Shortcut> library, String name, File exe) {
        String[] unity = null;
        boolean unityRead = false;
        for (Shortcut s : library) {
            File other = exeOf(s);
            if (!other.getName().equalsIgnoreCase(exe.getName())) continue; // cheap test first: app.info is a read
            if (other.getParentFile() != null && other.getParentFile().equals(exe.getParentFile())) continue;
            if (!unityRead) {
                unity = AgvnSaveLocations.unityNames(exe);
                unityRead = true;
            }
            if (sameGame(name, exe.getName(), unity, title(s), other.getName(), AgvnSaveLocations.unityNames(other)))
                return s;
        }
        return null;
    }

    /** Another entry of {@code s}'s own game (another folder of it: a new version, another build), or null. */
    static Shortcut twin(List<Shortcut> library, Shortcut s) {
        List<Shortcut> others = new ArrayList<>();
        for (Shortcut o : library) if (!o.file.equals(s.file)) others.add(o);
        return older(others, title(s), exeOf(s));
    }

    /** The folders of {@code library}'s games but for the one in {@code dir} and those that are surely other versions of it. */
    static List<File> otherGames(List<Shortcut> library, File dir) {
        String own = AgvnGameScanner.canonical(dir);
        List<Shortcut> cards = new ArrayList<>();
        List<File> out = new ArrayList<>();
        for (Shortcut s : library) if (own.equals(folder(s))) cards.add(s);
        for (Shortcut s : library) {
            boolean same = own.equals(folder(s));
            for (Shortcut card : cards) same = same || surelySame(title(card), exeOf(card).getName(), title(s), exeOf(s).getName());
            if (!same) out.add(AgvnEngineLogs.gameDir(s));
        }
        return out;
    }

    private static String folder(Shortcut s) {
        File dir = AgvnEngineLogs.gameDir(s);
        return dir != null ? AgvnGameScanner.canonical(dir) : "";
    }

    /** {@link #sameGame}, for what nobody is asked about: not by a title that is a folder's any game may be in. */
    static boolean surelySame(String title, String exe, String otherTitle, String otherExe) {
        String key = key(title);
        return !AgvnGameTitle.PARTS.contains(key) && !UNNAMED.matcher(key).matches() && sameGame(title, exe, null, otherTitle, otherExe, null);
    }

    private static String title(Shortcut s) {
        return title(s.name, AgvnImportTwin.folderOf(s));
    }

    /**
     * What to know the entry {@code name} of the game in {@code dir} by. A game in a folder called "game" was named so, as
     * the next one was, "Game (2)": it goes by the folder above, as it is named now ({@link AgvnGameTitle#folderName}).
     */
    static String title(String name, File dir) {
        return dir != null && name.matches("(?i)game( \\(\\d+\\))?") ? AgvnGameTitle.pretty(AgvnGameTitle.folderName(dir)) : name;
    }

    static boolean sameGame(String name, String exeName, String[] unity, String otherName, String otherExe,
                            String[] otherUnity) {
        if (exeName == null || !exeName.equalsIgnoreCase(otherExe)) return false;
        if (unity != null && otherUnity != null)
            return unity[0].equalsIgnoreCase(otherUnity[0]) && unity[1].equalsIgnoreCase(otherUnity[1]);
        String key = key(name);
        return !key.isEmpty() && key.equals(key(otherName));
    }

    /** "Thorn Sin v0.7.5" and "Thorn Sin 0.7.6" -> "thorn sin"; accents and case left out. */
    static String key(String name) {
        List<String> words = new ArrayList<>();
        for (String w : AgvnGameTitle.searchKey(name).split("[^\\p{L}\\p{N}._]+"))
            if (!w.isEmpty() && !VERSION.matcher(w).matches()) words.add(w);
        return String.join(" ", words);
    }

    /**
     * As below, for {@code to}, a new version of {@code from} just added; off the main thread. Returns what to say of it and
     * of its saves, or null when there are none to speak of. "Both use the same saves" was said of copied ones, and of a
     * new version that came with its own, where none are copied: who then deletes the old version loses his.
     */
    static String copyFolderSaves(Context ctx, Shortcut from, Shortcut to) {
        String more;
        try {
            AgvnSaveFind.tell(to, AgvnSaveSpots.split(from.getExtra(AgvnSaveSpots.EXTRA))); // it saves where the old one did
            AgvnHtmlStoreVisit.copy(ctx, from); // a page game's saves, from its page to their file
            List<AgvnSaveLocations.Location> old = AgvnSaveLocations.find(from), now = AgvnSaveLocations.find(to);
            AgvnHtmlStorePlace.addNext(now, from, to);
            AgvnNovelEngine.addSaves(old, AgvnImportTwin.folderOf(from), now, AgvnImportTwin.folderOf(to));
            int copied = copyFolderSaves(old, now);
            if (AgvnRunMode.isLight(to) || !AgvnRenpySaves.any(now)) {
                Saves saves = saves(old, now, copied);
                return saves == Saves.NONE ? null : ctx.getString(saves == Saves.SHARED ? R.string.agvn_import_new_version
                        : saves == Saves.COPIED ? R.string.agvn_nc_saves_copied : R.string.agvn_nc_saves_left, to.name, from.name);
            }
            more = ctx.getString(R.string.agvn_nc_luu_light_only, to.name);
        } catch (IOException | RuntimeException e) { // the game itself is added
            Log.w(TAG, "saves of " + from.name + " not copied", e);
            more = ctx.getString(R.string.agvn_nc_luu_version_failed, from.name);
        }
        return ctx.getString(R.string.agvn_import_done, to.name) + "\n\n" + more;
    }

    /** What {@code to} has of the saves in {@code from}, {@code copied} places of which were copied ({@link #copyFolderSaves}). */
    static Saves saves(List<AgvnSaveLocations.Location> from, List<AgvnSaveLocations.Location> to, int copied) throws IOException {
        boolean some = false;
        for (AgvnSaveLocations.Location src : from) {
            if (AgvnSaveCopy.files(src).isEmpty()) continue;
            for (AgvnSaveLocations.Location dst : to) if (same(src.dir, dst.dir)) return Saves.SHARED;
            some = true;
        }
        return copied > 0 ? Saves.COPIED : some ? Saves.LEFT : Saves.NONE;
    }

    /**
     * Saves of {@code from}'s game folder copied into {@code to}'s, place by place, where {@code to} has none (a save
     * of the new version is never overwritten): the number of places copied. All the saves of a place or none, and
     * then an error: a part of them would pass for the new version's own, and the rest would never be copied. Those a
     * Ren'Py 7 version made on "Chạy nhẹ" go to game/saves of one made with Ren'Py 8, the one place it has.
     */
    static int copyFolderSaves(List<AgvnSaveLocations.Location> from, List<AgvnSaveLocations.Location> targets)
            throws IOException {
        int copied = 0;
        for (AgvnSaveLocations.Location src : from) {
            if (src.zipPath.startsWith("profile/")) continue;
            AgvnSaveLocations.Location dst = byZipPath(targets, src.zipPath);
            if (dst == null && AgvnRenpySaves.light(src.zipPath)) dst = byZipPath(targets, AgvnRenpySaves.GAME);
            if (dst == null || AgvnSaveCopy.files(src).isEmpty() || !AgvnSaveCopy.files(dst).isEmpty()
                    || same(src.dir, dst.dir)) continue;
            try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
                copy.addAll(src, dst.dir);
                copy.finish(false);
            }
            Log.i(TAG, "saves copied from " + src.dir + " to " + dst.dir);
            copied++;
        }
        return copied;
    }

    private static AgvnSaveLocations.Location byZipPath(List<AgvnSaveLocations.Location> places, String zipPath) {
        for (AgvnSaveLocations.Location p : places) if (p.zipPath.equals(zipPath)) return p;
        return null;
    }

    private static boolean same(File a, File b) {
        try {
            return a.getCanonicalPath().toLowerCase(Locale.ROOT).equals(b.getCanonicalPath().toLowerCase(Locale.ROOT));
        } catch (IOException e) {
            return a.equals(b);
        }
    }

    static File exeOf(Shortcut s) {
        String unix = AgvnExeRedirect.toUnixPath(s.path, s.container);
        return new File(unix != null ? unix : s.path.replace("\"", ""));
    }
}
