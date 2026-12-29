/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * What "Gửi nhật ký" adds so the player need not quit a game first: each session still running as it is now
 * ({@link AgvnSessionLog#snapshot}), the app's own logcat, where the "Chạy nhẹ" engines write (mkxp-z, SDL, Ren'Py,
 * the HTML games' messages), the phone's facts ({@link AgvnDeviceReport}), the "Chạy nhẹ" Ren'Py logs
 * (AGVN-Player/renpy/&lt;game&gt;) and Godot's log (AGVN-Player/godot/&lt;game&gt;). Off the UI thread.
 */
final class AgvnLiveLogs {
    private static final String TAG = "AGVN";
    static final String APP = "app", RENPY = "renpy", GODOT = "godot", GAME = "game", LOGCAT = "logcat.txt", DEVICE = "thiet-bi.txt",
            LIGHT = "chay-nhe.txt", LIGHT_LAST = "chay-nhe-lan-truoc.txt";
    private static final int LOGCAT_LINES = 20000;
    private static final long LOGCAT_MAX_BYTES = 4L << 20;

    private AgvnLiveLogs() {}

    /**
     * Fills {@code into}: "&lt;session&gt;/" for each running session, "app/logcat.txt", "app/thiet-bi.txt" (the game's
     * name first: the zip's own name has none, {@link AgvnLogShare#name}), the last
     * "Chạy nhẹ" game as {@link AgvnLightSession} keeps it ("app/chay-nhe.txt": its error, the pictures shown empty,
     * an HTML page's first messages and the files it did not find, which a busy logcat loses and a HONOR phone sends
     * encrypted), the last run of {@code gameName} that has ended ("app/chay-nhe-lan-truoc.txt"), the RPG Maker files
     * of {@code gameDir} mkxp-z found under another spelling or did not find ("app/tim-tep.txt"), "renpy/" and
     * "godot/" for {@code gameDir}, and "game/": the logs the game writes beside its files or in logs/
     * ({@link AgvnGameDirLogs}) since that last run began. Lona RPG's own error log was in no package (07/11/2026).
     */
    static void collect(Context context, File[] sessions, String gameName, File gameDir, File into) {
        if (sessions != null) {
            for (File session : sessions) {
                if (!new File(session, AgvnSessionLog.RUNNING).isFile()) continue;
                File out = new File(into, session.getName());
                if (out.mkdirs()) AgvnSessionLog.snapshot(context, session, out);
            }
        }
        File app = new File(into, APP);
        File last = AgvnLightSession.lastFile(context);
        boolean lastIsThis = gameName != null && gameName.equals(AgvnLightSession.nameIn(last));
        if (app.mkdirs()) {
            logcat(new File(app, LOGCAT));
            write(new File(app, DEVICE), (gameName != null ? "Game: " + gameName + "\n" : "") + AgvnDeviceReport.text(context));
            File light = new File(context.getFilesDir(), AgvnLightSession.FILE);
            // the last "Chạy nhẹ" session's notes only when it was this game's: a log sent for one game held another's
            if (light.isFile() && (gameName == null || gameName.equals(AgvnLightSession.nameIn(light))))
                copy(light, new File(app, LIGHT));
            if (lastIsThis) copy(last, new File(app, LIGHT_LAST));
            File rgssFiles = new File(new File(context.getFilesDir(), AgvnRgssFiles.RUN_DIR), AgvnRgssFiles.FILES_LOG);
            String files = gameDir != null ? AgvnRgssConfig.filesLogOf(FileUtils.readString(rgssFiles), gameDir) : null;
            if (files != null) write(new File(app, AgvnRgssFiles.FILES_LOG), files);
        }
        if (gameDir == null) return;
        File renpyLogs = AgvnRenpyGame.publicDir(AgvnSessionLog.root().getParentFile(), gameDir);
        List<File> files = new ArrayList<>();
        for (String name : new String[]{"log.txt", "traceback.txt", "errors.txt"}) files.add(new File(renpyLogs, name));
        File fault = new File(renpyLogs, "faulthandler.txt"); // main.py: the Python lines of a native crash, else empty
        if (fault.length() > 0) files.add(fault);
        File renpy = new File(into, RENPY);
        if (renpy.mkdirs()) AgvnEngineLogs.copy(files, renpy, 0);
        AgvnGodotLog.publish(context, gameDir); // a game still running, or one that crashed
        File godotLog = AgvnGodotLog.shared(gameDir);
        File godot = new File(into, GODOT);
        if (godotLog.isFile() && godot.mkdirs()) AgvnEngineLogs.copy(Collections.singletonList(godotLog), godot, 0);
        File easyRpgLog = AgvnEasyRpgFiles.playerLog(gameDir); // EasyRPG Player's own log of the last run
        File easyRpg = new File(into, AgvnEasyRpgFiles.RUN_DIR);
        if (easyRpgLog.isFile() && easyRpg.mkdirs())
            AgvnEngineLogs.copy(Collections.singletonList(easyRpgLog), easyRpg, 0);
        AgvnKrkr2Log.copy(gameDir, new File(into, AgvnKrkr2Log.FOLDER), 0); // a KiriKiri game's own log of its last error
        List<File> own = AgvnGameDirLogs.beside(gameDir);
        long since = lastIsThis ? startOf(last) : 0;
        File game = new File(into, GAME);
        if (!own.isEmpty() && game.mkdirs()) AgvnEngineLogs.copy(own, game, since);
    }

    /** When the "Chạy nhẹ" run {@code last} began (ms), 0 when it does not say. */
    private static long startOf(File last) {
        try {
            return Long.parseLong(AgvnPropsFile.load(last).getProperty(AgvnLightSession.START, "0").trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * The newest {@value #LOGCAT_LINES} lines of logcat. An app reads only its own processes' lines: the game screens,
     * the ":renpy" and ":rgss" engines and the app, nothing of other apps.
     */
    static void logcat(File out) {
        Process process = null;
        try {
            process = new ProcessBuilder("logcat", "-d", "-v", "threadtime", "-t", String.valueOf(LOGCAT_LINES))
                    .redirectErrorStream(true).start();
            try (InputStream in = process.getInputStream(); OutputStream o = new FileOutputStream(out)) {
                byte[] buf = new byte[64 * 1024];
                long written = 0;
                for (int n; (n = in.read(buf)) > 0; ) {
                    int keep = (int) Math.min(n, LOGCAT_MAX_BYTES - written);
                    if (keep > 0) o.write(buf, 0, keep);
                    written += keep;
                }
            }
            process.waitFor(10, TimeUnit.SECONDS);
        } catch (IOException e) {
            Log.w(TAG, "logcat not read", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (process != null) process.destroy();
        }
    }

    private static void copy(File from, File to) {
        try {
            Files.copy(from.toPath(), to.toPath());
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "not copied: " + from, e);
        }
    }

    private static void write(File f, String text) {
        try {
            Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "not written: " + f, e);
        }
    }

    /** Deletes {@code dir} and everything in it (the temporary folder of one "Gửi nhật ký"). */
    static void delete(File dir) {
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) delete(f);
        if (!dir.delete() && dir.exists()) Log.w(TAG, "not deleted: " + dir);
    }
}
