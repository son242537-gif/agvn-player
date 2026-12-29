/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.AppUtils;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/**
 * The saves of a page game (Tyrano, NW.js, Electron; RPG Maker's are the same files both ways) go with it when it changes
 * between "Chạy nhẹ" and Windows, which keep them in places of their own ({@link AgvnHtmlStoreFile},
 * {@link AgvnWindowsPageSaves}). Where the new way has none yet they are just taken; else the player is asked, and what
 * was there gets a file of its own in the game's folder.
 */
final class AgvnPageSaveMove {
    private static final String TAG = "AGVN";

    private final File written, dir;
    private final AgvnWindowsPageSaves windows;

    private AgvnPageSaveMove(File index, File root) {
        dir = AgvnHtmlStorePlace.folder(AgvnLightGame.folderOf(index), new File(SettingsFragment.DEFAULT_WINLATOR_PATH));
        written = new File(dir, AgvnHtmlDisk.FOLDER);
        windows = new AgvnWindowsPageSaves(index, root != null ? new File(root, ".wine/drive_c/users/" + ImageFs.USER) : null);
    }

    private static AgvnPageSaveMove of(Activity activity, File index) {
        String path = activity.getIntent().getStringExtra("shortcut_path");
        int id = activity.getIntent().getIntExtra("container_id", 0);
        if (id == 0 && path != null) id = AgvnHtmlGame.containerIdIn(new File(path));
        Container container = new ContainerManager(activity).getContainerById(id);
        return new AgvnPageSaveMove(index, container != null ? container.getRootDir() : null);
    }

    /** What the game at {@code index} starts with on "Chạy nhẹ" when it has never kept anything there: its Windows saves. */
    static Map<String, String> first(Activity activity, File index) {
        try {
            AgvnPageSaveMove move = of(activity, index);
            Map<String, String> found = move.windows.toLight(move.windows.read(), Collections.emptyMap(), 0, move.written);
            if (!found.isEmpty()) Log.i(TAG, found.size() + " saves of the Windows version for " + index);
            return found;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "the Windows saves of " + index + " not read", e);
            return Collections.emptyMap();
        }
    }

    /** From "Chạy bằng Windows" in the game: its saves go along when Windows has none; {@code then} on the main thread. */
    static void leaving(Activity activity, File index, AgvnHtmlStore store, Runnable then) {
        new Thread(() -> {
            try {
                store.close();
                store.written();
                AgvnPageSaveMove move = of(activity, index);
                if (move.windows.read().isEmpty() && move.windows.write(move.page(), move.written)) Log.i(TAG, "saves taken to Windows");
            } catch (IOException | RuntimeException | InterruptedException e) {
                Log.w(TAG, "the saves of " + index + " stay on Chạy nhẹ", e);
            }
            activity.runOnUiThread(then);
        }, "AgvnPageSaveMove").start();
    }

    /** {@code s} has just been set to "Chạy nhẹ" ({@code light}) or to Windows in the library. */
    static void offer(Activity activity, Shortcut s, boolean light) {
        File index = AgvnHtmlStorePlace.pageOf(s);
        if (index == null || AgvnHtmlStorePlace.rpgMaker(index)) return;
        new Thread(() -> {
            try {
                AgvnHtmlStoreVisit.copy(activity, s); // what the page has now
                new AgvnPageSaveMove(index, s.container.getRootDir()).compare(activity, light);
            } catch (IOException | RuntimeException e) {
                Log.w(TAG, "saves not compared for " + index, e);
            }
        }, "AgvnPageSaveMove").start();
    }

    private Map<String, String> page() throws IOException {
        return AgvnPageData.read(new File(dir, AgvnHtmlStoreFile.NAME));
    }

    private void compare(Activity activity, boolean light) throws IOException {
        Map<String, String> page = page(), there = windows.read();
        boolean pageHas = !page.isEmpty() || written.isDirectory(), windowsHas = !there.isEmpty() || !windows.files().isEmpty();
        if (light ? !windowsHas : !pageHas) return;
        Map<String, String> storage = new java.util.TreeMap<>(page);
        storage.keySet().removeIf(key -> key.startsWith(AgvnHtmlDisk.PREFIX));
        if (storage.equals(there) && storage.size() == page.size() && !written.isDirectory()) return; // the same already
        if (light ? !pageHas : !windowsHas) {
            move(activity, light);
            return;
        }
        activity.runOnUiThread(() -> {
            if (!activity.isFinishing()) new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(R.string.agvn_nc_move_title)
                    .setMessage(light ? R.string.agvn_nc_move_light : R.string.agvn_nc_move_windows)
                    .setPositiveButton(R.string.agvn_nc_move_yes, (d, w) -> new Thread(() -> move(activity, light), "AgvnPageSaveMove").start())
                    .setNegativeButton(R.string.agvn_nc_move_no, null).show();
        });
    }

    private void move(Activity activity, boolean light) {
        int said = R.string.agvn_nc_move_done;
        try {
            if (light) toLight();
            else if (!toWindows()) said = R.string.agvn_nc_move_nowhere;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "saves not moved", e);
            said = R.string.agvn_nc_move_failed;
        }
        int text = said;
        activity.runOnUiThread(() -> AppUtils.showToast(activity, activity.getString(text)));
    }

    private void toLight() throws IOException {
        File file = new File(dir, AgvnHtmlStoreFile.NAME);
        AgvnHtmlStoreFile.put(dir, windows.toLight(windows.read(), page(), file.lastModified(), written));
    }

    private boolean toWindows() throws IOException {
        Map<String, String> old = windows.read();
        if (!old.isEmpty()) AgvnHtmlStoreFile.keep(new File(dir, "agvn-windows-save-"
                + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date()) + ".json"), old);
        return windows.write(page(), written);
    }
}
