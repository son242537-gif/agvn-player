/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Properties;

/**
 * Each "Chạy nhẹ" game's own logs of its last runs, in AGVN-Player/logs/&lt;game&gt;/&lt;start&gt;/ beside a Windows
 * game's sessions ({@link AgvnSessionLog}): how the run went ({@link #text}) and the runner's last lines in Android's
 * log. {@link AgvnLightSession} keeps only the run now and the one before, of all such games together, so once the
 * player had opened another game, or this one again, the log they sent had nothing of the run that went wrong.
 */
final class AgvnLightLog {
    private static final String TAG = "AGVN";
    /** Not "logcat.txt": that is the whole app's, as it stands when the log is sent ({@link AgvnLiveLogs}). */
    static final String LOGCAT = "logcat-lan-choi.txt";
    static final int LOGCAT_BYTES = 128 << 10;
    /** The error a runner keeps itself, in a folder named by when it came (AgvnRgssFailure, AgvnEasyRpgFiles). */
    static final String RUNNER_ERROR = "loi-game.txt";

    private AgvnLightLog() {}

    /**
     * Keeps run {@code p}, which is over, in the folder {@code logs}, with the newest ones of its game
     * ({@link AgvnLogFolders#prune}). {@code error}: what the game's own error file says, or null. Returns the run's
     * folder, or null when it could not be kept.
     */
    static File keep(File logs, Properties p, String error) {
        long start = start(p);
        String name = p.getProperty(AgvnLightSession.NAME, "");
        if (start <= 0 || name.isEmpty()) return null;
        File game = new File(logs, AgvnLogFolders.safeName(name));
        File dir = folder(game, new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date(start)));
        if (!dir.isDirectory() && !dir.mkdirs()) return null;
        if (!new File(dir, AgvnSessionLog.SUMMARY).isFile()) add(dir, text(p, error));
        byte[] said = logcat(p.getProperty(AgvnLightSession.PID), start);
        if (said.length > 0) add(new File(dir, LOGCAT), said);
        AgvnLogFolders.prune(game);
        return dir;
    }

    /** The folder of the run that began at {@code stamp}: the one its runner made since for its error, else a new one. */
    private static File folder(File game, String stamp) {
        File[] own = game.listFiles(f -> f.getName().compareTo(stamp) >= 0 && new File(f, RUNNER_ERROR).isFile());
        return own != null && own.length > 0 ? own[0] : new File(game, stamp);
    }

    /** The run as "key=value" lines; "end=" only when it ended as it should: Android's word comes later ({@link #add}). */
    static String text(Properties p, String error) {
        StringBuilder s = new StringBuilder("runner=")
                .append(AgvnLightDoctor.runnerName(p.getProperty(AgvnLightSession.RUNNER, "")))
                .append("\ngame=").append(p.getProperty(AgvnLightSession.GAME_DIR, ""))
                .append("\nprocess=").append(p.getProperty(AgvnLightSession.PROCESS, ""))
                .append("\nstarted=").append("1".equals(p.getProperty(AgvnLightSession.STARTED))).append('\n');
        if ("1".equals(p.getProperty(AgvnLightSession.ENDED))) s.append("end=người chơi thoát, hoặc game tự đóng\n");
        String said = error != null ? error : p.getProperty(AgvnLightSession.ERROR, "");
        if (!said.isEmpty()) s.append("error=").append(said.trim().replaceAll("\\s*\\R\\s*", " / ")).append('\n');
        for (String key : new String[]{AgvnLightSession.PAGE_CRASH, AgvnLightSession.STAND_IN, AgvnLightSession.MISSING,
                AgvnLightSession.PAGE}) {
            if (p.containsKey(key)) s.append(key).append('=').append(p.getProperty(key)).append('\n');
        }
        return s.toString();
    }

    /** More {@code lines} for the summary of the run in {@code dir}. */
    static void add(File dir, String lines) {
        add(new File(dir, AgvnSessionLog.SUMMARY), lines.getBytes(StandardCharsets.UTF_8));
    }

    private static void add(File file, byte[] data) {
        try {
            Files.write(file.toPath(), data, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "light game's log not written: " + file, e);
        }
    }

    private static long start(Properties p) {
        try {
            return Long.parseLong(p.getProperty(AgvnLightSession.START, "0").trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * The last lines process {@code pid} wrote since {@code start}: they stay in Android's log a while after it is gone.
     * An HTML game plays in the app's own process, whose lines from before the game are not about it. Empty when there
     * are none.
     */
    private static byte[] logcat(String pid, long start) {
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        Process process = null;
        try {
            process = new ProcessBuilder("logcat", "-d", "-v", "threadtime", "--pid=" + pid, "-T",
                    new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.ROOT).format(new Date(start))).start();
            byte[] buf = new byte[64 * 1024];
            try (InputStream in = process.getInputStream()) {
                for (int n; (n = in.read(buf)) > 0; ) {
                    all.write(buf, 0, n);
                    if (all.size() > 8 * LOGCAT_BYTES) keepTail(all);
                }
            }
            keepTail(all);
        } catch (IOException e) {
            Log.w(TAG, "light game's logcat not read", e);
        } finally {
            if (process != null) process.destroy();
        }
        return all.toByteArray();
    }

    /** Leaves the last {@link #LOGCAT_BYTES} of {@code all}, from the start of a line. */
    static void keepTail(ByteArrayOutputStream all) {
        byte[] b = all.toByteArray();
        int from = b.length - LOGCAT_BYTES;
        if (from <= 0) return;
        while (from < b.length && b[from - 1] != '\n') from++;
        all.reset();
        all.write(b, from, b.length - from);
    }
}
