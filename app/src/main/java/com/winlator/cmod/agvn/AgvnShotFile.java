/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.util.Properties;
import java.util.function.IntPredicate;

/**
 * Where the pictures of "Chụp ảnh game" ({@link AgvnShot}) go, and what of one is the game's. Many of these games are for
 * adults, so the player says once whether the phone's gallery shows the pictures or the app keeps them in a folder of its
 * own, which the gallery leaves out. Kept in a file: the Ren'Py and RPG Maker games run in processes of their own, and
 * SharedPreferences keeps each process's first read. Pure Java.
 */
final class AgvnShotFile {
    /** The app's own folder, in AGVN-Player on the phone's storage. */
    static final String OWN_FOLDER = "screenshots";
    static final String CHOICE_FILE = "agvn-shot.properties";
    private static final String TO = "to", GALLERY = "gallery", OWN = "own";
    /** A picture whose size is odd has a line more at one end. */
    private static final int UNEVEN = 2;

    private AgvnShotFile() {}

    /** True: the gallery; false: the app's own folder; null: the player was not asked yet. */
    static Boolean gallery(File filesDir) {
        String to = AgvnPropsFile.load(new File(filesDir, CHOICE_FILE)).getProperty(TO, "");
        return to.equals(GALLERY) ? Boolean.TRUE : to.equals(OWN) ? Boolean.FALSE : null;
    }

    static void choose(File filesDir, boolean gallery) {
        Properties props = new Properties();
        props.setProperty(TO, gallery ? GALLERY : OWN);
        AgvnPropsFile.store(props, new File(filesDir, CHOICE_FILE), "AGVN Player: game pictures");
    }

    /**
     * A new, empty file for a picture taken at {@code stamp} ("yyyyMMdd-HHmmss"): in the album AGVN-Player of the phone's
     * {@code pictures}, as the videos are in Movies, or in {@code app}, the app's folder on the phone's storage.
     */
    static File fresh(File pictures, File app, boolean gallery, String stamp) throws IOException {
        File dir = gallery ? new File(pictures, AgvnRecordService.FOLDER) : new File(app, OWN_FOLDER);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("no folder " + dir);
        if (!gallery) new File(dir, AgvnUnpack.NOMEDIA).createNewFile(); // before the first picture is there to be found
        File file = new File(dir, "AGVN-" + stamp + ".png");
        for (int n = 2; !file.createNewFile(); n++) file = new File(dir, "AGVN-" + stamp + "-" + n + ".png");
        return file;
    }

    /**
     * How many of a picture's {@code lines} (its columns or its rows) are a black bar at each end: a game is drawn in the
     * middle of the screen, so both bars are the same. 0 without them, for a picture that is black all over, and when
     * hardly anything would be left: that is a dark scene.
     */
    static int bar(int lines, IntPredicate black) {
        int first = 0, last = lines - 1;
        while (first < lines && black.test(first)) first++;
        while (last > first && black.test(last)) last--;
        int end = lines - 1 - last, bar = Math.min(first, end);
        return Math.abs(first - end) > UNEVEN || lines - 2 * bar < lines / 5 ? 0 : bar;
    }
}
