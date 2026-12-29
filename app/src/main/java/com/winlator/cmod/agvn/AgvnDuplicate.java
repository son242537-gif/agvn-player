/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * "Nhân bản": a second card of a game, called "name (2)" and with an id of its own. It was written under the same name
 * and id: over the game itself in the same environment, where it said it was done and had made nothing, and in another
 * one as a twin, so that removing either turned off the home-screen icon of both, and both had one play time.
 */
public final class AgvnDuplicate {
    private static final String TAG = "AGVN";
    /**
     * What a copy does not take over: the id, when it was played, a move not done yet, and the mark that a key set is
     * the game's own. The copy shows the same keys, and gets a set itself when they are edited ({@link AgvnControlsFork}).
     */
    static final Set<String> NOT_COPIED = notCopied();

    private AgvnDuplicate() {}

    private static Set<String> notCopied() {
        Set<String> keys = new HashSet<>(AgvnChangeEnvironment.PENDING);
        keys.addAll(Arrays.asList("uuid", "lastRunAt", AgvnControlsFork.EXTRA_OWN));
        return keys;
    }

    /** Makes a copy of {@code s} in {@code target} and says what it is called; then {@code done}. */
    public static void start(Activity a, Shortcut s, Container target, Runnable done) {
        if (target.id != s.container.id && AgvnChangeEnvironment.installedIn(s, s.container)) {
            AgvnChangeEnvironment.message(a, a.getString(R.string.agvn_nc_lib_installed_there, s.container.getName()));
            return;
        }
        AgvnChangeEnvironment.ifItRunsThere(a, s, target, R.string.agvn_nc_net_copy_anyway, () -> copy(a, s, target, done));
    }

    private static void copy(Activity a, Shortcut s, Container target, Runnable done) {
        new Thread(() -> {
            Shortcut copy = null;
            try {
                copy = copy(s, target, AgvnCardFiles.names(desktops(a)));
            } catch (RuntimeException e) {
                Log.w(TAG, "game not duplicated", e);
            }
            String said = copy != null ? a.getString(R.string.agvn_ui_library_cloned, copy.name)
                    : a.getString(R.string.agvn_nc_lib_copy_failed);
            a.runOnUiThread(() -> {
                Toast.makeText(a, said, Toast.LENGTH_LONG).show();
                done.run();
            });
        }, "AgvnDuplicate").start();
    }

    private static Shortcut copy(Shortcut s, Container target, Set<String> taken) {
        if (!s.file.isFile()) return null;
        File to = new File(target.getDesktopDir(), AgvnCardFiles.copyName(s.name, taken) + ".desktop");
        to.getParentFile().mkdirs();
        s.saveData(); // so the card's file holds all of it
        if (!AgvnCardFiles.write(s.file, to, target.id, NOT_COPIED)) return null;
        if (target.id != s.container.id && s.iconFile != null && s.iconFile.isFile())
            FileUtils.copy(s.iconFile, new File(target.getIconsDir(64), s.iconFile.getName()));
        return ownCard(target, to, s.name);
    }

    /** The card {@code file}, written from the one called {@code from}: with an id, pictures and a profile of its own. */
    private static Shortcut ownCard(Container container, File file, String from) {
        File root = new File(SettingsFragment.DEFAULT_WINLATOR_PATH);
        String name = FileUtils.getBasename(file.getPath());
        AgvnNamedFiles.carry(root, from, name, true);
        Shortcut card = new Shortcut(container, file);
        File profile = AgvnNamedFiles.profile(root, name);
        if (!card.getExtra(AgvnGameImporter.EXTRA_PROFILE_PATH).isEmpty() && profile.isFile())
            card.putExtra(AgvnGameImporter.EXTRA_PROFILE_PATH, profile.getAbsolutePath());
        File cover = new File(card.getExtra("customCoverArtPath"));
        if (cover.isFile()) { // of its own: taking a game's cover off deletes the file
            File copy = new File(container.getRootDir(), "app_data/cover_arts/" + name + ".png");
            if (FileUtils.copy(cover, copy)) card.putExtra("customCoverArtPath", copy.getPath());
        }
        return AgvnLibrarySort.added(card, Collections.emptyMap()); // saves it
    }

    /**
     * The games of {@code copy}, an environment just copied from one of {@code others} with all it holds: each becomes
     * a game of its own, as if it had been duplicated there.
     */
    public static void split(Container copy, List<Container> others) {
        File desktop = copy.getDesktopDir();
        Set<String> taken = AgvnCardFiles.names(desktops(others));
        for (String name : new TreeSet<>(AgvnCardFiles.names(desktop))) {
            String own = AgvnCardFiles.copyName(name, taken);
            taken.add(own.toLowerCase(Locale.ROOT));
            try {
                File card = AgvnCardFiles.rename(new File(desktop, name + ".desktop"), own, copy.id, NOT_COPIED);
                if (card != null) ownCard(copy, card, name);
            } catch (RuntimeException e) {
                Log.w(TAG, "stays as it was copied: " + name, e);
            }
        }
    }

    /** True while another card has the id of {@code gone}: a copy made before copies got their own. The icon is its too. */
    public static boolean hasTwin(Context ctx, Shortcut gone) {
        String id = gone.getExtra("uuid");
        return !id.isEmpty() && AgvnCardFiles.hasId(desktops(ctx), id);
    }

    static List<File> desktops(Context ctx) {
        return desktops(new ContainerManager(ctx).getContainers());
    }

    private static List<File> desktops(List<Container> containers) {
        List<File> desktops = new ArrayList<>();
        for (Container c : containers) desktops.add(c.getDesktopDir());
        return desktops;
    }
}
