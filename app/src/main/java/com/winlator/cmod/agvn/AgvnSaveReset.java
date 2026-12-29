/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.text.format.Formatter;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.core.GameSaveManager;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;

/**
 * "Xóa save, chơi lại từ đầu" in "Save của game". Its saves are copied, the copy is read back, and only then they go: those
 * that surely are this game's ({@link AgvnSaveLocations.Location#sure}). "Khôi phục" of that copy brings them back.
 */
public final class AgvnSaveReset {
    private static final String RENPY = "AppData/Roaming/RenPy";

    private AgvnSaveReset() {}

    /** Asks, then deletes the saves; {@code done} once it is over, on the main thread, however it ends. */
    public static void ask(Activity activity, Shortcut shortcut, Runnable done) {
        boolean[] any = new boolean[1];
        AgvnSaveDialogs.read(activity, () -> {
            if (AgvnSaveKeeper.playing(activity)) return activity.getString(R.string.agvn_nc_luu_reset_running);
            AgvnHtmlStoreVisit.copy(activity, shortcut); // what the page of a web game has now is to be in the copy
            AgvnSaveSet saves = saves(shortcut);
            any[0] = !sure(saves.places).isEmpty() || saves.values();
            String left = left(activity, shortcut, saves);
            if (!any[0]) return saves.isEmpty() ? AgvnSaveDialogs.none(activity, shortcut, saves.placed) : left.trim();
            String text = activity.getString(R.string.agvn_nc_luu_reset_ask, activity.getString(R.string.agvn_nc_luu_last,
                    AgvnSaveRestore.date(saves.last()), Formatter.formatShortFileSize(activity, saves.size())));
            List<String> told = AgvnSaveFind.toldRows(shortcut); // it may be a folder of the game itself
            if (!told.isEmpty()) text += "\n\n" + activity.getString(R.string.agvn_nc_luu_reset_told, String.join("\n", told));
            String others = others(activity, shortcut, saves.places);
            return (others.isEmpty() ? text : text + "\n\n" + activity.getString(R.string.agvn_nc_luu_reset_shared, others)) + left;
        }, text -> {
            if (!any[0]) {
                AgvnSaveDialogs.message(activity, text);
                done.run();
                return;
            }
            new AlertDialog.Builder(activity)
                    .setTitle(R.string.agvn_nc_luu_reset_title)
                    .setMessage(text)
                    .setPositiveButton(R.string.agvn_nc_luu_reset_yes, (d, w) -> reset(activity, shortcut, done))
                    .setNegativeButton(R.string.agvn_cancel, (d, w) -> done.run())
                    .setOnCancelListener(d -> done.run())
                    .show();
        }, done);
    }

    private static void reset(Activity activity, Shortcut shortcut, Runnable done) {
        AgvnSaveDialogs.run(activity, () -> {
            if (AgvnSaveKeeper.playing(activity)) return activity.getString(R.string.agvn_nc_luu_reset_running);
            File kept = AgvnSaveDialogs.newZip(shortcut, "truoc-khi-xoa");
            AgvnSaveSet saves = saves(shortcut);
            try {
                if (!erase(saves, kept, () -> saves(shortcut), AgvnSaveDialogs.userReg(shortcut), AgvnSaveDialogs.prefsKey(shortcut)))
                    throw new IOException(activity.getString(R.string.agvn_nc_luu_reset_cut));
            } catch (IOException e) { // a full phone, a folder that cannot be written
                throw new IOException(e.getMessage() + AgvnSaveDialogs.before(activity, kept), e);
            }
            return activity.getString(R.string.agvn_nc_luu_reset_done) + left(activity, shortcut, saves);
        }, done);
    }

    /** Everything the game has, as {@link AgvnSaveSet#ofPlaces}, and the other folder of a Ren'Py game ({@link #places}). */
    private static AgvnSaveSet saves(Shortcut s) throws IOException {
        GameSaveManager.rediscoverSaveRoots(s); // the game may have made another folder since
        File profile = new File(s.container.getRootDir(), ".wine/drive_c/users/" + ImageFs.USER);
        return new AgvnSaveSet(s.name, places(AgvnSaveLocations.find(s), profile), profile, null, AgvnSaveDialogs.userReg(s),
                AgvnSaveDialogs.prefsKey(s));
    }

    /**
     * {@code known}, and for a Ren'Py game the folder in the Windows user folder where it keeps each save a second time. Its
     * maker chose the name, so {@link AgvnSaveLocations} may not know whose it is, and the game would go on with the saves
     * left there: it is the one that has a save of the game, byte for byte.
     */
    static List<AgvnSaveLocations.Location> places(List<AgvnSaveLocations.Location> known, File profile) {
        List<AgvnSaveLocations.Location> places = new ArrayList<>(known);
        File[] dirs = new File(profile, RENPY).listFiles(File::isDirectory);
        for (AgvnSaveLocations.Location place : known) {
            if (dirs == null || !AgvnRenpySaves.GAME.equals(place.zipPath)) continue;
            for (File dir : dirs) if (twin(place.dir, dir)) {
                places.removeIf(p -> p.dir.equals(dir));
                places.add(new AgvnSaveLocations.Location(dir, AgvnSavePutBack.PROFILE + RENPY + "/" + dir.getName(), null));
            }
        }
        return places;
    }

    private static boolean twin(File saves, File dir) {
        File[] files = saves.listFiles(File::isFile);
        if (files != null) for (File f : files) {
            File other = new File(dir, f.getName());
            if (f.length() > 0 && other.isFile() && FileUtils.contentEquals(f, other)) return true;
        }
        return false;
    }

    /** The saves in those of {@code places} that surely are the game's: logs and what a program fills again may stay. */
    private static List<File> sure(List<AgvnSaveLocations.Location> places) throws IOException {
        List<File> files = new ArrayList<>();
        for (AgvnSaveLocations.Location place : places) if (place.sure)
            for (File f : AgvnSaveCopy.files(place)) if (!AgvnSaveNoise.file(f.getName())) files.add(f);
        return files;
    }

    /**
     * Copies {@code saves} to the new {@code zip}, then deletes them. {@code now} reads them again: they go only when the copy
     * has each one as it is then, else false. When one cannot be deleted all of them stay.
     */
    static boolean erase(AgvnSaveSet saves, File zip, Callable<AgvnSaveSet> now, File userReg, String prefsKey) throws Exception {
        List<File> files = sure(saves.places);
        saves.write(zip);
        if (!now.call().in(zip, true)) {
            zip.delete();
            return false;
        }
        Map<File, File> aside = new LinkedHashMap<>();
        boolean all = false;
        try {
            for (File f : files) { // under a name no game and no copy takes for a save
                boolean longName = f.getName().getBytes(StandardCharsets.UTF_8).length + AgvnSaveCopy.PART.length() > 255;
                File to = new File(f.getParentFile(), (longName ? String.valueOf(aside.size()) : f.getName()) + AgvnSaveCopy.PART);
                Files.move(f.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
                aside.put(to, f);
            }
            for (AgvnSaveLocations.Location place : saves.places) {
                AgvnHtmlSaves.emptied(place);
                if (place.sure && AgvnHtmlStorePlace.ZIP.equals(place.zipPath)) AgvnHtmlStoreFile.changed(place.dir); // the page too
            }
            AgvnSavePrefs.remove(userReg, prefsKey, line -> !AgvnSaveNoise.value(line));
            all = true;
        } finally {
            for (Map.Entry<File, File> e : aside.entrySet()) {
                if (all) e.getKey().delete();
                else if (!e.getKey().renameTo(e.getValue())) Log.w("AGVN", "only in " + zip + ": " + e.getValue());
            }
        }
        return true;
    }

    /** What stays, as the app does not know that it is this game's, or where it is; begins with an empty line, or "". */
    private static String left(Activity activity, Shortcut shortcut, AgvnSaveSet saves) throws IOException {
        List<String> dirs = new ArrayList<>();
        for (AgvnSaveLocations.Location place : saves.places)
            if (!place.sure && !AgvnSaveCopy.files(place).isEmpty()) dirs.add(AgvnSaveDialogs.readable(place.dir));
        return (dirs.isEmpty() ? "" : "\n\n" + activity.getString(R.string.agvn_nc_luu_reset_left, String.join("\n", dirs)))
                + (AgvnSaveDialogs.prefsUnknown(shortcut) ? "\n\n" + activity.getString(R.string.agvn_nc_luu_reset_prefs) : "");
    }

    /** The other games of the library that save in one of {@code places}: a second entry of the game, a version beside it. */
    private static String others(Activity activity, Shortcut shortcut, List<AgvnSaveLocations.Location> places) {
        Set<String> names = new TreeSet<>();
        for (File desktop : AgvnDuplicate.desktops(activity)) for (String name : AgvnCardFiles.names(desktop)) {
            File card = new File(desktop, name + ".desktop");
            if (card.isFile() && !card.equals(shortcut.file)
                    && shares(AgvnSaveOwners.read(card), places, desktop.equals(shortcut.file.getParentFile()))) names.add(name);
        }
        return String.join(", ", names);
    }

    /** {@code container}: {@code other} is in the same one, so its Windows user folder is the same. */
    static boolean shares(AgvnSaveOwners.Game other, List<AgvnSaveLocations.Location> places, boolean container) {
        for (AgvnSaveLocations.Location place : places) {
            String rel = AgvnSavePutBack.inProfile(place.zipPath);
            if (!place.sure) continue;
            if (rel != null) {
                if (container && !new AgvnSaveOwners(other, Collections.emptyList()).keep(Collections.singletonList(rel)).isEmpty())
                    return true;
            } else if (other.dir != null) {
                List<AgvnSaveLocations.Location> its = AgvnSaveLocations.inGameFolder(other.dir, other.engine);
                if (its.isEmpty() && (place.dir + File.separator).startsWith(other.dir + File.separator)) return true; // as told
                for (AgvnSaveLocations.Location own : its)
                    if (own.dir.equals(place.dir)) return true;
            }
        }
        return false;
    }
}
