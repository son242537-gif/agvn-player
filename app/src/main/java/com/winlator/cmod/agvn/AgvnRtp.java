/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The run-time packages (RTP) of RPG Maker XP, VX and VX Ace, which a game made with them may lean on for its
 * pictures and music. The maker gives them away to play such games and forbids anyone else to pass them on, so the
 * app holds none: when a game on "Chạy nhẹ" stops for a file of an RTP the phone lacks, the player may have the app
 * download that RTP from the maker's own site (maintainer's decision, 01/12/2026, C4), after reading and accepting
 * the maker's license ({@link AgvnRtpDialog}). The app downloads the one file its recipe names, checks its size and
 * SHA-256, and unpacks it into AGVN-Player/RTP/&lt;name&gt; ({@link AgvnRtpUnpack}), where the games look
 * ({@link AgvnRgssGame#findRtp}). Only the three default RTPs are known; a game that names another gets the old
 * advice.
 */
final class AgvnRtp {
    /** The download is whole and right, and its files did not get to the phone's storage. */
    static final class NotUnpacked extends IOException {
        NotUnpacked(IOException cause) {
            super("not unpacked: " + cause.getMessage(), cause);
        }
    }

    private static final String TAG = "AGVN";
    private static final String ASSETS = "agvn/rtp/", FOLDER = "agvn-rtp";

    private AgvnRtp() {}

    /** The recipe id for the RTP {@code name} of RGSS {@code rgss} (1 XP, 2 VX, 3 VX Ace); null for any other. */
    static String idFor(int rgss, String name) {
        String n = name == null ? "" : name.trim();
        if (rgss == 1 && n.equalsIgnoreCase("Standard")) return "xp";
        if (rgss == 2 && n.equalsIgnoreCase("RPGVX")) return "vx";
        if (rgss == 3 && n.equalsIgnoreCase("RPGVXAce")) return "ace";
        return null;
    }

    /** The recipe of the official RTP a game misses, or null when the app knows none for it. */
    static AgvnRtpRecipe forMissing(Context ctx, int rgss, String name) {
        return recipe(ctx, idFor(rgss, name));
    }

    /** The app's recipe {@code id} ("xp", "vx", "ace", "2000", "2003"); null when there is none or it does not read. */
    static AgvnRtpRecipe recipe(Context ctx, String id) {
        if (id == null) return null;
        try {
            return AgvnRtpRecipe.parse(FileUtils.readString(ctx, ASSETS + id + ".txt"));
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "RTP recipe " + id + " not read", e);
            return null;
        }
    }

    /** The maker's license for the RTP, as its site has it; empty when the app has no text. */
    static String license(Context ctx, AgvnRtpRecipe r) {
        String text = FileUtils.readString(ctx, ASSETS + r.id + "-license.txt");
        return text != null ? text : "";
    }

    /** Where the download is kept until it is unpacked; a download cut short goes on from its part file. */
    static File download(Context ctx, AgvnRtpRecipe r) {
        return new File(new File(ctx.getFilesDir(), FOLDER), r.file);
    }

    /** What is still to download of {@code r}, from what an earlier try left. */
    static long toFetch(Context ctx, AgvnRtpRecipe r) {
        File whole = download(ctx, r);
        return whole.length() == r.size ? 0 : Math.max(0, r.size - new File(whole.getPath() + ".part").length());
    }

    /**
     * Off the main thread: downloads the RTP's installer from {@code url} into {@code whole} (going on from its part
     * file), checks it, unpacks it into {@code target} and deletes the download. Throws
     * {@link AgvnPartFetch.Stopped} when cancelled, {@link AgvnPartFetch.Refused} for the site's no (status 0: the
     * bytes are not the file the recipe knows), {@link NotUnpacked} when the files did not get to the storage (the
     * download stays for the next try), another IOException when the network or the app's storage failed.
     */
    static void install(String url, AgvnRtpRecipe r, File whole, File target, AgvnPartFetch.Progress downloaded,
            AgvnRtpUnpack.Progress unpacked, AtomicBoolean cancel) throws IOException {
        File half = new File(whole.getPath() + ".part"), folder = whole.getParentFile();
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("no folder for the part");
        if (!AgvnPartFetch.verify(whole, r.size, r.sha256, cancel)) {
            if (whole.exists() && !whole.delete()) throw new IOException("the part cannot be replaced");
            AgvnPartFetch.download(url, r.size, half, downloaded, cancel);
            if (!AgvnPartFetch.verify(half, r.size, r.sha256, cancel)) {
                half.delete();
                throw new AgvnPartFetch.Refused(0);
            }
            if (!half.renameTo(whole)) throw new IOException("the part could not be renamed");
        }
        try {
            File parent = target.getParentFile();
            if (!parent.isDirectory() && !parent.mkdirs()) throw new IOException("cannot create " + parent);
            AgvnRtpUnpack.unpack(whole, r, target, unpacked, cancel);
        } catch (AgvnPartFetch.Stopped e) {
            throw e;
        } catch (IOException e) {
            throw new NotUnpacked(e);
        }
        if (!whole.delete()) whole.deleteOnExit();
        noMedia(target.getParentFile());
    }

    /** The RTPs' pictures and tunes are no photos or songs of the player's: gallery and music apps pass them by. */
    private static void noMedia(File folder) {
        try {
            File mark = new File(folder, AgvnUnpack.NOMEDIA);
            if (!mark.exists() && !mark.createNewFile()) Log.w(TAG, mark + " not written");
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "no " + AgvnUnpack.NOMEDIA + " in " + folder, e); // the RTP is in place all the same
        }
    }
}
