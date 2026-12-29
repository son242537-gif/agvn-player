/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * "Khôi phục cả thư viện": opens a file of {@link AgvnWholeMake}, finds its games on this phone, in the library or in a
 * folder not added yet, asks which one a game is when that is not sure ({@link AgvnWholeMatch}), says what it is about to
 * do, and does it ({@link AgvnWholePut}). Opened again after more games were copied to the phone, it goes on with those.
 */
public final class AgvnWholeBack {
    private final Activity a;
    private final File file;
    private final AgvnWholeCopy.Reader copy;
    private final List<AgvnWholeMatch> games;

    private AgvnWholeBack(Activity a, File file, AgvnWholeCopy.Reader copy, List<AgvnWholeMatch> games) {
        this.a = a;
        this.file = file;
        this.copy = copy;
        this.games = games;
    }

    /** The player has picked {@code from}. */
    public static void start(Activity a, Uri from) {
        AlertDialog working = new AlertDialog.Builder(a).setMessage(R.string.agvn_nc_luu_whole_looking).setCancelable(false).show();
        AgvnSaveDialogs.read(a, () -> open(a, from), back -> {
            working.dismiss();
            back.which(0);
        }, working::dismiss);
    }

    private static AgvnWholeBack open(Activity a, Uri from) throws IOException {
        if (AgvnSaveKeeper.playing(a)) throw new IOException(a.getString(R.string.agvn_nc_luu_reset_running));
        File file = new File(a.getCacheDir(), "agvn-whole/library.zip");
        file.getParentFile().mkdirs();
        AgvnWholeCopy.Reader copy = null;
        try {
            AgvnWholeCopy.fetch(read(a, from), file);
            copy = AgvnWholeCopy.open(file);
            if (copy == null) throw new IOException(a.getString(R.string.agvn_nc_luu_whole_not_one));
            return new AgvnWholeBack(a, file, copy, AgvnWholeMatch.of(copy.games, places(a)));
        } catch (IOException | RuntimeException e) {
            if (copy != null) copy.close();
            file.delete();
            throw e;
        }
    }

    private static InputStream read(Context ctx, Uri from) throws IOException {
        try {
            InputStream in = ctx.getContentResolver().openInputStream(from);
            if (in != null) return in;
        } catch (IOException | RuntimeException e) { // what it says is in English, and for no player
            Log.w("AGVN", "not opened: " + from, e);
        }
        throw new IOException(ctx.getString(R.string.agvn_nc_luu_whole_no_read));
    }

    /** The games of the library, and those "Thêm game" finds on the phone. */
    private static List<AgvnWholeMatch.Place> places(Context ctx) {
        List<AgvnWholeMatch.Place> places = new ArrayList<>();
        for (Shortcut s : new ContainerManager(ctx).loadShortcuts()) {
            File dir = AgvnEngineLogs.gameDir(s);
            if (dir != null) places.add(new AgvnWholeMatch.Place(s.getExtra("uuid"), s.name, dir, AgvnGameVersions.exeOf(s),
                    s.getExtra(AgvnGameImporter.EXTRA_ENGINE), s));
        }
        for (AgvnImportEntry row : AgvnImportEntry.scan(ctx))
            if (row.existing == null) places.add(new AgvnWholeMatch.Place(null, row.title, row.dir, row.exe, row.engine.name(), row));
        return places;
    }

    /** Asks for each game from {@code at} on that may be one of several, then goes on. */
    private void which(int at) {
        while (at < games.size() && games.get(at).maybe.isEmpty()) at++;
        if (at == games.size()) {
            confirm();
            return;
        }
        AgvnWholeMatch m = games.get(at);
        List<String> rows = new ArrayList<>();
        for (AgvnWholeMatch.Place p : m.maybe) rows.add(p.name + "\n" + AgvnSaveDialogs.readable(p.dir));
        rows.add(a.getString(R.string.agvn_nc_luu_whole_none_of));
        int next = at + 1;
        new AlertDialog.Builder(a)
                .setTitle(a.getString(R.string.agvn_nc_luu_whole_which, m.game.name))
                .setItems(rows.toArray(new String[0]), (d, i) -> {
                    m.tell(i < m.maybe.size() ? m.maybe.get(i) : null, games);
                    which(next);
                })
                .setOnCancelListener(d -> close())
                .show();
    }

    private void confirm() {
        List<String> here = new ArrayList<>(), missing = missing();
        for (AgvnWholeMatch m : games) if (m.place != null) here.add(m.game.name);
        if (here.isEmpty()) {
            AgvnSaveDialogs.message(a, a.getString(R.string.agvn_nc_luu_whole_not_here, String.join(", ", missing)));
            close();
            return;
        }
        String text = a.getString(R.string.agvn_nc_luu_whole_back_ask, games.size(), here.size(), String.join(", ", here))
                + AgvnWholeMake.list(a, R.string.agvn_nc_luu_whole_missing, missing)
                + "\n\n" + a.getString(R.string.agvn_nc_luu_whole_back_how)
                + (copy.phone.equals(AgvnWholeMake.phone()) ? "" : "\n\n" + a.getString(R.string.agvn_nc_luu_whole_other_phone));
        new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_nc_luu_whole_back_title)
                .setMessage(text)
                .setPositiveButton(R.string.agvn_nc_luu_undo_yes, (d, w) -> AgvnSaveDialogs.run(a, this::put, () -> {}))
                .setNegativeButton(R.string.agvn_cancel, (d, w) -> close())
                .setOnCancelListener(d -> close())
                .show();
    }

    private List<String> missing() {
        List<String> names = new ArrayList<>();
        for (AgvnWholeMatch m : games) if (m.place == null) names.add(m.game.name);
        return names;
    }

    private String put(java.util.function.Consumer<String> at) {
        List<String> newer = new ArrayList<>(), over = new ArrayList<>(), out = new ArrayList<>(), failed = new ArrayList<>();
        int done = 0;
        AgvnWholePut to;
        try {
            to = new AgvnWholePut(a, copy);
            to.keySets();
            for (AgvnWholeMatch m : games) if (m.place != null) try {
                at.accept(AgvnSaveDialogs.counted(games.indexOf(m) + 1, games.size(), m.game.name));
                AgvnWholePut.Saves saves = to.put(m);
                done++;
                if (saves == AgvnWholePut.Saves.NEWER) newer.add(m.game.name);
                else if (saves == AgvnWholePut.Saves.OVER) over.add(m.game.name);
                else if (saves == AgvnWholePut.Saves.OUT) out.add(m.game.name);
            } catch (Exception e) { // the others go on
                Log.w("AGVN", "not brought back: " + m.game.name, e);
                failed.add(m.game.name + " (" + e.getMessage() + ")");
            }
        } finally {
            close();
        }
        return a.getString(R.string.agvn_nc_luu_whole_back_done, done)
                + AgvnWholeMake.list(a, R.string.agvn_nc_luu_whole_newer, newer)
                + AgvnWholeMake.list(a, R.string.agvn_nc_luu_whole_over, over)
                + AgvnWholeMake.list(a, R.string.agvn_nc_luu_whole_out, out)
                + AgvnWholeMake.list(a, R.string.agvn_nc_luu_whole_versions, to.versions)
                + AgvnWholeMake.list(a, R.string.agvn_nc_luu_whole_failed, failed)
                + AgvnWholeMake.list(a, R.string.agvn_nc_luu_whole_missing, missing());
    }

    private void close() {
        try {
            copy.close();
        } catch (IOException ignored) { // it was only read
        }
        file.delete();
    }
}
