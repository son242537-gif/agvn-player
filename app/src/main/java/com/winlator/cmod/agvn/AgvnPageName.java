/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.winlator.cmod.core.FileUtils;

import java.io.File;

/**
 * The name a web game's saves are kept under ({@link AgvnHtmlGame#hostFor}): that of its folder. A folder renamed in the
 * file manager ({@link AgvnFollowGames}) keeps the name it had, or its saves would be gone from it: {@link #FILE} in the
 * folder says it, and for which name of the folder, so that a copy under another name has saves of its own.
 */
final class AgvnPageName {
    /** In the game's folder: the name of its saves, and in the second line the folder's own when that was written. */
    static final String FILE = ".agvn-ten-save";

    private AgvnPageName() {}

    static String of(File folder) {
        return of(folder, folder.getName());
    }

    /** As the folder was called {@code name}. */
    private static String of(File folder, String name) {
        String[] lines = FileUtils.readString(new File(folder, FILE)).split("\n");
        return lines.length == 2 && !lines[0].isEmpty() && lines[1].equalsIgnoreCase(name) ? lines[0] : name;
    }

    /** {@code page}, where the game is now, was in {@code from}, which is {@code to} now. Once for a game. */
    static void follow(File page, File from, File to) {
        File folder = AgvnLightGame.folderOf(page);
        String was = AgvnFollowGames.path(folder.getPath(), to, from); // null: what was renamed lies in the game
        if (was == null || new File(was).getName().equalsIgnoreCase(folder.getName())) return;
        String saves = of(folder, new File(was).getName());
        File file = new File(folder, FILE);
        if (saves.equalsIgnoreCase(folder.getName())) file.delete(); // called as at first again
        else if (!FileUtils.writeString(file, saves + "\n" + folder.getName())) Log.w("AGVN", "saves of " + saves + " not followed to " + folder);
    }
}
