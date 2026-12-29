/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;

/**
 * What the folder AGVN-Player keeps of a game under the name of its card: the icon the player picked, the one the app
 * made (its note with it, so that it is not made again), its cover and banner, the copy of its profile, and the folders
 * of its save copies and its logs.
 */
final class AgvnNamedFiles {
    /** Pictures the library makes itself, with the game's name on them when the game has none of its own. */
    private static final String[] MADE = {"covers/%s.png", "banners/%s.png"};
    private static final String[] FILES = {"icons/%s.user.png", "icons/%s.png", "icons/%s.png.agvn", "covers/%s.png",
            "covers/%s.png.agvn", "banners/%s.png", "banners/%s.png.agvn", "profiles/%s/" + AgvnProfile.FILE_NAME};

    private AgvnNamedFiles() {}

    static File profile(File root, String name) {
        return new File(root, "profiles/" + name + "/" + AgvnProfile.FILE_NAME);
    }

    /**
     * What is kept for the card {@code from} is kept for the card {@code to} now, instead of what an earlier game called
     * so left. {@code both}: there still is a card {@code from}, which keeps its own. The files keep their dates: of the
     * profile here and the one in the game's folder, the one edited last counts ({@link AgvnProfileEnv}).
     */
    static void carry(File root, String from, String to, boolean both) {
        for (String file : FILES) carry(new File(root, String.format(file, from)), new File(root, String.format(file, to)), both);
        for (String file : MADE) {
            File picture = new File(root, String.format(file, to)), note = AgvnCovers.noteFor(picture);
            if (!note.isFile()) continue; // the player's own
            picture.delete(); // it may have the old name on it: the library makes it again
            note.delete();
        }
    }

    /**
     * The pictures the player gave the card {@code from} are the new version's, {@code to}, too. Not those the app made, which
     * have the game's name and version on them, nor the profile, which is of its own files.
     */
    static void pictures(File root, String from, String to) {
        for (String file : new String[]{"icons/%s.user.png", MADE[0], MADE[1]}) {
            File picture = new File(root, String.format(file, from));
            if (picture.isFile() && !AgvnCovers.noteFor(picture).isFile()) carry(picture, new File(root, String.format(file, to)), true);
        }
    }

    private static void carry(File from, File to, boolean both) {
        if (oneFile(from, to)) return;
        to.delete();
        if (!from.isFile()) return;
        to.getParentFile().mkdirs();
        if (!both) from.renameTo(to);
        else if (FileUtils.copy(from, to)) to.setLastModified(from.lastModified());
    }

    /**
     * The folder {@code from} of a game is {@code to} now, or is copied there for {@code both} cards. What an earlier
     * game called so left there is put aside and not mixed in: "Khôi phục" offers the newest of the folder.
     */
    static void folder(File from, File to, boolean both) {
        if (oneFile(from, to)) return;
        if (to.isDirectory() && !to.renameTo(new File(to.getPath() + "_cu_" + System.currentTimeMillis()))) return;
        if (!from.isDirectory()) return;
        if (both) copy(from, to);
        else from.renameTo(to);
    }

    /** Dates and all: of save copies the newest counts. One that the phone has no room for is left out, not cut short. */
    private static void copy(File from, File to) {
        File[] inside = from.listFiles();
        if (inside != null) for (File file : inside) copy(file, new File(to, file.getName()));
        else if (FileUtils.copy(from, to) && to.length() == from.length()) to.setLastModified(from.lastModified());
        else to.delete();
    }

    /** The shared storage does not tell "Game" from "game": only the card's own file has another name then. */
    private static boolean oneFile(File a, File b) {
        return a.getPath().equalsIgnoreCase(b.getPath());
    }
}
