/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;
import android.webkit.JavascriptInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Pattern;

/**
 * An RPG Maker MV/MZ game's saves as files in its save folder (save/ beside its index.html), where the game keeps them
 * on a PC: MV's file1.rpgsave, global.rpgsave, config.rpgsave, MZ's file1.rmmzsave... In a phone browser the engine
 * keeps them in the page's own storage instead, which neither "Nhập save" / "Xuất save" nor the game's Windows version
 * reaches. html-compat.js hands them here (window.{@value #NAME}) in the same text the PC writes (UTF-8, as NW.js does),
 * so the files go both ways. Only save names, never a path. WebView calls it on its own thread.
 */
final class AgvnHtmlSaves {
    static final String NAME = "AgvnSaves", FOLDER = "save";
    private static final String TAG = "AGVN";
    /**
     * A save's file name: no folder, nothing Windows refuses, at most 60 characters (with ".agvn-part", under the
     * 255 bytes of a file name). Plugins name their own data so too ("fileMy Plugin Data.rpgsave", "Thành tựu.rmmzsave"),
     * which the first rule (a-z, digits, "_" and "-") refused (09/10/2026). html-compat.js's SAVE_NAME is the same.
     */
    static final Pattern FILE = Pattern.compile("[\\p{L}\\p{N}_-][\\p{L}\\p{M}\\p{N} _.()\\[\\]-]{0,59}\\.(?:rpgsave|rmmzsave)");

    /** In the folder after "Xóa save": it is empty because the player wants it so. Named so that no copy takes it for a save. */
    private static final String EMPTIED = "browser" + AgvnSaveCopy.PART;

    private final File dir;

    /** {@code indexDir}: the folder of the game's index.html (www/ for an MV game made for PC). */
    AgvnHtmlSaves(File indexDir) {
        dir = folder(indexDir);
    }

    /** The save folder of the game with its index.html in {@code indexDir}: the page's, and what a backup, a restore and a delete take. */
    static File folder(File indexDir) {
        return new File(AgvnWebPackPlace.savesIn(indexDir), FOLDER);
    }

    /** {@link #folder} for {@link AgvnSaveLocations}; "game/resources/app/save" in an Electron game. */
    static AgvnSaveLocations.Location place(File gameDir, File indexDir) {
        File saves = folder(indexDir);
        String inGame = AgvnProfileSettings.relative(gameDir, saves);
        return new AgvnSaveLocations.Location(saves, "game/" + (inGame != null ? inGame : FOLDER), null);
    }

    /** True for a save's file name ("file1.rpgsave"): no folder, no other kind of file. */
    static boolean valid(String name) {
        return name != null && FILE.matcher(name).matches();
    }

    /** The save's text, or null when there is none or it cannot be read. */
    @JavascriptInterface
    public String read(String name) {
        if (!valid(name)) return null;
        File f = new File(dir, name);
        try {
            return f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8) : null;
        } catch (IOException | RuntimeException e) { // RuntimeException: a name the file system cannot hold
            Log.w(TAG, "save " + f + " not read", e);
            return null;
        }
    }

    /** Writes a save; the one it replaces stays whole until the new one is on disk. False when it could not. */
    @JavascriptInterface
    public boolean write(String name, String text) {
        if (!valid(name) || text == null) return false;
        File f = new File(dir, name), part = new File(dir, name + ".agvn-part");
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
            try (FileOutputStream out = new FileOutputStream(part)) {
                out.write(text.getBytes(StandardCharsets.UTF_8));
                out.getFD().sync();
            }
            // a rename replaces the old save at once; a storage that will not rename over a file gets it removed first
            if (!part.renameTo(f) && !(f.delete() && part.renameTo(f))) throw new IOException("cannot replace " + f);
            return true;
        } catch (IOException e) {
            Log.w(TAG, "save " + f + " not written", e);
            part.delete();
            return false;
        }
    }

    @JavascriptInterface
    public boolean exists(String name) {
        return valid(name) && new File(dir, name).isFile();
    }

    @JavascriptInterface
    public void remove(String name) {
        File f = valid(name) ? new File(dir, name) : null;
        if (f != null && f.isFile() && !f.delete()) Log.w(TAG, "save " + f + " not deleted");
    }

    /** True when saves can be written here; else the game keeps saving in its browser storage, as before. */
    @JavascriptInterface
    public boolean writable() {
        File probe = new File(dir, ".agvn-probe");
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) return false;
            try (FileOutputStream out = new FileOutputStream(probe)) {
                out.write(0);
            }
            return probe.delete();
        } catch (IOException e) {
            Log.w(TAG, "save folder " + dir + " cannot be written: saves stay in the browser", e);
            return false;
        }
    }

    /**
     * True when the folder holds a save, or was {@link #emptied}: the game's saves are then these files, not what the
     * browser kept before.
     */
    @JavascriptInterface
    public boolean any() {
        String[] names = dir.list();
        if (names != null) for (String n : names) if (valid(n) || EMPTIED.equals(n)) return true;
        return false;
    }

    /** {@code place} was emptied to play from the start: what the browser kept before does not come back ({@link #any}). */
    static void emptied(AgvnSaveLocations.Location place) throws IOException {
        if (place.zipPath.matches("game/(?:www/)?" + FOLDER) && place.dir.isDirectory()) new File(place.dir, EMPTIED).createNewFile();
    }
}
