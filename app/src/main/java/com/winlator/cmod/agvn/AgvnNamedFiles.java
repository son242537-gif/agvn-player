/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;

/**
 * What the folder AGVN-Player keeps of a game under the name of its card: the icon the player picked, the one the app
 * made (its note with it, so that it is not made again), and the copy of its profile.
 */
final class AgvnNamedFiles {
    private static final String[] FILES = {"icons/%s.user.png", "icons/%s.png", "icons/%s.png.agvn",
            "profiles/%s/" + AgvnProfile.FILE_NAME};

    private AgvnNamedFiles() {}

    static File profile(File root, String name) {
        return new File(root, "profiles/" + name + "/" + AgvnProfile.FILE_NAME);
    }

    /**
     * What is kept for the card {@code from} is there for the card {@code to} as well. The files keep their dates: of
     * the profile here and the one in the game's folder, the one edited last counts ({@link AgvnProfileEnv}).
     */
    static void copy(File root, String from, String to) {
        for (String file : FILES) {
            File old = new File(root, String.format(file, from)), copy = new File(root, String.format(file, to));
            if (old.isFile() && FileUtils.copy(old, copy)) copy.setLastModified(old.lastModified());
        }
    }
}
