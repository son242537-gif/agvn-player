/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * The RTP of RPG Maker 2000 or 2003 for a game on EasyRPG Player ({@link AgvnEasyRpgGame}). Whether a game wants it
 * is read from the game itself, as RPG_RT.exe decides it on Windows: a game that is not a "full package"
 * (FullPackageFlag=1 in RPG_RT.ini) asks for the RTP, and its database says which of the two. When the phone has
 * none, the library offers, before the game starts, to download it from its maker's site ({@link AgvnRtpDialog}:
 * license first, then the download). EasyRPG Player runs a game without its RTP, with pictures or music missing.
 * <p>A game that has run on EasyRPG Player before is offered it only when the log of its last run names a file the
 * RTP has: a game that brings what it uses is never asked. A game that has not run yet is asked unless its own
 * folders hold most of the RTP's files. Turned down, or the download did not bring the RTP: the offer comes back
 * once, when the last run missed such a file; after that, never.
 */
final class AgvnEasyRpgRtp {
    private static final String TAG = "AGVN";
    /** Shortcut extra: "1" the offer was turned down or did not bring the RTP once, "2" twice. */
    static final String EXTRA_DECLINED = "agvnEasyRpgNoRtp";
    /**
     * EasyRPG Player's log line for a file it finds neither in the game nor in an RTP (filefinder.cpp). Every run
     * writes one for "Font/Font", which no RTP has: the line alone says nothing of the RTP.
     */
    static final String NOT_FOUND = "Cannot find: ";
    /** What follows in its warning for a file of the RTP's own list, when the phone has no RTP (filefinder_rtp.cpp). */
    static final String RTP_MISSED = ". Install RTP ";
    static final String INI = "RPG_RT.ini";
    /** A game folder that holds this share of the RTP's files brings its own RTP, whatever its ini says. */
    static final int OWN_PERCENT = 80;
    /** As much of a log as is read. */
    static final int LOG_LIMIT = 2 << 20;

    private AgvnEasyRpgRtp() {}

    /** Pure: true when the game is not a "full package": on Windows, RPG_RT.exe would ask for the RTP. */
    static boolean asksForRtp(File gameDir) {
        File ini = AgvnRgssGame.child(gameDir, INI);
        if (ini == null || ini.length() > (1 << 20)) return false; // no ini: nothing says the game wants an RTP
        try {
            String text = new String(Files.readAllBytes(ini.toPath()), StandardCharsets.ISO_8859_1);
            for (String line : text.split("\r?\n")) {
                String[] pair = line.split("=", 2);
                boolean flag = pair.length == 2 && pair[0].trim().equalsIgnoreCase("FullPackageFlag");
                if (flag && pair[1].trim().equals("1")) return false;
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Pure: of the RTP's files, the percent the game's own folders hold (under any letter case and file type). */
    static int own(File gameDir, AgvnRtpRecipe r) {
        Set<String> folders = new HashSet<>(), have = new HashSet<>();
        for (AgvnRtpRecipe.Item item : r.items) {
            folders.add(item.path.substring(0, Math.max(0, item.path.indexOf('/'))));
        }
        for (String folder : folders) {
            File dir = folder.isEmpty() ? gameDir : AgvnRgssGame.child(gameDir, folder);
            String[] names = dir != null ? dir.list() : null;
            if (names != null) for (String n : names) have.add(key(folder + "/" + n));
        }
        int found = 0;
        for (AgvnRtpRecipe.Item item : r.items) if (have.contains(key(item.path))) found++;
        return r.items.isEmpty() ? 0 : found * 100 / r.items.size();
    }

    /** A file's folder and name without its type: games keep the same picture as .png, .bmp or .xyz. */
    private static String key(String path) {
        int dot = path.lastIndexOf('.');
        return (dot > path.lastIndexOf('/') ? path.substring(0, dot) : path).toLowerCase(Locale.ROOT);
    }

    /** Pure: "2000" or "2003", the RTP the game asks for and {@code rtpRoot} (AGVN-Player/RTP) lacks; else null. */
    static String wanted(File gameDir, File rtpRoot) {
        if (gameDir == null || !asksForRtp(gameDir)) return null;
        int maker = AgvnEasyRpgDatabase.maker(gameDir);
        if (maker == 0) return null;
        String[] there = new File(rtpRoot, String.valueOf(maker)).list();
        return there == null || there.length == 0 ? String.valueOf(maker) : null;
    }

    /** Pure: true when {@code log}, of the game's last run on EasyRPG Player, names a file the RTP {@code r} has. */
    static boolean missed(File log, AgvnRtpRecipe r) {
        if (log == null || !log.isFile()) return false;
        Set<String> rtp = new HashSet<>();
        for (AgvnRtpRecipe.Item item : r.items) rtp.add(key(item.path));
        byte[] head = new byte[(int) Math.min(log.length(), LOG_LIMIT)];
        try (DataInputStream in = new DataInputStream(new FileInputStream(log))) {
            in.readFully(head);
        } catch (IOException e) {
            return false;
        }
        for (String line : new String(head, StandardCharsets.ISO_8859_1).split("\n")) {
            int at = line.indexOf(NOT_FOUND);
            if (at < 0) continue;
            String what = line.substring(at + NOT_FOUND.length());
            if (what.contains(RTP_MISSED)) return true; // EasyRPG Player's own word that it is a file of the RTP
            // a sound or a tune gets no such warning: "Music/Field1", or "Music/Field1 [3x]" when asked for again
            what = what.replaceFirst(" \\[\\d+x]\\s*$", "").trim().toLowerCase(Locale.ROOT);
            if (rtp.contains(what)) return true;
        }
        return false;
    }

    /**
     * Pure: whether a game that asks for the RTP {@code r}, which the phone lacks, is offered it now. {@code log}
     * is of its last run on EasyRPG Player; no such file means it has not run there yet.
     */
    static boolean offers(File gameDir, AgvnRtpRecipe r, String declined, File log) {
        if ("2".equals(declined)) return false;
        boolean ran = log != null && log.isFile();
        if (ran || "1".equals(declined)) return missed(log, r); // only what the last run shows
        return own(gameDir, r) < OWN_PERCENT;
    }

    /**
     * Before a library start (PreLaunchCheck): the offer, for a game on EasyRPG Player that wants an RTP. What this
     * start runs it on is {@code runner} ({@link AgvnLightRecheck#runner(Shortcut)}): an older game that moves to
     * EasyRPG Player now is asked now, as a new one is. It does not find an RTP installed in Wine's C: there.
     */
    static void prepare(Activity a, Shortcut s, String runner, Runnable next) {
        String declined = s.getExtra(EXTRA_DECLINED);
        boolean ours = AgvnHtmlGame.RUNNER_EASYRPG.equals(runner) && !"2".equals(declined);
        String dir = ours ? s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR) : null;
        File gameDir = dir == null || dir.isEmpty() ? null : new File(dir);
        File root = new File(SettingsFragment.DEFAULT_WINLATOR_PATH, AgvnRgssConfig.RTP_FOLDER);
        String id = gameDir != null ? wanted(gameDir, root) : null;
        AgvnRtpRecipe r = id != null ? AgvnRtp.recipe(a, id) : null;
        if (r == null || !offers(gameDir, r, declined, AgvnEasyRpgFiles.playerLog(gameDir))) {
            next.run();
            return;
        }
        Log.i(TAG, s.name + " asks for the RTP " + id + ", which the phone lacks");
        // turned down, or the download did not bring the RTP (no network, no room, "Hủy"): the game starts, and the
        // offer comes back once more at most
        Runnable no = () -> {
            s.putExtra(EXTRA_DECLINED, "1".equals(declined) ? "2" : "1");
            s.saveData();
            next.run();
        };
        new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(a.getString(R.string.agvn_rtp_title, r.name))
                .setMessage(a.getString(R.string.agvn_easyrpg_rtp_ask, r.name))
                .setCancelable(false)
                .setPositiveButton(AgvnRtpDialog.button(a, r),
                        (d, w) -> AgvnRtpDialog.offer(a, r, new File(root, r.name), next, no))
                .setNegativeButton(R.string.agvn_easyrpg_rtp_skip, (d, w) -> no.run())
                .show();
    }
}
