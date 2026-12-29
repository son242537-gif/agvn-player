/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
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
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * The saves of a page game (Tyrano, NW.js, Electron; RPG Maker's are the same files both ways) go with it when it changes
 * between "Chạy nhẹ" and Windows, which keep them in places of their own ({@link AgvnHtmlStoreFile},
 * {@link AgvnWindowsPageSaves}). Where the new way has none yet they are just taken; else the player is asked, and what
 * was there is kept in the game's folder. Saves that may be another game's of the library stay where they are
 * ({@link AgvnWindowsPageSaves#shared}).
 */
final class AgvnPageSaveMove {
    /** In a game's extras: the way it runs has changed, and nobody has seen to its saves yet: its next start does first. */
    static final String EXTRA = "agvnPageMove";
    private static final String TAG = "AGVN";

    private final File written, dir;
    private final AgvnWindowsPageSaves windows;

    private AgvnPageSaveMove(Context ctx, File index, Container container) {
        File gameDir = AgvnLightGame.folderOf(index);
        dir = AgvnHtmlStorePlace.folder(gameDir, new File(SettingsFragment.DEFAULT_WINLATOR_PATH));
        written = new File(dir, AgvnHtmlDisk.FOLDER);
        windows = new AgvnWindowsPageSaves(index, container != null ? new File(container.getRootDir(), ".wine/drive_c/users/" + ImageFs.USER) : null, () -> {
            List<Shortcut> library = new ContainerManager(ctx).loadShortcuts();
            library.removeIf(s -> s.container.id != container.id);
            return AgvnPageNames.others(gameDir, AgvnElectronGame.gameDirOf(index) != null, AgvnGameVersions.otherGames(library, gameDir));
        });
    }

    private static AgvnPageSaveMove of(Activity activity, File index) {
        String path = activity.getIntent().getStringExtra("shortcut_path");
        int id = activity.getIntent().getIntExtra("container_id", 0);
        if (id == 0 && path != null) id = AgvnHtmlGame.containerIdIn(new File(path));
        return new AgvnPageSaveMove(activity, index, new ContainerManager(activity).getContainerById(id));
    }

    /** What the game at {@code index} starts with on "Chạy nhẹ" when it has never kept anything there: its Windows saves. */
    static Map<String, String> first(Activity activity, File index) {
        try {
            AgvnPageSaveMove move = of(activity, index);
            Map<String, String> found = move.windows.first(move.written);
            if (!found.isEmpty()) Log.i(TAG, found.size() + " saves of the Windows version for " + index);
            return found;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "the Windows saves of " + index + " not read", e);
            return Collections.emptyMap();
        }
    }

    /** From "Chạy bằng Windows" in the game: its saves go along; {@code then}, on the main thread, starts it there. */
    static void leaving(AgvnHtmlActivity game, File index, AgvnHtmlStore store, Runnable then) {
        new Thread(() -> {
            try {
                store.close();
                store.written();
                of(game, index).carry(game, false, () -> {}, then);
            } catch (IOException | RuntimeException | InterruptedException e) {
                Log.w(TAG, "the saves of " + index + " stay on Chạy nhẹ", e);
                game.runOnUiThread(then);
            }
        }, "AgvnPageSaveMove").start();
    }

    /**
     * {@code s} has just been set to "Chạy nhẹ" ({@code light}) or to Windows; {@code then}, on the main thread, once its saves
     * are too. Not when the screen is gone by then (left, or made anew for light or dark): the next start asks then.
     */
    static void offer(Activity activity, Shortcut s, boolean light, Runnable then) {
        File index = AgvnHtmlStorePlace.pageOf(s);
        if (index == null || AgvnHtmlStorePlace.rpgMaker(index) || AgvnRunMode.savesApart(null, index.getPath())) {
            mark(s, null);
            then.run();
            return;
        }
        mark(s, "1");
        Runnable done = () -> {
            if (AgvnPageSaveWait.gone(activity)) return;
            mark(s, null);
            then.run();
        };
        AgvnPageSaveWait wait = new AgvnPageSaveWait(activity); // up to 10 s: nothing is to be started meanwhile
        new Thread(() -> {
            try {
                AgvnHtmlStoreVisit.copy(activity, s); // what the page has now
                new AgvnPageSaveMove(activity, index, s.container).carry(activity, light, wait::close, done);
            } catch (IOException | RuntimeException e) {
                Log.w(TAG, "saves not compared for " + index, e);
                activity.runOnUiThread(() -> {
                    wait.close();
                    done.run();
                });
            }
        }, "AgvnPageSaveMove").start();
    }

    /** True when the way {@code s} runs has changed since: its saves are seen to first, and {@code start} runs after. */
    static boolean before(Activity activity, Shortcut s, Runnable start) {
        if (s.getExtra(EXTRA).isEmpty()) return false;
        offer(activity, s, AgvnRunMode.isLight(s), start);
        return true;
    }

    private static void mark(Shortcut s, String value) {
        if (s.getExtra(EXTRA).equals(value != null ? value : "")) return;
        s.putExtra(EXTRA, value);
        s.saveData();
    }

    private Map<String, String> page() throws IOException {
        return AgvnPageData.read(new File(dir, AgvnHtmlStoreFile.NAME));
    }

    /** {@code looked} runs, on the main thread, before the player is asked, or before {@code then}. */
    private void carry(Activity activity, boolean light, Runnable looked, Runnable then) throws IOException {
        AgvnWindowsPageSaves.Step step = windows.step(page(), written, time(), light);
        if (step == AgvnWindowsPageSaves.Step.ASK) {
            activity.runOnUiThread(() -> {
                looked.run();
                ask(activity, light, then);
            });
            return;
        }
        boolean left = windows.leaves(page(), written, time(), light);
        if (step == AgvnWindowsPageSaves.Step.MOVE) move(activity, light);
        else if (windows.shared && (light || left)) say(activity, R.string.agvn_nc_move_shared);
        else if (left) say(activity, R.string.agvn_nc_move_part);
        activity.runOnUiThread(() -> {
            looked.run();
            then.run();
        });
    }

    private long time() {
        return new File(dir, AgvnHtmlStoreFile.NAME).lastModified();
    }

    private void ask(Activity activity, boolean light, Runnable then) {
        if (AgvnPageSaveWait.gone(activity)) {
            then.run();
            return;
        }
        if (activity instanceof AgvnHtmlActivity) ((AgvnHtmlActivity) activity).pause(true); // what is played on now is kept nowhere
        new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.agvn_nc_move_title)
                .setMessage(light ? R.string.agvn_nc_move_light : R.string.agvn_nc_move_windows)
                .setPositiveButton(R.string.agvn_nc_move_yes, (d, w) -> {
                    AgvnPageSaveWait wait = new AgvnPageSaveWait(activity);
                    new Thread(() -> {
                        move(activity, light);
                        activity.runOnUiThread(() -> {
                            wait.close();
                            then.run();
                        });
                    }, "AgvnPageSaveMove").start();
                })
                .setNegativeButton(R.string.agvn_nc_move_no, (d, w) -> then.run())
                .setOnCancelListener(d -> then.run()).show();
    }

    private void move(Activity activity, boolean light) {
        int said = R.string.agvn_nc_move_done;
        try {
            boolean left = windows.leaves(page(), written, time(), light);
            if (left) said = windows.shared ? R.string.agvn_nc_move_shared : R.string.agvn_nc_move_part;
            if (light) toLight();
            else if (!windows.write(page(), written)) said = windows.shared ? R.string.agvn_nc_move_shared : R.string.agvn_nc_move_nowhere;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "saves not moved", e);
            said = R.string.agvn_nc_move_failed;
        }
        say(activity, said);
    }

    private static void say(Activity activity, int text) {
        activity.runOnUiThread(() -> AppUtils.showToast(activity, text));
    }

    private void toLight() throws IOException {
        AgvnHtmlStoreFile.put(dir, windows.toLight(windows.read(), page(), time(), written));
    }
}
