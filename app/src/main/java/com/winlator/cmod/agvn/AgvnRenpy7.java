/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;

/**
 * Which Ren'Py a Ren'Py 6 or 7 game runs on when its runner is "Chạy nhẹ" (the player's choice in "Tự sửa lỗi", or
 * the profile's). These games are written in Python 2. Until now they ran on trial on Ren'Py 8 with Python 2's ways
 * put back ({@link AgvnRenpyPy2}), which a game may still stop on. The app now also holds Ren'Py 7.8.7, the last
 * Ren'Py in Python 2.7 ({@link AgvnRenpy7Activity}): the game runs as its makers ran it.
 * <p>Its saves are its own, in the app's folder for the game ({@link #home}), with a copy of the game's saves at
 * its first start there. Until 0.1.145 they were written into the game's own game/saves, on the word that its
 * Windows version reads them. It does not: a save of Ren'Py 7.8.7 stopped the game's own Ren'Py 7.4.11 as it was
 * loaded ("ImportError: No module named revertable"; then scenelists, rollback, parameter, display.displayable and
 * more that the older engine has not; measured on a PC with both engines, 18/12/2026). The other way, 7.4.11 to
 * 7.8.7, loads. A save "Chạy nhẹ" already wrote into game/saves stays there; nothing can make the old engine read it.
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

    /**
     * Where Ren'Py 7 keeps a game's saves: "renpy7" in the app's folder for the game ({@code publicDir}), which is
     * its ANDROID_OLD_PUBLIC, so game/saves in it. Not the trial's folder ({@link AgvnRenpyPy2#savesDir}): a save
     * there says the game was played on Ren'Py 8, and keeps it there ({@link #wanted}).
     */
    static File home(File publicDir) {
        return new File(publicDir, "renpy7");
    }

    /** True when {@code dir} holds a file: the trial's saves folder with a save or persistent data in it. */
    static boolean hasFiles(File dir) {
        File[] files = dir != null ? dir.listFiles() : null;
        if (files == null) return false;
        for (File f : files) if (f.isFile() && f.length() > 0 && !f.getName().endsWith(AgvnSaveCopy.PART)) return true;
        return false;
    }
}
