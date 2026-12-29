/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.text.format.Formatter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.List;

/**
 * "Chuyển sang thẻ nhớ, bộ nhớ máy" on a game's page: its folder goes to the AGVN folder of the other storage
 * ({@link AgvnFileMove}, which copies, checks, deletes, and tells the library). Only the folder the game was added
 * from, and only when it holds nothing else as far as the app can tell. The saves in the environment stay.
 */
public final class AgvnCardMove {
    /** Why a game stays where it is. */
    enum Not { NONE, UNKNOWN, SHARED }

    /** A tap is being looked at: a big game takes a while. */
    private static volatile boolean looking;

    private AgvnCardMove() {}

    /** Is there a card to move to or from? Slow: off the main thread. */
    public static boolean hasCard() {
        return AgvnMemoryCard.find() != null;
    }

    /** {@code screen}: the library's activity, whose page shows {@code game}. */
    public static void start(Context screen, Shortcut game) {
        if (!(screen instanceof MainActivity)) return;
        MainActivity a = (MainActivity) screen;
        if (AgvnGameImporter.storageBlocked()) { // the permission question first
            AgvnImportDialog.show(a);
            return;
        }
        if (looking) return;
        looking = true;
        Toast.makeText(a, R.string.agvn_ui_app_env_calculating_size, Toast.LENGTH_SHORT).show();
        String path = AgvnShortcutReload.of(game).getExtra(AgvnGameImporter.EXTRA_GAME_DIR); // a program's own folder may be a part of the game
        new Thread(() -> {
            try {
                look(a, game.name, path.isEmpty() ? null : new File(path));
            } finally {
                looking = false;
            }
        }, "AgvnCardMove").start();
    }

    private static void look(MainActivity a, String title, File dir) {
        AgvnMemoryCard card = AgvnMemoryCard.find();
        Not not = check(dir, AgvnGameImporter.storageVolumes());
        if (card == null || not != Not.NONE) {
            say(a, title, a.getString(card == null ? R.string.agvn_nc_nen_place_no_card
                    : not == Not.SHARED ? R.string.agvn_nc_nen_place_shared : R.string.agvn_nc_nen_place_unknown));
            return;
        }
        long[] size = new long[2];
        measure(dir, size);
        boolean back = card.holds(dir);
        File root = back ? AgvnGameImporter.getGamesRoot() : card.games();
        long lacks = size[0] + AgvnUnpack.SPARE_BYTES - (back ? root.getParentFile().getUsableSpace() : card.free);
        AgvnMemoryCard.Fit fit = !card.writable() ? AgvnMemoryCard.Fit.OLD_ANDROID // the way back deletes from the card
                : back ? AgvnMemoryCard.Fit.YES : card.fit(size[0], size[1]);
        if (fit == AgvnMemoryCard.Fit.OLD_ANDROID || fit == AgvnMemoryCard.Fit.BIG_FILE) say(a, title, AgvnUnpackRoom.why(a, fit));
        else if (lacks > 0) say(a, title, a.getString(R.string.agvn_nc_nen_place_no_room, Formatter.formatShortFileSize(a, lacks)));
        else a.runOnUiThread(() -> {
            if (a.isFinishing() || a.isDestroyed()) return;
            new AlertDialog.Builder(a)
                    .setTitle(title)
                    .setMessage(a.getString(back ? R.string.agvn_nc_nen_place_to_phone : R.string.agvn_nc_nen_place_to_card,
                            Formatter.formatShortFileSize(a, size[0])))
                    .setPositiveButton(R.string.agvn_nc_nen_place_yes, (d, w) -> new Thread(() -> {
                        root.mkdirs();
                        File to = AgvnArchiveNames.freeFolder(root, dir.getName());
                        a.runOnUiThread(() -> AgvnFileMove.paste(a, dir, to, true, all -> {}));
                    }, "AgvnCardMove").start())
                    .setNegativeButton(R.string.agvn_cancel, null)
                    .show();
        });
    }

    /** May {@code dir} be moved: a folder on one of {@code volumes} that is the game's alone? */
    static Not check(File dir, List<File> volumes) {
        if (dir == null || !dir.isDirectory() || AgvnFilePaste.isLink(dir)) return Not.UNKNOWN;
        String path = AgvnGameScanner.canonical(dir), inside = null;
        for (File volume : volumes) {
            String root = AgvnGameScanner.canonical(volume);
            if (path.equals(root)) return Not.SHARED;
            if (path.startsWith(root + File.separator)) inside = path.substring(root.length() + 1);
        }
        if (inside == null) return Not.UNKNOWN; // in drive C: a part of the environment
        return AgvnNoMedia.shared(dir) || !AgvnNoMedia.own(inside.replace(File.separatorChar, '/')) ? Not.SHARED : Not.NONE;
    }

    /** {@code size}: all bytes in {@code file}, and those of the biggest file. */
    static void measure(File file, long[] size) {
        if (AgvnFilePaste.isLink(file)) return;
        File[] children = file.listFiles();
        if (children != null) for (File child : children) measure(child, size);
        if (children != null || !file.isFile()) return;
        size[0] += file.length();
        size[1] = Math.max(size[1], file.length());
    }

    private static void say(MainActivity a, String title, String text) {
        a.runOnUiThread(() -> {
            if (a.isFinishing() || a.isDestroyed()) return;
            new AlertDialog.Builder(a).setTitle(title).setMessage(text).setPositiveButton(R.string.agvn_close, null).show();
        });
    }
}
