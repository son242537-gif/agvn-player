/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;

/**
 * Which Ren'Py a Ren'Py 6 or 7 game runs on when its runner is "Chạy nhẹ" (the player's choice in "Tự sửa lỗi", or
 * the profile's). These games are written in Python 2. Until now they ran on trial on Ren'Py 8 with Python 2's ways
 * put back ({@link AgvnRenpyPy2}), which a game may still stop on. The app now also holds Ren'Py 7.8.7, the last
 * Ren'Py in Python 2.7 ({@link AgvnRenpy7Activity}): the game runs as its makers ran it, and its saves are the ones
 * its Windows version reads, so they stay in the game's own folder.
 * <p>A game that was played on trial keeps the trial: its saves there were written by Ren'Py 8, which Ren'Py 7 cannot
 * read, and a game that runs must not lose them. Pure Java.
 */
final class AgvnRenpy7 {
    private AgvnRenpy7() {}

    /**
     * True when the game goes to Ren'Py 7: the APK holds that engine, the game is Python 2 ({@code python},
     * {@link AgvnRenpyGame#pythonOf}), and its trial on Ren'Py 8 has no saves.
     */
    static boolean wanted(boolean bundled, int python, boolean trialSaves) {
        return bundled && python == 2 && !trialSaves;
    }

    /** True when {@code dir} holds a file: the trial's saves folder with a save or persistent data in it. */
    static boolean hasFiles(File dir) {
        File[] files = dir != null ? dir.listFiles() : null;
        if (files == null) return false;
        for (File f : files) if (f.isFile() && f.length() > 0) return true;
        return false;
    }
}
