/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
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

    AgvnPageSaveMove(Context ctx, File index, Container container) {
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

    /**
     * From "Chạy bằng Windows" in the game, which {@link AgvnHtmlGame#toWindows} has set to Windows and marked: its saves go
     * along; {@code then}, on the main thread, starts it there, {@code not} when the player closed the question.
     */
    static void leaving(AgvnHtmlActivity game, File index, AgvnHtmlStore store, Runnable then, Runnable not) {
        String path = game.getIntent().getStringExtra("shortcut_path");
        int id = game.getIntent().getIntExtra("container_id", 0);
        Shortcut s = AgvnRelaunch.find(game, id != 0 ? id : AgvnHtmlGame.containerIdIn(new File(path)), path);
        if (s == null) { // out of the library since
            then.run();
            return;
        }
        new AgvnPageSaveSwitch(game, s, index, false, () -> {
            store.close();
            boolean whole = store.written() && store.whole(); // up to its last 2 seconds; a page that hangs has no more to give
            return AgvnHtmlStoreVisit.whole(game, s) || whole;
        }, then, not).start();
    }

    /**
     * {@code s} has just been set to "Chạy nhẹ" ({@code light}) or to Windows; {@code then}, on the main thread, once its saves
     * are too, {@code not} when the player closed the question: the next start asks again ({@link AgvnPageSaveSwitch}).
     */
    static void offer(Activity activity, Shortcut s, boolean light, Runnable then, Runnable not) {
        File index = AgvnHtmlStorePlace.pageOf(s);
        if (index == null || AgvnHtmlStorePlace.rpgMaker(index) || AgvnRunMode.savesApart(null, index.getPath())) {
            mark(s, null);
            then.run();
            return;
        }
        mark(s, "1");
        new AgvnPageSaveSwitch(activity, s, index, light, () -> AgvnHtmlStoreVisit.whole(activity, s), then, not).start();
    }

    /** {@code start}, after the saves are seen to when the way {@code s} runs has changed since. */
    static void before(Activity activity, Shortcut s, Runnable start) {
        if (s.getExtra(EXTRA).isEmpty()) start.run();
        else offer(activity, s, AgvnRunMode.isLight(s), start, () -> AgvnStartCheckActivity.over(activity));
    }

    static void mark(Shortcut s, String value) {
        if (s.getExtra(EXTRA).equals(value != null ? value : "")) return;
        s.putExtra(EXTRA, value);
        s.saveData();
    }

    private Map<String, String> page() throws IOException {
        return AgvnPageData.read(new File(dir, AgvnHtmlStoreFile.NAME));
    }

    AgvnWindowsPageSaves.Step step(boolean light) throws IOException {
        return windows.step(page(), written, time(), light);
    }

    /** What to say when nothing is to be moved: 0, or why something stays behind. */
    int stay(boolean light) throws IOException {
        boolean left = windows.leaves(page(), written, time(), light);
        return windows.shared && (light || left) ? R.string.agvn_nc_move_shared : left ? R.string.agvn_nc_move_part : 0;
    }

    /** Returns what to say of it. */
    int move(boolean light) throws IOException {
        boolean left = windows.leaves(page(), written, time(), light);
        if (light) AgvnHtmlStoreFile.put(dir, windows.toLight(windows.read(), page(), time(), written));
        else if (!windows.write(page(), written)) return windows.shared ? R.string.agvn_nc_move_shared : R.string.agvn_nc_move_nowhere;
        return !left ? R.string.agvn_nc_move_done : windows.shared ? R.string.agvn_nc_move_shared : R.string.agvn_nc_move_part;
    }

    private long time() {
        return new File(dir, AgvnHtmlStoreFile.NAME).lastModified();
    }
}
