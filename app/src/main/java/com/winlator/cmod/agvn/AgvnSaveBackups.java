/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.GameSaveManager;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The zips of a game in AGVN-Player/Saves, and the layout of those "Sao lưu" writes (GameSaveManager.backup): paths in the
 * Windows user folder ("AppData/Roaming/..."), without a marker. "Xuất save" and "Nhập save" put theirs in the same
 * folder with another layout (AgvnSaveTransfer), and "Khôi phục" unpacked the newest one, whichever it was, as its own:
 * a "profile" and a "game" folder in the Windows user folder, "restored", and the game saw nothing.
 */
public final class AgvnSaveBackups {
    /** What "Khôi phục" may offer: auto-latest.zip and {@code <game>_<time in ms>.zip}, and an exported save. */
    private static final Pattern OFFERED = Pattern.compile("auto-latest\\.zip|.*_\\d{13}\\.zip|.*_save_\\d{8}-\\d{6}\\.zip");
    /** Saves zipped before others took their place: only the way back offers them, or a restore would undo an import. */
    private static final Pattern KEPT = Pattern.compile(".*_truoc-khi-[a-z-]+_\\d{8}-\\d{6}\\.zip");
    /** A backup's name, also as a file manager renames a second copy ("... (1).zip"). */
    private static final Pattern BACKUP = Pattern.compile("(?i)auto-latest.*\\.zip|.*_\\d{13}(?!\\d).*\\.zip");
    /** The parts of the Windows user folder where games save. */
    private static final Pattern SAVES = Pattern.compile("(?i)(?:AppData/(?:Roaming|Local|LocalLow)|Documents|Saved Games)/.+");
    /** Windows' own files and rubbish there: a backup of the whole folder holds them, and they are no save. */
    private static final Pattern NOT_SAVES = Pattern.compile("(?i)AppData/(?:[^/]+/Microsoft|Local/(?:Temp|CrashDumps))/.*");

    /** The folders of {@link #SAVES}, for names that a backup made on Android 9 or 10 cut short ({@link #path}). */
    private static final String[] TOPS = {"AppData/", "Documents/", "Saved Games/"};

    private AgvnSaveBackups() {}

    /** The newest zip "Khôi phục" may put back, or null. Other zips the player put in the folder are not the app's. */
    public static File latest(File dir) {
        return newest(dir, OFFERED);
    }

    /** The newest copy of saves that an import or a restore replaced, or null. */
    static File latestKept(File dir) {
        return newest(dir, KEPT);
    }

    private static File newest(File dir, Pattern names) {
        File newest = null;
        File[] files = dir.listFiles((d, name) -> names.matcher(name).matches());
        if (files != null)
            for (File f : files) if (newest == null || f.lastModified() > newest.lastModified()) newest = f;
        return newest;
    }

    /** True for a zip laid out as a backup: a backup's name and a save in it, or nothing but folders of saves. */
    static boolean is(String zipName, List<String> entries) {
        int saves = 0, others = 0;
        for (String entry : entries) {
            String rel = path(entry);
            // "Documents/file1.sav" may be a folder of the player's own that happens to have that name
            if (rel != null && SAVES.matcher(rel).matches() && rel.indexOf('/') != rel.lastIndexOf('/')) saves++;
            else others++;
        }
        return saves > 0 && (others == 0 || BACKUP.matcher(zipName).matches());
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

    /** Where {@code rel}, a path in the Windows user folder {@code profile}, is put back, or null: it is no save. */
    static File target(File profile, String rel) throws IOException {
        if (!SAVES.matcher(rel).matches() || NOT_SAVES.matcher(rel).matches()) return null;
        File to = AgvnSaveTransfer.inside(profile, rel);
        // the player's name and id of a game made for Steam stay the ones of this phone, as before
        return to != null && to.isFile() && GameSaveManager.isIdentityPath(rel) ? null : to;
    }
}
