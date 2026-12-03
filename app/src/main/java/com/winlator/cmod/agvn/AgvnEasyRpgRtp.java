/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;

import java.io.BufferedInputStream;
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
 * none and the game's own folders do not hold the RTP's files either, the library offers, before the game starts,
 * to download it from its maker's site ({@link AgvnRtpDialog}: license first, then the download). EasyRPG Player
 * runs a game without its RTP, with pictures or music missing. Said no to, the offer comes back once, when the
 * game's own log of a later run names files it could not find; said no to again, never.
 */
final class AgvnEasyRpgRtp {
    private static final String TAG = "AGVN";
    /** Shortcut extra: "1" the player chose to play this game without the RTP, "2" chose so twice. */
    static final String EXTRA_DECLINED = "agvnEasyRpgNoRtp";
    /** What EasyRPG Player writes to its log for each file it looks for and does not find. */
    static final String NOT_FOUND = "Cannot find: ";
    static final String INI = "RPG_RT.ini";
    /** A game folder that holds this share of the RTP's files brings its own RTP, whatever its ini says. */
    static final int OWN_PERCENT = 80;
    private static final int SYSTEM = 0x16, LDB_ID = 0x0A, SYSTEM_LIMIT = 1 << 20;

    private AgvnEasyRpgRtp() {}

    /** Pure: 2000 or 2003, the RPG Maker of the game's database (RPG_RT.ldb); 0 when it cannot be read. */
    static int maker(File gameDir) {
        File ldb = AgvnRgssGame.child(gameDir, AgvnEasyRpgGame.DATABASE);
        if (ldb == null) return 0;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(ldb), 1 << 16))) {
            byte[] name = new byte[(int) Math.min(64, ber(in))];
            in.readFully(name);
            if (!"LcfDataBase".equals(new String(name, StandardCharsets.US_ASCII))) return 0;
            for (long id = ber(in); id != 0; id = ber(in)) { // chunks: a number, a length, the content
                long length = ber(in);
                if (id != SYSTEM) {
                    for (long left = length; left > 0; ) {
                        long n = in.skip(left);
                        if (n <= 0) return 0;
                        left -= n;
                    }
                    continue;
                }
                if (length > SYSTEM_LIMIT) return 0;
                byte[] system = new byte[(int) length];
                in.readFully(system);
                return system(system);
            }
            return 2000;
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    /** The database's "system" part: RPG Maker 2003 writes 2003 into one of its fields, RPG Maker 2000 has none. */
    private static int system(byte[] system) {
        DataInputStream fields = new DataInputStream(new java.io.ByteArrayInputStream(system));
        try {
            for (long field = ber(fields); field != 0; field = ber(fields)) {
                long size = ber(fields);
                if (field == LDB_ID) return ber(fields) == 2003 ? 2003 : 2000;
                if (fields.skip(size) != size) break;
            }
        } catch (IOException end) {
            return 2000; // the part ends without its closing zero
        }
        return 2000;
    }

    /** A number as RPG Maker 2000 writes them: seven bits a byte, the top bit set on all but the last. */
    private static long ber(DataInputStream in) throws IOException {
        long value = 0;
        for (int i = 0; i < 9; i++) {
            int b = in.readUnsignedByte();
            value = value << 7 | (b & 0x7f);
            if ((b & 0x80) == 0) return value;
        }
        throw new IOException("not a number");
    }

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
        int maker = maker(gameDir);
        if (maker == 0) return null;
        String[] there = new File(rtpRoot, String.valueOf(maker)).list();
        return there == null || there.length == 0 ? String.valueOf(maker) : null;
    }

    /** Pure: true when the game's log of its last run on EasyRPG Player names a file it could not find. */
    static boolean missedFiles(File log) {
        if (log == null || !log.isFile() || log.length() > (8 << 20)) return false;
        try {
            return new String(Files.readAllBytes(log.toPath()), StandardCharsets.ISO_8859_1).contains(NOT_FOUND);
        } catch (IOException e) {
            return false;
        }
    }

    /** Pure: whether a game is offered its RTP, by what the player said before ({@code declined}) and its last run. */
    static boolean asks(String declined, boolean missedFiles) {
        return !"2".equals(declined) && (!"1".equals(declined) || missedFiles);
    }

    /** Before a library start (PreLaunchCheck): the offer, for a game on EasyRPG Player that wants an RTP. */
    static void prepare(Activity a, Shortcut s, Runnable next) {
        String declined = s.getExtra(EXTRA_DECLINED);
        boolean ours = AgvnHtmlGame.RUNNER_EASYRPG.equals(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER))
                && !"2".equals(declined);
        String dir = ours ? s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR) : null;
        File gameDir = dir == null || dir.isEmpty() ? null : new File(dir);
        File root = new File(SettingsFragment.DEFAULT_WINLATOR_PATH, AgvnRgssConfig.RTP_FOLDER);
        boolean asks = gameDir != null && asks(declined, missedFiles(AgvnEasyRpgFiles.playerLog(gameDir)));
        String id = asks ? wanted(gameDir, root) : null;
        AgvnRtpRecipe r = id != null ? AgvnRtp.recipe(a, id) : null;
        int own = r != null ? own(gameDir, r) : 0;
        if (r == null || own >= OWN_PERCENT) {
            next.run();
            return;
        }
        Log.i(TAG, s.name + " asks for the RTP " + id + ", which the phone lacks (its own folders hold " + own + "%)");
        new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(a.getString(R.string.agvn_rtp_title, r.name))
                .setMessage(a.getString(R.string.agvn_easyrpg_rtp_ask, r.name))
                .setCancelable(false)
                // done or given up (no network, "Hủy"): the game starts; the offer comes back while the RTP is missing
                .setPositiveButton(AgvnRtpDialog.button(a, r),
                        (d, w) -> AgvnRtpDialog.offer(a, r, new File(root, r.name), next, next))
                .setNegativeButton(R.string.agvn_easyrpg_rtp_skip, (d, w) -> {
                    s.putExtra(EXTRA_DECLINED, "1".equals(declined) ? "2" : "1");
                    s.saveData();
                    next.run();
                })
                .show();
    }
}
