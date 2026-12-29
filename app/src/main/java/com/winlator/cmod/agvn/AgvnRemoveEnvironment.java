/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.ShortcutsFragment;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.GameSaveManager;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * "Xóa" of an environment. Its folder holds the library's cards of its games, with their settings, and drive C:, with
 * the saves of every game that does not save in its own folder. All of it goes, and the question said "and its files":
 * now it says what is lost and what stays, and offers to copy the saves first. The last environment that has games is
 * not removed at all.
 */
public final class AgvnRemoveEnvironment {
    private static final String TAG = "AGVN";

    private final Activity a;
    private final ContainerManager manager;
    private final Container c;
    private final Runnable done;
    private final List<Shortcut> games = new ArrayList<>();
    /** Those of its games that have saves in it, as long as these are not copied. */
    private List<Shortcut> saves = new ArrayList<>();
    private int installed, kept;
    private boolean last, tried;

    private AgvnRemoveEnvironment(Activity a, ContainerManager manager, Container c, Runnable done) {
        this.a = a;
        this.manager = manager;
        this.c = c;
        this.done = done;
    }

    /** Asks before {@code c}, an environment of {@code manager}, is removed; {@code done} once it is. */
    public static void ask(Activity a, ContainerManager manager, Container c, Runnable done) {
        AgvnRemoveEnvironment it = new AgvnRemoveEnvironment(a, manager, c, done);
        it.work(R.string.agvn_save_working, it::look, it::question);
    }

    /** {@code job} off the main thread behind {@code message}, then {@code then}, unless the screen is gone by then. */
    private void work(int message, Runnable job, Runnable then) {
        AlertDialog wait = new AlertDialog.Builder(a).setMessage(message).setCancelable(false).show();
        new Thread(() -> {
            job.run();
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                wait.dismiss();
                then.run();
            });
        }, "AgvnRemoveEnvironment").start();
    }

    private void look() {
        boolean elsewhere = false;
        for (Shortcut s : manager.loadShortcuts()) {
            if (s.container != c) {
                elsewhere = true;
                continue;
            }
            games.add(s);
            if (AgvnChangeEnvironment.installedIn(s, c)) installed++;
            if (hasSaves(s)) saves.add(s);
        }
        last = !games.isEmpty() && !elsewhere;
    }

    private void question() {
        if (last) {
            AgvnChangeEnvironment.message(a, a.getString(R.string.agvn_nc_lib_env_last, c.getName()));
            return;
        }
        String names = saves.stream().map(s -> s.name).collect(Collectors.joining(", "));
        List<String> text = new ArrayList<>();
        for (int line : lines(games.size(), saves.size(), installed, kept, tried))
            text.add(a.getString(line, c.getName(), games.size(), saves.size(), installed, kept, names));
        AlertDialog.Builder question = new AlertDialog.Builder(a).setTitle(R.string.agvn_ui_app_env_remove_title)
                .setMessage(String.join("\n\n", text)).setNegativeButton(android.R.string.cancel, null);
        Runnable delete = () -> work(R.string.agvn_nc_lib_env_removing, this::remove, this::removed);
        if (saves.isEmpty()) question.setPositiveButton(R.string.agvn_ui_app_delete, (d, w) -> delete.run()).show();
        else question.setNeutralButton(R.string.agvn_ui_app_delete, (d, w) -> delete.run()) // a small phone shows only the first
                .setPositiveButton(R.string.agvn_nc_lib_env_keep, (d, w) -> work(R.string.agvn_save_working, this::keep, this::question))
                .show();
    }

    /**
     * What the question says of an environment with this many {@code games}, {@code saves} of them not copied, {@code kept}
     * copied, and {@code installed} on its drive C:, so not to be moved. {@code tried}: those left could not be copied.
     */
    static List<Integer> lines(int games, int saves, int installed, int kept, boolean tried) {
        List<Integer> lines = new ArrayList<>();
        if (games == 0) {
            lines.add(R.string.agvn_ui_app_env_remove_message);
            return lines;
        }
        lines.add(R.string.agvn_nc_lib_env_games);
        if (kept > 0) lines.add(R.string.agvn_nc_lib_env_kept);
        if (saves > 0) lines.add(tried ? R.string.agvn_nc_lib_env_not_kept : R.string.agvn_nc_lib_env_saves);
        if (installed < games) lines.add(installed > 0 ? R.string.agvn_nc_lib_env_installed : R.string.agvn_nc_lib_env_files_stay);
        lines.add(installed < games ? R.string.agvn_nc_lib_env_move : R.string.agvn_nc_lib_env_installed_all);
        return lines;
    }

    /** True when {@code s} has saves in its environment, or may have some there: the app does not know its places. */
    static boolean hasSaves(Shortcut s) {
        try {
            List<AgvnSaveLocations.Location> places = AgvnSaveLocations.find(s);
            if (places.isEmpty() && AgvnRunMode.isLight(s)) return false; // a web game: in the app's own browser
            return within(places, s.container.getRootDir()) || !prefs(s).isEmpty();
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "saves not read: " + s.name, e);
            return true; // it may
        }
    }

    /**
     * True when a save lies in one of {@code places} within the environment {@code root}. For a game whose places are not
     * known, any file in the Windows user folder may be one, and {@link GameSaveManager#backup} copies all of it.
     */
    static boolean within(List<AgvnSaveLocations.Location> places, File root) {
        if (places.isEmpty()) places = Collections.singletonList(
                new AgvnSaveLocations.Location(new File(root, ".wine/drive_c/users/" + ImageFs.USER), "profile", null));
        for (AgvnSaveLocations.Location place : places)
            if (AgvnProfileValidator.isInside(place.dir, root) && holds(place, place.dir)) return true;
        return false;
    }

    private static boolean holds(AgvnSaveLocations.Location place, File dir) {
        File[] files = Files.isSymbolicLink(dir.toPath()) ? null : dir.listFiles();
        if (files != null) for (File f : files) {
            if (!f.isDirectory()) {
                if (place.takes(f.getName())) return true;
            } else if (place.files == null && !f.getName().matches("Microsoft|Temp|CrashDumps|Desktop") && holds(place, f)) return true;
        }
        return false;
    }

    /** What a Unity game keeps in the environment's registry. */
    private static List<String> prefs(Shortcut s) throws IOException {
        String key = AgvnSaveDialogs.prefsKey(s);
        return key != null ? AgvnSavePrefs.read(new File(s.container.getRootDir(), ".wine/user.reg"), key) : Collections.emptyList();
    }

    private void keep() {
        List<Shortcut> left = saves.stream().filter(s -> !copied(s)).collect(Collectors.toList());
        kept += saves.size() - left.size();
        saves = left;
        tried = true;
    }

    /** The saves of {@code s} as "Xuất save" zips them, in the folder where "Bản lưu" of a game with its name looks. */
    private static boolean copied(Shortcut s) {
        File dir = GameSaveManager.getGameDir(s);
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
        File zip = new File(dir, dir.getName() + "_save_" + stamp + ".zip");
        try {
            List<AgvnSaveLocations.Location> places = AgvnSaveLocations.find(s);
            List<String> prefs = prefs(s);
            if (places.isEmpty() && prefs.isEmpty()) return GameSaveManager.backup(s, false).ok;
            dir.mkdirs();
            if (AgvnSaveTransfer.export(places, prefs, s.name, zip) > 0) return true;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "saves not copied: " + s.name, e);
        }
        zip.delete(); // not whole
        return false;
    }

    /** The cards first, each with its home-screen icon and what "Tự sửa lỗi" noted of it; then the folder. */
    private void remove() {
        for (Shortcut s : games) ShortcutsFragment.removeShortcut(a, s);
        manager.removeContainer(c);
    }

    private void removed() {
        done.run();
        if (manager.getContainerById(c.id) == null) Toast.makeText(a, R.string.agvn_ui_app_env_removed, Toast.LENGTH_SHORT).show();
        else AgvnChangeEnvironment.message(a, a.getString(R.string.agvn_nc_lib_env_failed));
    }
}
