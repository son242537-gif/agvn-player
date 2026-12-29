/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.ActivityManager;
import android.content.Context;
import android.util.Log;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Ren'Py 8.6.2, the second Ren'Py 8 of "Chạy nhẹ" (docs/agvn/engine-rieng.md): for games made with a later Ren'Py than
 * the 8.5.3 in the APK, which cannot read their compiled scripts ({@link AgvnRenpyNewer}) and lacks what they may use.
 * Its library and engine are a part the app downloads for the first such game ({@link AgvnParts#RENPY86}, made by
 * app/agvn-renpy86.gradle), unpacked into files/renpy86. The start files (main.py, agvn_*.py) are not in the part:
 * they are the ones of assets/agvn/renpy8.zip, so that an app update brings them to both Ren'Py 8. Until the part is
 * published nothing here is used, and such games run on 8.5.3 or on Windows as before. Older games stay on 8.5.3.
 * Pure Java (JVM-testable) except the methods with a Context.
 */
final class AgvnRenpy86 {
    private static final String TAG = "AGVN";
    /** Its number among the engines ({@link AgvnRenpyFiles#dir}). */
    static final int ENGINE = 86;
    static final int[] NEWEST = {8, 6};
    /** Bytes of its files: the library (36 MB) and the engine (23 MB), with some room. */
    static final long UNPACKED_BYTES = 72L << 20;
    /** Ren'Py's Python code looks for SDL's functions in a file of this name, in the engine's folder. */
    static final String LIBRARY = "librenpython.so";
    private static final String START_STAMP = ".agvn-start";
    /** Shortcut extra: the {@link #answer} "Để sau" was said to. */
    static final String EXTRA_LATER = "agvnRenpy86Later";

    private AgvnRenpy86() {}

    /** True once the part is on the project's Releases; only then does the build have the screen that runs it. */
    static boolean published() {
        return AgvnParts.RENPY86.size > 0;
    }

    /** True for a game to look at before it starts: made with a later Ren'Py than the APK's ({@link AgvnRenpy86Gate}). */
    static boolean asks(File gameDir) {
        return published() && AgvnRenpyNewer.later(gameDir, AgvnRenpyNewer.NEWEST);
    }

    /**
     * True when such a game is to run on 8.6. One that comes with its sources runs on 8.5.3 too, and when it did so
     * the last time, without an error, it stays there: a game that runs well is asked for no download. {@code
     * publicDir}: where its Ren'Py writes log.txt and its errors ({@link AgvnRenpyGame#publicDir}).
     */
    static boolean wanted(File gameDir, File publicDir) {
        return AgvnRenpyNewer.tooNew(gameDir, AgvnRenpyNewer.NEWEST) || !ranWell(publicDir);
    }

    /**
     * What "Để sau" to the download is kept as, so that a game 8.5.3 can run is not asked at each start after an error
     * in it: this version of the app and this build of the game (each has a script_version.txt of its own).
     * Another one of either is asked again. Null for a game 8.5.3 cannot read: that one goes to Windows, and stays there.
     */
    static String answer(File gameDir, long app) {
        if (AgvnRenpyNewer.tooNew(gameDir, AgvnRenpyNewer.NEWEST)) return null;
        return app + "/" + new File(gameDir, "game/script_version.txt").lastModified();
    }

    /** By log.txt, made anew at each run: "2026-12-29 07:08:13 UTC", the phone, "Ren'Py 8.5.3.26051504". */
    private static boolean ranWell(File publicDir) {
        try (BufferedReader log = new BufferedReader(new FileReader(new File(publicDir, "log.txt")))) {
            String time = log.readLine(), phone = log.readLine(), renpy = log.readLine();
            String own = "Ren'Py " + AgvnRenpyNewer.NEWEST[0] + "." + AgvnRenpyNewer.NEWEST[1] + ".";
            if (phone == null || renpy == null || !renpy.startsWith(own)) return false;
            // an error file stays there when a later run goes well
            long began = Instant.parse(time.replace(" UTC", "Z").replace(' ', 'T')).toEpochMilli();
            for (String error : new String[]{"traceback.txt", "errors.txt"}) {
                if (new File(publicDir, error).lastModified() > began - AgvnEngineLogs.OLD_SLACK_MS) return false;
            }
            return true;
        } catch (IOException | DateTimeException e) {
            return false; // it has not run here
        }
    }

    /** True when the phone has what Ren'Py 8.6 draws with. */
    static boolean hasGraphics(Context ctx) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        return am == null || am.getDeviceConfigurationInfo().reqGlEsVersion >= 0x30000;
    }

    /** True when the part is unpacked: nothing has to be downloaded. */
    static boolean unpacked(Context ctx) {
        return AgvnRenpyFiles.marked(dir(ctx), AgvnRenpyFiles.STAMP, AgvnParts.RENPY86.sha256);
    }

    private static File dir(Context ctx) {
        return new File(ctx.getFilesDir(), AgvnRenpyFiles.dir(ENGINE));
    }

    /** The engine folder, off the main thread: unpacked first when it is not, and with this app's start files. */
    static synchronized File prepare(Context ctx) throws IOException {
        File dir = dir(ctx);
        if (!unpacked(ctx)) {
            Log.i(TAG, "unpacking " + AgvnParts.RENPY86.file + " into " + dir);
            try (InputStream zip = new FileInputStream(AgvnParts.file(ctx, AgvnParts.RENPY86))) {
                AgvnRenpyFiles.unpack(zip, dir, AgvnParts.RENPY86.sha256);
            }
        }
        String start = AgvnRenpyFiles.version(ctx, 8);
        if (!AgvnRenpyFiles.marked(dir, START_STAMP, start)) {
            try (InputStream zip = ctx.getAssets().open(AgvnRenpyFiles.zip(8))) {
                startFiles(zip, dir, start);
            }
        }
        AgvnParts.unpacked(ctx, AgvnParts.RENPY86);
        return dir;
    }

    /** Puts the start files of {@code zip}, the APK's Ren'Py 8 of {@code version}, into {@code dir}. */
    static void startFiles(InputStream zip, File dir, String version) throws IOException {
        try (ZipInputStream in = new ZipInputStream(new BufferedInputStream(zip))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                if (isStart(e.getName())) Files.copy(in, new File(dir, e.getName()).toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        if (!new File(dir, "main.py").isFile()) throw new IOException("no start files in the app's Ren'Py");
        AgvnRenpyFiles.mark(dir, START_STAMP, version);
    }

    /** The app's own files at the top of the engine; renpy.py, beside them, is each Ren'Py's own. */
    static boolean isStart(String name) {
        return name.equals("main.py") || name.startsWith("agvn_") && name.endsWith(".py") && name.indexOf('/') < 0;
    }
}
