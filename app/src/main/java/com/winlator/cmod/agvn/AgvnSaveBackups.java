/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.GameSaveManager;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The zips of a game in AGVN-Player/Saves, and the layout of those "Sao lưu" wrote until 12/2026: paths in the Windows
 * user folder ("AppData/Roaming/..."), without a marker. "Xuất save" and "Nhập save" put theirs in the same folder with
 * another layout (AgvnSaveTransfer), and "Khôi phục" unpacked the newest one, whichever it was, as its own: a "profile" and
 * a "game" folder in the Windows user folder, "restored", and the game saw nothing. All copies have that other layout now.
 */
public final class AgvnSaveBackups {
    /** The old backups: the one made as a game closed, and those the player asked for, {@code <game>_<time in ms>.zip}. */
    private static final String AUTO_LATEST = "auto-latest.zip";
    private static final Pattern OLD = Pattern.compile("auto-latest\\.zip|.*_\\d{13}\\.zip");
    /** What was copied since: by the player, by the app itself, and saves before others took their place. */
    private static final Pattern COPY = Pattern.compile(".*_(save|" + AgvnSaveKeeper.KIND + "|truoc-khi-[a-z-]+)_\\d{8}-\\d{6}\\.zip");
    /** A backup's name, also as a file manager renames a second copy ("... (1).zip"); not that of an exported save. */
    private static final Pattern BACKUP = Pattern.compile("(?i)(?!.*_(?:save|" + AgvnSaveKeeper.KIND
            + "|truoc-khi-[a-z-]+)_\\d{8}-\\d{6})(?:auto-latest|.*_\\d{13}(?!\\d)).*\\.zip");
    /** The parts of the Windows user folder where most games save: they tell a backup from a zip of the player's own. */
    private static final Pattern SAVES = Pattern.compile("(?i)(?:AppData/(?:Roaming|Local|LocalLow)|Documents|Saved Games)/.+");
    /** Windows' own files, rubbish and the library's entries in that folder: a backup of all of it holds them too. */
    private static final Pattern NOT_SAVES = Pattern.compile(
            "(?i)(?:AppData/(?:[^/]+/Microsoft|Local/(?:Temp|CrashDumps))|Desktop|Temp)/.*");
    /**
     * What "Khôi phục" of 0.1.147 and before left in that folder: an exported zip, unpacked as if it were a backup. All
     * games of the container share the folder, and a backup of it then held old saves of any of them, under names that
     * in an exported zip are those of the game's own places.
     */
    private static final Pattern STRAYS = Pattern.compile("agvn-save\\.txt|(?:game|profile|registry|renpy[78])/.*");

    /** As many of the {@link #kept} ones stay, and all of the last week: by then a wrong import has been seen. */
    private static final int KEPT_STAY = 5;
    /** Of the copies the app makes by itself, as many stay, and no more bytes of them; the newest one always. */
    private static final int AUTO_STAY = 3;
    private static final long AUTO_BYTES = 200L << 20;
    private static final long HOUR_MS = 3_600_000L, WEEK_MS = 7 * 24 * HOUR_MS;

    static final Comparator<File> NEWEST = Comparator.comparingLong(File::lastModified).reversed();

    /** What is known to lie in that folder, for names that a backup made on Android 9 or 10 cut short ({@link #path}). */
    private static final String[] TOPS = {"AppData/", "Documents/", "Saved Games/", "Desktop/", "Temp/", "game/", "profile/",
            "registry/", AgvnSaveTransfer.MARKER};

    private AgvnSaveBackups() {}

    /** The copies in {@code dir}, the newest first. Other zips the player put in the folder are not the app's. */
    static List<File> list(File dir) {
        File[] zips = dir.listFiles((d, name) -> OLD.matcher(name).matches() || COPY.matcher(name).matches());
        List<File> list = new ArrayList<>();
        if (zips != null) list.addAll(Arrays.asList(zips));
        list.sort(NEWEST);
        return list;
    }

    /** By whom the copy {@code zipName} was made: "save" by the player, {@link AgvnSaveKeeper#KIND}, or before what. */
    static String kind(String zipName) {
        Matcher copy = COPY.matcher(zipName);
        return copy.matches() ? copy.group(1) : zipName.equals(AUTO_LATEST) ? AgvnSaveKeeper.KIND : "save";
    }

    /** True for saves that were zipped before others took their place. */
    static boolean kept(String zipName) {
        return kind(zipName).startsWith("truoc-khi-");
    }

    /**
     * True when the saves in the game, last written at {@code last}, are newer than those of {@code kept}, the newest of
     * which is of {@code saved}. A change of Wine keeps the time of each save. What a restore or an import put back has the
     * time of just then ({@link AgvnSaveCopy#finish}), so only what was written later is newer.
     */
    static boolean newer(File kept, long saved, long last) {
        return last > (kept.getName().contains("_truoc-khi-chuyen_") ? saved + 2_000 : kept.lastModified() + 60_000);
    }

    /**
     * Deletes the oldest saves that were kept as others took their place; there was no end to them. Not those the player
     * deleted ({@link AgvnSaveReset}): nothing took their place, and there may be no other copy of that playthrough.
     */
    static void tidy(File dir) {
        int count = 0;
        for (File zip : list(dir)) {
            if (!kept(zip.getName()) || kind(zip.getName()).equals("truoc-khi-xoa")) continue;
            if (++count > KEPT_STAY && age(zip) > WEEK_MS) zip.delete();
        }
    }

    /** Deletes the oldest of the copies the app made by itself, and what it had not written to the end when it was closed. */
    static void prune(File dir) {
        int count = 0;
        long bytes = 0;
        for (File zip : list(dir)) {
            if (!kind(zip.getName()).equals(AgvnSaveKeeper.KIND) || zip.getName().equals(AUTO_LATEST)) continue;
            bytes += zip.length();
            if (++count > AUTO_STAY || count > 1 && bytes > AUTO_BYTES) zip.delete();
        }
        File[] parts = dir.listFiles((d, name) -> name.endsWith(".zip" + AgvnSaveCopy.PART));
        if (parts != null) for (File part : parts) if (age(part) > HOUR_MS) part.delete();
    }

    private static long age(File file) {
        return System.currentTimeMillis() - file.lastModified();
    }

    /** True for the name of a backup, which tells for sure in the game's own folder of them. */
    static boolean named(String zipName) {
        return BACKUP.matcher(zipName).matches();
    }

    /**
     * True for a zip laid out as a backup: a backup's name and a save in it, or nothing but folders of saves. One that
     * has the marker of an exported zip too is a backup with {@link #STRAYS}: an exported zip has no such folder.
     */
    static boolean is(String zipName, List<String> entries) {
        int saves = 0, others = 0;
        boolean marker = false;
        for (String entry : entries) {
            String rel = path(entry);
            marker |= AgvnSaveTransfer.MARKER.equals(rel);
            // "Documents/file1.sav" may be a folder of the player's own that happens to have that name
            if (rel != null && SAVES.matcher(rel).matches() && rel.indexOf('/') != rel.lastIndexOf('/')) saves++;
            else others++;
        }
        return saves > 0 ? others == 0 || marker || named(zipName) : marker && named(zipName);
    }

    /** {@code backup} read as an exported zip: whatever its files are called, they are of the Windows user folder. */
    static AgvnSaveTransfer.Source asExport(AgvnSaveTransfer.Source backup) {
        return new AgvnSaveTransfer.Source() {
            @Override public String name() { return backup.name(); }
            @Override public InputStream open() throws IOException { return backup.open(); }
            @Override public String exported(String entry) {
                String rel = path(entry);
                return rel == null || stray(rel) ? null : AgvnSavePutBack.PROFILE + rel;
            }
        };
    }

    /** False for a file of the Windows user folder that surely is no save: Windows' own, or left by an old restore. */
    static boolean mayBeSave(String rel) {
        return !NOT_SAVES.matcher(rel).matches() && !stray(rel);
    }

    /** True for a file of the Windows user folder that an old restore left there ({@link #STRAYS}). */
    public static boolean stray(String rel) {
        return STRAYS.matcher(rel).matches();
    }

    /**
     * The path in the Windows user folder that a backup's {@code entry} names, or null. On Android 9 and 10 the app wrote
     * names without their first letter ("ppData/Roaming/...") until 12/2026: put back as they are, they went to a folder
     * no game reads.
     */
    static String path(String entry) {
        String rel = GameSaveManager.remapArchiveEntry(entry);
        if (rel != null) for (String top : TOPS) if (rel.startsWith(top.substring(1))) return top.charAt(0) + rel;
        return rel;
    }

    /**
     * Where {@code rel}, a path in the Windows user folder {@code profile}, is put back, or null: it is surely no save. Any
     * other file may be one: all of the folder is backed up when the game's part of it is not known, and some games save
     * right under it, in a folder of their own or Java's ".prefs". Theirs was in the zip, and left out without a word.
     */
    static File target(File profile, String rel) throws IOException {
        if (NOT_SAVES.matcher(rel).matches()) return null;
        File to = AgvnSaveTransfer.inside(profile, rel);
        // the player's name and id of a game made for Steam stay the ones of this phone, as before
        return to != null && to.isFile() && GameSaveManager.isIdentityPath(rel) ? null : to;
    }
}
