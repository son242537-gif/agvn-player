/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaScannerConnection;
import android.os.Build;
import android.util.Log;

import androidx.preference.PreferenceManager;

import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A game's pictures, music and films kept out of the phone's Gallery and music player: a ".nomedia" in the game's own
 * folder, and Android told to look at the folder again, so what it had listed already goes. A game the app unpacks has
 * one from the start ({@link AgvnUnpackFiles}); a folder copied by hand had none, and an adult game's pictures stood in
 * the Gallery among the player's own. Written when a game is added, and once for the games the library already has.
 *
 * <p>Never where the player's own pictures may lie, for they would leave the Gallery too: not in a folder shared with
 * other things (the storage itself, Download, AGVN, Games, a chat app's), nor among the phone's own pictures, films and
 * music, nor in a folder with pictures named as cameras and chat apps name them. Such a game stays as it was.
 * Pure Java but {@link #mark(Context, File)} and {@link #markLibraryOnce}.
 */
public final class AgvnNoMedia {
    private static final String TAG = "AGVN";
    private static final String PREF_DONE = "agvn_nomedia_library";
    /** Folders at the top of a storage that hold the phone's own files, with all that is in them. */
    private static final Set<String> PHONE = new HashSet<>(Arrays.asList("android", "dcim", "pictures", "movies", "music",
            "ringtones", "alarms", "notifications", "podcasts", "audiobooks", "recordings", "miui", "tencent", "lost.dir"));
    /** Names of folders that hold other things beside a game, wherever they are. */
    private static final Set<String> SHARED = new HashSet<>(Arrays.asList("download", "downloads", "documents", "games",
            "agvn", "agvn-player", "winlator", "backup", "backups", "camera", "screenshots", "photos", "images", "videos",
            "browser", "bluetooth", "quick share", "nearby share", "shareit", "telegram", "telegram documents",
            "telegram files", "telegram images", "telegram video", "zalo", "whatsapp", "messenger", "facebook", "wechat",
            "weixin", "qq", "qqfile_recv"));
    /** "IMG_20260102_….jpg", "Screenshot_2026-01-02-….png", "IMG_1234.JPG", "z5012345678901_….jpg", "FB_IMG_….jpg"... */
    private static final Pattern PERSONAL = Pattern.compile(
            "(?:(?:img|vid|pxl|mvimg|pano|burst|screenshot|screen[ _-]?record(?:ing|er)?|photo|video|signal)?[ _-]*"
            + "20\\d\\d[-_.]?[01]\\d[-_.]?[0-3]\\d[ _.-]?\\d{2}.*|(?:img|vid)-20\\d{6}-wa\\d+.*|z\\d{12,}_.*"
            + "|(?:fb_img|received)_\\d{8,}.*)\\.(?:jpe?g|png|heic|heif|webp|gif|dng|mp4|mov|3gp|mkv)"
            + "|(?:img|dsc|dscn|dscf|mvi)[_-]?\\d{4}\\.(?:jpe?g|heic|dng|mp4|mov)", Pattern.CASE_INSENSITIVE);

    /** What became of a folder: marked now, marked before, not one to mark, or not known yet (its card is out). */
    enum Mark { NEW, HAD, NO, LATER }

    private AgvnNoMedia() {}

    /** At "Thêm game", off the main thread. */
    static void mark(Context ctx, File gameDir) {
        if (mark(gameDir, AgvnGameImporter.storageVolumes()) == Mark.NEW) rescan(ctx, Collections.singletonList(gameDir));
    }

    /**
     * At the app's start: the games added before this. Once, so a ".nomedia" the player takes out stays out; tried
     * again at the next start only while a game's storage is out or cannot be written.
     */
    public static void markLibraryOnce(Context context) {
        Context ctx = context.getApplicationContext();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx);
        if (prefs.getBoolean(PREF_DONE, false)) return;
        new Thread(() -> {
            try {
                if (AgvnGameImporter.storageBlocked()) return;
                List<File> volumes = AgvnGameImporter.storageVolumes(), marked = new ArrayList<>();
                boolean all = true;
                for (Shortcut s : new ContainerManager(ctx).loadShortcuts()) {
                    File dir = AgvnImportTwin.folderOf(s);
                    Mark mark = dir == null ? Mark.NO : mark(dir, volumes);
                    if (mark == Mark.NEW) marked.add(dir);
                    all &= mark != Mark.LATER;
                }
                rescan(ctx, marked);
                if (all) prefs.edit().putBoolean(PREF_DONE, true).apply();
            } catch (RuntimeException e) {
                Log.w(TAG, "the library's folders not marked for the Gallery", e);
            }
        }, "AgvnNoMedia").start();
    }

    /** Writes {@code gameDir}'s ".nomedia" when it is a folder of the game alone on one of {@code volumes}. */
    static Mark mark(File gameDir, List<File> volumes) {
        String path = AgvnGameScanner.canonical(gameDir), inside = null;
        for (File volume : volumes) {
            String root = AgvnGameScanner.canonical(volume);
            if (path.equals(root)) return Mark.NO;
            if (path.startsWith(root + File.separator)) inside = path.substring(root.length() + 1);
        }
        // a game in drive C is in the app's own storage, which no Gallery reads; a card may come back
        if (inside == null) return gameDir.getPath().replace('\\', '/').startsWith("/storage/") ? Mark.LATER : Mark.NO;
        if (!own(inside.replace(File.separatorChar, '/')) || !gameDir.isDirectory()) return Mark.NO;
        File file = new File(gameDir, AgvnUnpack.NOMEDIA);
        if (file.exists()) return Mark.HAD;
        if (personal(gameDir, 1)) return Mark.NO;
        try {
            return file.createNewFile() ? Mark.NEW : Mark.HAD;
        } catch (IOException e) {
            Log.w(TAG, file + " not written: " + e.getMessage());
            return Mark.LATER;
        }
    }

    /** True when {@code path}, below a storage's root ("Download/Game"), may be the folder of a game alone. */
    static boolean own(String path) {
        String[] names = path.toLowerCase(Locale.ROOT).split("/");
        return !PHONE.contains(names[0]) && !SHARED.contains(names[names.length - 1]);
    }

    /** True for a folder that holds other things beside a game: Download, Games, a storage's top ("emulated/0"). */
    static boolean shared(File dir) {
        String above = dir.getParentFile() == null ? "storage" : dir.getParentFile().getName();
        return above.equals("storage") || above.equals("emulated") || SHARED.contains(dir.getName().toLowerCase(Locale.ROOT));
    }

    /** True when a picture or a film in {@code dir}, or {@code levels} folders below it, is named as the player's own. */
    private static boolean personal(File dir, int levels) {
        File[] files = dir.listFiles();
        if (files == null) return false;
        for (File f : files) if (isPersonal(f.getName())) return true;
        if (levels > 0) for (File f : files) if (f.isDirectory() && personal(f, levels - 1)) return true;
        return false;
    }

    static boolean isPersonal(String name) {
        return PERSONAL.matcher(name).matches();
    }

    /** Android's list of pictures is made again for the folders marked now, one after the other. */
    private static void rescan(Context ctx, List<File> dirs) {
        if (dirs.isEmpty()) return;
        String[] paths = new String[dirs.size()];
        for (int i = 0; i < paths.length; i++) {
            // Android 9 clears a folder when told of its ".nomedia"; later ones look the whole folder through
            File dir = dirs.get(i);
            paths[i] = (Build.VERSION.SDK_INT >= 29 ? dir : new File(dir, AgvnUnpack.NOMEDIA)).getPath();
        }
        MediaScannerConnection.scanFile(ctx, paths, null, null);
        Log.i(TAG, "kept out of the Gallery: " + dirs.size() + " game folders");
    }
}
