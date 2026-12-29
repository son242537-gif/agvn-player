/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.text.format.Formatter;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.ShortcutsFragment;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.core.GameSaveManager;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/**
 * The version a new one took over from ({@link AgvnNewVersion}). It stays until the new one ran well, and then the player is
 * asked once whether to delete it. Its folder goes only when nothing but the game is in it ({@link AgvnOldFolder#alone}); else the card
 * alone. Its saves in the folder are zipped first, and nothing is deleted when they cannot be. With no save found
 * anywhere the folder is left too: the only ones may be in it.
 */
final class AgvnOldVersion {
    /** id of the new card = id of the old one | how long the game was played by then (ms). */
    static final String FILE = "agvn/new-versions.properties";
    /** A light game has no "ran well" of its own ({@link AgvnGoodConfig#hasGood}): so long played, and ended normally. */
    static final long PLAYED_MS = 2 * 60_000;

    private final Shortcut now, old;
    /** The old version's folder, or null when it is not to be deleted. */
    private final File folder;
    private final long size;
    private final AgvnOldFolder.Where saves;

    private AgvnOldVersion(Shortcut now, Shortcut old, File dir) {
        this.now = now;
        this.old = old;
        AgvnOldFolder.Where found = AgvnOldFolder.Where.NOWHERE;
        if (dir != null) try {
            found = AgvnOldFolder.where(AgvnOldFolder.places(AgvnSaveLocations.find(old), dir), dir);
        } catch (IOException e) {
            Log.w("AGVN", "saves of the old version not read: " + old.name, e);
        }
        saves = found;
        folder = found != AgvnOldFolder.Where.NOWHERE ? dir : null;
        size = folder != null ? AgvnOldFolder.size(folder) : 0;
    }

    static void note(Context ctx, Shortcut from, Shortcut to) {
        from.genUUID();
        File file = new File(ctx.getFilesDir(), FILE);
        Properties waiting = AgvnPropsFile.load(file);
        waiting.setProperty(to.getExtra("uuid"), from.getExtra("uuid") + "|" + AgvnPlayTime.of(ctx, to.getExtra("uuid"), to.name).time);
        file.getParentFile().mkdirs();
        store(file, waiting);
    }

    /** The old version to ask about now, at the library, or null. Off the main thread. */
    static AgvnOldVersion ready(Activity a) {
        File dir = a.getFilesDir(), file = new File(dir, FILE);
        if (!(a instanceof MainActivity) || !file.isFile() || AgvnDoctorStore.hasPending(a)
                || new File(dir, AgvnDoctorStore.RELAUNCH).isFile()) return null; // the game's problem first
        try {
            List<Shortcut> library = new ContainerManager(a).loadShortcuts();
            if (library.isEmpty()) return null;
            Properties waiting = AgvnPropsFile.load(file);
            AgvnOldVersion found = null;
            int before = waiting.size();
            for (String id : waiting.stringPropertyNames()) {
                String[] was = waiting.getProperty(id).split("\\|");
                Shortcut now = byId(library, id), old = byId(library, was[0]);
                if (now == null || old == null) waiting.remove(id); // the player removed one
                else if (found == null && ran(a, now, was)) found = new AgvnOldVersion(now, old, folder(a, old, library));
            }
            if (waiting.size() < before) store(file, waiting);
            return found;
        } catch (RuntimeException e) {
            Log.w("AGVN", "old version not looked at", e);
            return null;
        }
    }

    private static boolean ran(Context ctx, Shortcut now, String[] was) {
        if (!AgvnRunMode.isLight(now)) return AgvnGoodConfig.hasGood(AgvnGoodConfig.load(ctx, now));
        Properties last = AgvnPropsFile.load(AgvnLightSession.lastFile(ctx));
        Shortcut game = AgvnLightDoctor.game(ctx, last);
        return game != null && game.file.equals(now.file)
                && ranLight(last, AgvnPlayTime.of(ctx, now.getExtra("uuid"), now.name).time - Long.parseLong(was[1]));
    }

    /** {@code last}: the light game's last session; {@code played}: how long it was since it took over (ms). */
    static boolean ranLight(Properties last, long played) {
        return played >= PLAYED_MS && "1".equals(last.getProperty(AgvnLightSession.STARTED))
                && "1".equals(last.getProperty(AgvnLightSession.ENDED))
                && !last.containsKey(AgvnLightSession.ERROR) && !last.containsKey(AgvnLightSession.PAGE_CRASH);
    }

    private static File folder(Context ctx, Shortcut old, List<Shortcut> library) {
        List<File> others = new ArrayList<>(Arrays.asList(ctx.getDataDir(), new File(SettingsFragment.DEFAULT_WINLATOR_PATH)));
        for (Shortcut s : library) if (!s.file.equals(old.file)) {
            others.add(AgvnImportTwin.folderOf(s));
            others.add(AgvnGameVersions.exeOf(s));
        }
        File dir = AgvnImportTwin.folderOf(old);
        return AgvnOldFolder.alone(dir, others, AgvnGameImporter.storageVolumes()) ? dir : null;
    }

    private static Shortcut byId(List<Shortcut> library, String id) {
        for (Shortcut s : library) if (!id.isEmpty() && id.equals(s.getExtra("uuid"))) return s;
        return null;
    }

    private static void store(File file, Properties waiting) {
        if (waiting.isEmpty()) file.delete();
        else AgvnPropsFile.store(waiting, file, "AGVN Player: new versions, and the old ones to ask about");
    }

    /** Asks, this once. On the main thread. */
    void ask(MainActivity a) {
        if (a.isFinishing() || a.isDestroyed() || a.getSupportFragmentManager().isStateSaved()) return;
        AlertDialog.Builder box = new AlertDialog.Builder(a).setTitle(R.string.agvn_nc_ver_title)
                .setNegativeButton(R.string.agvn_nc_ver_keep, null);
        if (folder == null) box.setMessage(a.getString(R.string.agvn_nc_ver_card, now.name, old.name))
                .setPositiveButton(R.string.agvn_ui_library_remove_from_library, (d, w) -> remove(a));
        else box.setMessage(a.getString(R.string.agvn_nc_ver_ask, now.name, old.name, AgvnImportTwin.where(a, folder), Formatter.formatFileSize(a, size))
                        + "\n\n" + a.getString(saves == AgvnOldFolder.Where.INSIDE ? R.string.agvn_nc_ver_ask_kept : R.string.agvn_nc_ver_ask_none))
                .setPositiveButton(R.string.agvn_nc_ver_delete, (d, w) -> remove(a));
        box.show();
        AgvnPlayTime.DISK.execute(() -> {
            File file = new File(a.getFilesDir(), FILE);
            Properties waiting = AgvnPropsFile.load(file);
            if (waiting.remove(now.getExtra("uuid")) != null) store(file, waiting);
        });
    }

    private void remove(MainActivity a) {
        AlertDialog wait = new AlertDialog.Builder(a).setMessage(R.string.agvn_nc_ver_deleting).setCancelable(false).show();
        new Thread(() -> {
            String said = removed(a);
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                wait.dismiss();
                AgvnProfileUpdate.reload(a);
                new AlertDialog.Builder(a).setMessage(said).setPositiveButton(android.R.string.ok, null).show();
            });
        }, "AgvnOldVersion").start();
    }

    private String removed(Context ctx) {
        File zip = null;
        if (folder != null) try {
            AgvnHtmlStoreVisit.copy(ctx, old); // a page game's saves, from its page to their file
            zip = AgvnOldFolder.keepSaves(AgvnOldFolder.places(AgvnSaveLocations.find(old), folder), folder, GameSaveManager.getGameDir(old), old.name);
        } catch (IOException | RuntimeException e) {
            Log.w("AGVN", "old version not deleted, its saves could not be copied: " + old.name, e);
            return ctx.getString(R.string.agvn_nc_ver_failed);
        }
        boolean gone = folder == null || FileUtils.delete(folder);
        ShortcutsFragment.removeShortcut(ctx, old);
        String said = gone ? ctx.getString(R.string.agvn_nc_ver_done, old.name)
                : ctx.getString(R.string.agvn_nc_ver_left, old.name, AgvnImportTwin.where(ctx, folder));
        return zip == null ? said : said + "\n\n" + ctx.getString(R.string.agvn_nc_ver_saves, AgvnImportTwin.where(ctx, zip));
    }
}
