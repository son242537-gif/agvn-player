/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.text.format.Formatter;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.IntConsumer;

/**
 * Right after an archive is unpacked: is it a game the app can add? A game goes to the settings preview
 * ({@link AgvnUnpackFlow#unpacked}), and only then may the archive be deleted ({@link AgvnUnpackFlow#askDelete}). When
 * {@link AgvnGameScanner} finds none, the player is told what the archive held instead ({@link AgvnUnpackedKind}): the
 * Android version (an .apk, installed like any app, not added here), archives inside the archive (the one the player
 * agrees to or picks is unpacked too, with the same password tried first, and what lies beside it stays), the macOS or
 * Linux version, or nothing the app knows.
 */
final class AgvnUnpackCheck {
    private static final String TAG = "AGVN";
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    /** Archives in archives are followed this deep. */
    private static final int MAX_INNER = 2;

    private final MainActivity a;
    private final Runnable onImported;
    private final AgvnUnpackFlow.After after;
    /** Every file of the archive the player chose; not of those found inside it. */
    private List<File> original = Collections.emptyList();

    private AgvnUnpackCheck(MainActivity a, Runnable onImported, AgvnUnpackFlow.After after) {
        this.a = a;
        this.onImported = onImported;
        this.after = after;
    }

    static void start(MainActivity a, File archive, Runnable onImported, AgvnUnpackFlow.After after) {
        new AgvnUnpackCheck(a, onImported, after).step(archive, null, null, Collections.emptyMap(), 0);
    }

    /** {@code outer}: the folder {@code archive} was found in after that was unpacked itself, with {@code others} in it. */
    private void step(File archive, String password, File outer, Map<File, Long> others, int depth) {
        AgvnUnpackDialog.start(a, archive, password, (result, used) -> IO.execute(() -> {
            if (outer == null) original = result.archiveFiles;
            File dir = outer != null ? settle(outer, result.archiveFiles, result.dir, AgvnGameImporter.getGamesRoot()) : result.dir;
            List<AgvnImportEntry> games = Collections.emptyList();
            AgvnUnpackedKind kind = null;
            try {
                games = AgvnUnpackFlow.games(a, dir);
                if (games.isEmpty()) kind = AgvnUnpackedKind.withoutGame(dir);
            } catch (RuntimeException e) {
                Log.w(TAG, "unpacked folder not looked at", e);
            }
            List<AgvnImportEntry> found = games;
            AgvnUnpackedKind what = kind;
            a.runOnUiThread(() -> {
                Runnable then = () -> {
                    if (a.isFinishing() || a.isDestroyed()) return;
                    if (after != null) after.unpacked(found.size());
                    if (!found.isEmpty() || !tell(dir, what, used, outer, others, depth))
                        AgvnUnpackFlow.unpacked(a, dir, found, onImported);
                };
                if (found.isEmpty()) then.run();
                else AgvnUnpackFlow.askDelete(a, dir, original, then);
            });
        }));
    }

    /** Says what a folder without a game holds; false when there is nothing to say beyond "no game found". */
    private boolean tell(File dir, AgvnUnpackedKind what, String password, File outer, Map<File, Long> others, int depth) {
        String place = AgvnUnpackFlow.place(dir);
        AlertDialog.Builder dialog = new AlertDialog.Builder(a).setNegativeButton(R.string.agvn_close, null);
        switch (what != null ? what.kind : AgvnUnpackedKind.Kind.NOTHING) {
            case ANDROID:
                dialog.setTitle(R.string.agvn_unpacked_apk_title).setMessage(a.getString(R.string.agvn_unpacked_apk, place));
                // Android's own installer, which asks the player; only for the one .apk of the folder
                if (what.file != null) dialog.setPositiveButton(R.string.agvn_unpacked_apk_install, (d, w) -> {
                    try {
                        a.startActivity(AgvnUpdater.installIntent(a, what.file));
                    } catch (RuntimeException e) { // a place the app cannot share from (an SD card), no installer
                        Log.w(TAG, "installer not opened for " + what.file, e);
                    }
                });
                break;
            case OTHER_OS:
                dialog.setTitle(R.string.agvn_unpacked_other_os_title).setMessage(a.getString(R.string.agvn_unpacked_other_os, what.system, place));
                break;
            case INNER_ARCHIVE:
                if (depth < MAX_INNER) {
                    offer(dir, what.archives, password, depth + 1);
                    return true;
                } // too deep: as if nothing was there
            default:
                if (others.isEmpty()) return false;
                offer(outer, others, password, depth); // the player picked one without the game: it is in another
                return true;
        }
        if (!others.isEmpty()) dialog.setOnDismissListener(d -> offer(outer, others, password, depth));
        dialog.show();
        return true;
    }

    /** {@code archives} lie in {@code outer}, which has no game: the player agrees to unpack the one, or picks which. */
    private void offer(File outer, Map<File, Long> archives, String password, int depth) {
        File[] files = archives.keySet().toArray(new File[0]);
        IntConsumer unpack = which -> {
            Map<File, Long> others = new LinkedHashMap<>(archives);
            others.remove(files[which]);
            step(files[which], password, outer, others, depth);
        };
        AlertDialog.Builder dialog = new AlertDialog.Builder(a).setNegativeButton(R.string.agvn_close, null);
        if (files.length == 1) {
            dialog.setTitle(R.string.agvn_unpacked_inner_title)
                    .setMessage(a.getString(R.string.agvn_unpacked_inner, files[0].getName()))
                    .setPositiveButton(R.string.agvn_unpack_start, (d, w) -> unpack.accept(0));
        } else {
            String[] labels = new String[files.length];
            for (int i = 0; i < files.length; i++) // with its folder: "2. Việt hóa/VH.rar (12 MB)"
                labels[i] = files[i].getPath().substring(outer.getPath().length() + 1)
                        + " (" + Formatter.formatShortFileSize(a, archives.get(files[i])) + ")";
            dialog.setTitle(R.string.agvn_nc_inner_pick).setItems(labels, (d, which) -> unpack.accept(which));
        }
        dialog.show();
    }

    /**
     * The inner archive is out: its own files go ({@code archive}), and nothing else of the folder it lay in
     * ({@code outer}, made by the app a moment ago): the game moves in beside what is left there. With nothing left the
     * folder goes too and the game takes its place. Returns the game's folder.
     */
    static File settle(File outer, List<File> archive, File game, File gamesRoot) {
        boolean ours = outer.getPath().startsWith(gamesRoot.getPath() + File.separator) && !outer.equals(game);
        if (!ours || !gamesRoot.equals(game.getParentFile())) return game;
        for (File f : archive) f.delete();
        // "Hoa (2)" only because the outer folder is "Hoa"
        String name = game.getName().equals(outer.getName() + " (2)") ? outer.getName() : game.getName();
        boolean empty = AgvnUnpackFiles.isEmpty(outer);
        if (empty) AgvnUnpackFiles.delete(outer);
        File place = empty ? new File(outer.getParentFile(), name) : AgvnArchiveNames.freeFolder(outer, name);
        return !place.exists() && game.renameTo(place) ? place : game;
    }
}
