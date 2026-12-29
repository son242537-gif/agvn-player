/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.XrActivity;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/** Starts a library game again after a fix, the way the library starts it (ShortcutsFragment.runFromShortcut). */
final class AgvnRelaunch {
    private AgvnRelaunch() {}

    static void start(Activity a, Shortcut s) {
        if (AgvnPageSaveMove.before(a, s, () -> start(a, s))) return; // the fix changed the way a page game runs
        if (XrActivity.isEnabled(a)) {
            XrActivity.openIntent(a, s.container.id, s.file.getPath());
            return;
        }
        Intent intent = new Intent(a, XServerDisplayActivity.class);
        intent.putExtra("container_id", s.container.id);
        intent.putExtra("shortcut_path", s.file.getPath());
        intent.putExtra("shortcut_name", s.name);
        intent.putExtra("disableXinput", s.getExtra("disableXinput", "0"));
        intent.putExtra("native_rendering", s.getRendererNative());
        PreLaunchCheck.start(a, s, intent);
    }

    /**
     * The game of {@code card}, a file on an environment's desktop, or null. By where it lies: most cards, those of "Thêm
     * game" too, have no container_id line ({@link AgvnHtmlGame#containerIdIn}).
     */
    static Shortcut find(Context ctx, File card) {
        for (Container c : new ContainerManager(ctx).getContainers())
            if (sameFolder(c.getDesktopDir(), card.getParentFile())) return find(ctx, c.id, new File(c.getDesktopDir(), card.getName()).getPath());
        return null;
    }

    /**
     * Another app that starts a game may name the app's own files by /data/data, which is /data/user/0 under another name:
     * mounted there, not a link, since Android 11, so that no path tells it.
     */
    static boolean sameFolder(File a, File b) {
        try {
            return a.equals(b) || b != null && Files.isSameFile(a.toPath(), b.toPath());
        } catch (IOException e) { // one of them is gone
            return false;
        }
    }

    /** The game {@code path} names in container {@code containerId}, or null when either is gone. */
    static Shortcut find(Context ctx, int containerId, String path) {
        try {
            Container container = new ContainerManager(ctx).getContainerById(containerId);
            File file = new File(path);
            return container != null && file.isFile() ? new Shortcut(container, file) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
