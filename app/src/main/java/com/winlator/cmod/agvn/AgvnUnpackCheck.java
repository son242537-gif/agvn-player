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
 * agrees to or picks is unpacked too, with the same password tried first, and what lies beside it stays; the others are
 * offered again while no game is found, {@link Offer}), the macOS or Linux version, an installer, or nothing the app knows.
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

    /** The games folder it was unpacked in, the phone's or the memory card's: those found inside go there too. */
    private volatile File root;

    private AgvnUnpackCheck(MainActivity a, Runnable onImported, AgvnUnpackFlow.After after) {
        this.a = a;
        this.onImported = onImported;
        this.after = after;
    }

    static void start(MainActivity a, File archive, Runnable onImported, AgvnUnpackFlow.After after) {
        new AgvnUnpackCheck(a, onImported, after).step(archive, null, null);
    }

    /** Archives found in {@code outer}, a folder without a game, {@code depth} archives deep; then those of {@code rest}. */
    static final class Offer {
        final File outer;
        final Map<File, Long> archives;
        final int depth;
        /** What is left of the folder {@code outer} came out of; null for nothing. */
        final Offer rest;

        Offer(File outer, Map<File, Long> archives, int depth, Offer rest) {
            this.outer = outer;
            this.archives = archives;
            this.depth = depth;
            this.rest = rest;
        }

        /** What is left to offer once {@code archive} is unpacked; null for nothing. */
        Offer without(File archive) {
            Map<File, Long> others = new LinkedHashMap<>(archives);
            others.remove(archive);
            return others.isEmpty() ? rest : new Offer(outer, others, depth, rest);
        }
    }

    /**
     * What is offered after {@code dir}, {@code depth} archives deep, turned out to hold no game: the archives in it, and
     * after them (too deep: at once) {@code left}, where the game may be: the player picked one without it.
     */
    static Offer next(File dir, AgvnUnpackedKind what, int depth, Offer left) {
        boolean inner = what != null && what.kind == AgvnUnpackedKind.Kind.INNER_ARCHIVE && depth < MAX_INNER;
        return inner ? new Offer(dir, what.archives, depth + 1, left) : left;
    }

    /** {@code from}: what {@code archive} was picked from; null for the one the player chose. */
    private void step(File archive, String password, Offer from) {
        AgvnUnpackDialog.start(a, archive, password, root, (result, used) -> IO.execute(() -> {
            if (from == null) original = result.archiveFiles;
            root = result.dir.getParentFile();
            File dir = from != null ? settle(from.outer, result.archiveFiles, result.dir, root) : result.dir;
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
            Offer next = next(dir, kind, from != null ? from.depth : 0, from != null ? from.without(archive) : null);
            a.runOnUiThread(() -> {
                Runnable then = () -> {
                    if (a.isFinishing() || a.isDestroyed()) return;
                    if (after != null) after.unpacked(found.size());
                    if (!found.isEmpty() || !tell(dir, what, used, next))
                        AgvnUnpackFlow.unpacked(a, dir, found, onImported);
                };
                if (found.isEmpty()) then.run();
                else AgvnUnpackFlow.askDelete(a, dir, original, then);
            });
        }));
    }

    /** Says what a folder without a game holds, then {@code next}; false when there is nothing beyond "no game found". */
    private boolean tell(File dir, AgvnUnpackedKind what, String password, Offer next) {
        String place = AgvnUnpackFlow.place(a, dir);
        AlertDialog.Builder dialog = new AlertDialog.Builder(a).setNegativeButton(R.string.agvn_close, null);
        switch (what != null ? what.kind : AgvnUnpackedKind.Kind.NOTHING) {
            case ANDROID:
                dialog.setTitle(R.string.agvn_unpacked_apk_title).setMessage(a.getString(R.string.agvn_unpacked_apk, place)
                        + (what.apks != null ? AgvnApkInstall.data(a, what.apks) : ""));
                // Android's own installer, which asks the player; only for the one .apk of the folder
                if (what.file != null) dialog.setPositiveButton(R.string.agvn_unpacked_apk_install, (d, w) -> {
                    try {
                        a.startActivity(AgvnUpdater.installIntent(a, what.file));
                    } catch (RuntimeException e) { // a place the app cannot share from (an SD card), no installer
                        Log.w(TAG, "installer not opened for " + what.file, e);
                        if (what.apks != null) AgvnApkInstall.start(a, what.apks, what.file.getName());
                    }
                });
                else if (what.apks != null) dialog.setPositiveButton(R.string.agvn_unpacked_apk_install,
                        (d, w) -> AgvnApkInstall.start(a, what.apks, dir.getName()));
                break;
            case OTHER_OS:
                dialog.setTitle(R.string.agvn_unpacked_other_os_title).setMessage(a.getString(R.string.agvn_unpacked_other_os, what.system, place));
                break;
            case INSTALLER:
                dialog.setTitle(R.string.agvn_nc_installer_title).setMessage(AgvnInstaller.words(a, what.file));
                break;
            default:
                if (next == null) return false;
                offer(next, password);
                return true;
        }
        if (next != null) dialog.setOnDismissListener(d -> offer(next, password));
        dialog.show();
        return true;
    }

    /** The player agrees to unpack the one archive of {@code o}, or picks which; closed, those around it are offered. */
    private void offer(Offer o, String password) {
        File[] files = o.archives.keySet().toArray(new File[0]);
        IntConsumer unpack = which -> step(files[which], password, o);
        Runnable close = () -> {
            if (o.rest != null) offer(o.rest, password);
        };
        AlertDialog.Builder dialog = new AlertDialog.Builder(a).setNegativeButton(R.string.agvn_close, (d, w) -> close.run())
                .setOnCancelListener(d -> close.run());
        if (files.length == 1) {
            dialog.setTitle(R.string.agvn_unpacked_inner_title)
                    .setMessage(a.getString(R.string.agvn_unpacked_inner, files[0].getName()))
                    .setPositiveButton(R.string.agvn_unpack_start, (d, w) -> unpack.accept(0));
        } else {
            String[] labels = new String[files.length];
            for (int i = 0; i < files.length; i++) // with its folder: "2. Việt hóa/VH.rar (12 MB)"
                labels[i] = files[i].getPath().substring(o.outer.getPath().length() + 1)
                        + " (" + Formatter.formatShortFileSize(a, o.archives.get(files[i])) + ")";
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
