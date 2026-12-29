/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Why a KiriKiri game on "Chạy nhẹ" stopped. A game's error comes as a box of the engine's, and with its OK the engine
 * ends as if the player had quit ({@link #isError}); what led to it is in a file of the engine's own ({@link #file}).
 */
final class AgvnKrkr2Log {
    static final String NAME = "krkr.console.log", COPY = "krkr.console.txt", FOLDER = "krkr2";
    /** Where the engine may keep it: with the saves, as KiriKiri does on a PC, or beside what the game starts from. */
    private static final String[] PLACES = {"savedata/", "data/savedata/", "", "data/"};
    static final int MAX_BYTES = 512 * 1024;

    private AgvnKrkr2Log() {}

    /**
     * True for the box of an error that ends the game: its title is the version the engine was told ({@code version}) and
     * more, its one button OK. A box of the game's own has the game's title; one with a choice lets it go on.
     */
    static boolean isError(String title, String[] buttons, String version) {
        return title != null && version != null && !version.isEmpty() && title.startsWith(version + " ")
                && buttons != null && buttons.length == 1;
    }

    /** The engine's log of the game in {@code gameDir}, the newest when several places have one; null for none. */
    static File file(File gameDir) {
        File found = null;
        for (String place : PLACES) {
            File f = new File(gameDir, place + NAME);
            if (f.isFile() && (found == null || f.lastModified() > found.lastModified())) found = f;
        }
        return found;
    }

    /** The last part of {@code log}, which the engine writes in UTF-16, as text; "" when it cannot be read. */
    static String text(File log) {
        try (RandomAccessFile in = new RandomAccessFile(log, "r")) {
            long from = Math.max(0, in.length() - MAX_BYTES);
            byte[] data = new byte[(int) (in.length() - from)];
            in.seek(from);
            in.readFully(data);
            in.seek(0);
            boolean wide = in.length() >= 2 && in.read() == 0xFF && in.read() == 0xFE;
            int skip = wide ? (int) (from % 2) : 0;
            String text = new String(data, skip, data.length - skip, wide ? StandardCharsets.UTF_16LE : StandardCharsets.UTF_8);
            return text.startsWith("\uFEFF") ? text.substring(1) : text;
        } catch (IOException | RuntimeException e) {
            return "";
        }
    }

    /** The log of the game in {@code gameDir} into {@code dir}, made when there is one, written since {@code sinceMs}. */
    static void copy(File gameDir, File dir, long sinceMs) {
        File log = file(gameDir);
        if (log == null || sinceMs > 0 && log.lastModified() < sinceMs - AgvnEngineLogs.OLD_SLACK_MS) return;
        String text = text(log);
        if (!text.isEmpty() && (dir.isDirectory() || dir.mkdirs())) FileUtils.writeString(new File(dir, COPY), text);
    }

    /** Keeps the error where "Gửi nhật ký" of the game finds it, as {@link AgvnEasyRpgFiles#saveLog} does. */
    static void save(String gameName, String error, File gameDir, long sinceMs) {
        File dir = new File(new File(AgvnSessionLog.root(), AgvnLogFolders.safeName(gameName)),
                new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date()));
        if (gameDir == null || !dir.mkdirs()) {
            Log.w("AGVN", "KiriKiri error not kept: " + dir);
            return;
        }
        FileUtils.writeString(new File(dir, AgvnSessionLog.SUMMARY),
                "runner=" + AgvnLightDoctor.runnerName(AgvnHtmlGame.RUNNER_KRKR2) + "\ngame=" + gameDir + "\nend=error\n");
        FileUtils.writeString(new File(dir, AgvnLightLog.RUNNER_ERROR), error);
        copy(gameDir, dir, sinceMs);
    }
}
