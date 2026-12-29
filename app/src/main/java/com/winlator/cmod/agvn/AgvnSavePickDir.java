/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * "Chỉ thư mục save" in "Save của game": the player goes through the folder of the game or the Windows user folder, which
 * the phone's own picker cannot open, and picks the one with the saves ({@link AgvnSaveSpots}).
 */
public final class AgvnSavePickDir {
    /** Files are shown to tell the folder by; no one reads more. */
    private static final int SHOWN = 60;

    private final Activity a;
    private final Shortcut s;
    private final Runnable done;
    private final File gameDir, profile;

    private AgvnSavePickDir(Activity a, Shortcut s, Runnable done) {
        this.a = a;
        this.s = s;
        this.done = done;
        gameDir = AgvnEngineLogs.gameDir(s);
        profile = AgvnSaveFind.profile(s);
    }

    /** {@code done} on the main thread once it is over, however it ends. */
    public static void start(Activity a, Shortcut s, Runnable done) {
        new AgvnSavePickDir(a, s, done).top();
    }

    private void top() {
        String[] rows = {a.getString(R.string.agvn_nc_luu_find_in_game), a.getString(R.string.agvn_nc_luu_find_in_windows)};
        new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_nc_luu_find_where)
                .setItems(rows, (d, i) -> open(i == 0 && gameDir != null ? gameDir : profile))
                .setNegativeButton(R.string.agvn_cancel, (d, w) -> done.run())
                .setOnCancelListener(d -> done.run())
                .show();
    }

    private void open(File dir) {
        AgvnSaveDialogs.read(a, () -> inside(dir), files -> {
            String[] rows = new String[files.size()];
            for (int i = 0; i < rows.length; i++) rows[i] = files.get(i).getName() + (files.get(i).isDirectory() ? " /" : "");
            boolean root = dir.equals(gameDir) || dir.equals(profile);
            AlertDialog.Builder dialog = new AlertDialog.Builder(a)
                    .setTitle(AgvnSaveDialogs.readable(dir))
                    .setItems(rows, (d, i) -> open(files.get(i).isDirectory() ? files.get(i) : dir))
                    .setNeutralButton(R.string.agvn_folder_up, (d, w) -> {
                        if (root) top();
                        else open(dir.getParentFile());
                    })
                    .setNegativeButton(R.string.agvn_cancel, (d, w) -> done.run())
                    .setOnCancelListener(d -> done.run());
            if (AgvnSaveSpots.spot(dir, gameDir, profile) != null)
                dialog.setPositiveButton(R.string.agvn_nc_luu_find_this, (d, w) -> pick(dir));
            dialog.show();
        }, done);
    }

    /** The folders in {@code dir}, then some of its files. */
    static List<File> inside(File dir) {
        File[] all = dir.listFiles();
        List<File> dirs = new ArrayList<>(), files = new ArrayList<>();
        if (all == null) return dirs;
        Arrays.sort(all, Comparator.comparing(f -> AgvnGameTitle.searchKey(f.getName())));
        for (File f : all) (f.isDirectory() ? dirs : files).add(f);
        dirs.addAll(files.size() > SHOWN ? files.subList(0, SHOWN) : files);
        return Collections.unmodifiableList(dirs);
    }

    private void pick(File dir) {
        AgvnSaveDialogs.read(a, () -> {
            boolean saves = AgvnSaveSpots.mayBeSaves(dir);
            if (saves) AgvnSaveFind.tell(s, Collections.singletonList(AgvnSaveSpots.spot(dir, gameDir, profile)));
            return saves;
        }, saves -> {
            if (saves) {
                done.run();
                return;
            }
            new AlertDialog.Builder(a)
                    .setMessage(R.string.agvn_nc_luu_find_not_saves)
                    .setPositiveButton(android.R.string.ok, null)
                    .setOnDismissListener(d -> open(dir))
                    .show();
        }, done);
    }
}
