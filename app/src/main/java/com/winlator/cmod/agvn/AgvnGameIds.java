/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.preference.PreferenceManager;

import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * The name "Chạy nhẹ" keeps a game's data under when it is not in the game's own folder: the storage of a web page
 * ({@link AgvnHtmlGame#hostFor}) and a Ren'Py game's folder in AGVN-Player, where Ren'Py 6 and 7 games save
 * ({@link AgvnRenpyGame#publicDir}). It is the name of the game's folder, so a folder moved to a memory card still finds
 * its saves. But two games in folders of one name ("game", "win-unpacked": what many archives unpack to) had one place,
 * and each wrote over the other's saves. Now a game added while another folder of its name is there gets a name of its
 * own, "game-1a2b3c4d".
 *
 * <p>A game that has a name keeps it, or its saves would be gone from it: those the library had before this stay as they
 * are, two of one name too. {@link #FILE} in AGVN-Player says which folder has which name and forgets none when a game
 * leaves the library: the same folder added again finds its saves. A name of its own is also written into the game's
 * folder ({@link #MARK}), and goes with it where it is moved. Pure Java but {@link #added} and {@link #libraryOnce}.
 */
public final class AgvnGameIds {
    private static final String TAG = "AGVN", PREF_DONE = "agvn_game_ids_library";
    /** In AGVN-Player, a line for each folder: the name, a tab, the folder. */
    static final String FILE = "game-ids.txt";
    /** In the folder of a game with a name of its own: that name. */
    static final String MARK = "agvn-id.txt";
    /** A name of its own, which becomes a folder's: nothing else in a file anyone can write is taken for one. */
    private static final Pattern OWN = Pattern.compile("[^/\\\\:*?\"<>|\\p{Cntrl}]+-[0-9a-f]{8}");
    /** Games that run as a page or on Ren'Py, or may once the player asks for it; "": an entry that does not say. */
    static final List<String> ENGINES = Arrays.asList("RENPY", "RPGMAKER_MV", "TYRANO", "UNKNOWN", "");

    private AgvnGameIds() {}

    /** The name the game in {@code gameDir} keeps its data under; {@code agvnPlayer}: the folder AGVN-Player. */
    static String of(File agvnPlayer, File gameDir) {
        String name = read(agvnPlayer).get(AgvnGameScanner.canonical(gameDir));
        return name != null ? name : says(gameDir);
    }

    /** At the app's start, once: the games already in the library are noted, so they are known when they leave it. */
    public static void libraryOnce(Context context) {
        Context ctx = context.getApplicationContext();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx);
        if (prefs.getBoolean(PREF_DONE, false)) return;
        new Thread(() -> {
            try {
                if (!AgvnGameImporter.storageBlocked() && keep(agvnPlayer(), library(ctx)))
                    prefs.edit().putBoolean(PREF_DONE, true).apply();
            } catch (RuntimeException e) {
                Log.w(TAG, "the folders of the library not noted", e);
            }
        }, "AgvnGameIds").start();
    }

    /** At "Thêm game", off the main thread and before the game has its entry in the library. */
    static void added(Context ctx, File gameDir, GameExeResolver.Engine engine) {
        if (!ENGINES.contains(engine.name())) return;
        try {
            keep(agvnPlayer(), library(ctx));
            choose(agvnPlayer(), root(gameDir));
        } catch (RuntimeException e) {
            Log.w(TAG, "no name chosen for " + gameDir, e);
        }
    }

    /** {@code dirs}, games of the library, keep the names they have, one name for two of them too. */
    static synchronized boolean keep(File agvnPlayer, List<File> dirs) {
        Map<String, String> known = read(agvnPlayer);
        for (File dir : dirs) known.putIfAbsent(AgvnGameScanner.canonical(dir), says(dir));
        return write(agvnPlayer, known);
    }

    /**
     * {@code from} is {@code to} now ({@link AgvnFollowGames}), with the games of {@code dirs} in it: they keep their names,
     * and another game put where one of them was does not get it.
     */
    static synchronized void moved(File agvnPlayer, File from, File to, Collection<File> dirs) {
        Map<String, String> known = read(agvnPlayer);
        for (String was : new ArrayList<>(known.keySet())) {
            String is = AgvnFollowGames.path(was, from, to);
            if (is != null) known.put(AgvnGameScanner.canonical(new File(is)), known.remove(was));
        }
        for (File dir : dirs) known.merge(AgvnGameScanner.canonical(dir), says(dir), (had, says) -> OWN.matcher(had).matches() ? had : says);
        if (!write(agvnPlayer, known)) Log.w(TAG, "names not noted for " + to);
    }

    /** The name for {@code gameDir}, being added: the one it had, else its folder's unless another folder has that. */
    static synchronized String choose(File agvnPlayer, File gameDir) {
        Map<String, String> known = read(agvnPlayer);
        String path = AgvnGameScanner.canonical(gameDir), had = known.remove(path);
        String plain = gameDir.getName(), name = says(gameDir);
        // MARK goes first: the folder may have been moved to where another was. In a copy of the folder it says nothing
        if (name.equalsIgnoreCase(plain) || taken(known, name)) name = had != null ? had : plain;
        if (had == null || !name.equalsIgnoreCase(plain)) // two that had one name before this keep it
            for (int n = path.hashCode(); taken(known, name); n++) name = plain + String.format(Locale.ROOT, "-%08x", n);
        known.put(path, name);
        if (!write(agvnPlayer, known)) Log.w(TAG, name + " not noted for " + gameDir);
        if (!name.equalsIgnoreCase(says(gameDir)) && !FileUtils.writeString(new File(gameDir, MARK), name))
            Log.w(TAG, name + " not written into " + gameDir);
        return name;
    }

    /** The name {@code dir} itself says: its {@link #MARK}'s, else its own, or what it was called before. */
    private static String says(File dir) {
        String mark = FileUtils.readString(new File(dir, MARK)).trim();
        return OWN.matcher(mark).matches() ? mark : AgvnPageName.of(dir);
    }

    private static boolean taken(Map<String, String> known, String name) {
        for (Map.Entry<String, String> e : known.entrySet())
            if (e.getValue().equalsIgnoreCase(name) && !gone(new File(e.getKey()))) return true;
        return false;
    }

    /** True for a folder that was moved or deleted, not for one on a memory card that is out. */
    static boolean gone(File dir) {
        String[] parts = dir.getPath().replace('\\', '/').split("/"); // "", "storage", "1234-5678", …
        return !dir.exists() && !(parts.length > 2 && parts[1].equals("storage") && !new File("/storage/" + parts[2]).exists());
    }

    /** The folder {@link AgvnHtmlGame#hostFor} takes the name of, for one added by its www/. */
    private static File root(File gameDir) {
        return AgvnLightGame.folderOf(new File(gameDir, "index.html"));
    }

    private static List<File> library(Context ctx) {
        List<File> dirs = new ArrayList<>();
        for (Shortcut s : new ContainerManager(ctx).loadShortcuts()) {
            File dir = ENGINES.contains(s.getExtra(AgvnGameImporter.EXTRA_ENGINE)) ? AgvnImportTwin.folderOf(s) : null;
            if (dir != null) dirs.add(root(dir));
        }
        return dirs;
    }

    private static File agvnPlayer() {
        return new File(SettingsFragment.DEFAULT_WINLATOR_PATH);
    }

    /** Folder to name; the phone's storage tells no upper from lower case. */
    private static Map<String, String> read(File agvnPlayer) {
        Map<String, String> known = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String line : FileUtils.readString(new File(agvnPlayer, FILE)).split("\n")) {
            int tab = line.indexOf('\t');
            if (tab <= 0) continue;
            String name = line.substring(0, tab), dir = line.substring(tab + 1);
            if (name.equalsIgnoreCase(AgvnPageName.of(new File(dir))) || OWN.matcher(name).matches()) known.put(dir, name);
        }
        return known;
    }

    private static boolean write(File agvnPlayer, Map<String, String> known) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, String> e : known.entrySet()) out.append(e.getValue()).append('\t').append(e.getKey()).append('\n');
        agvnPlayer.mkdirs();
        return known.isEmpty() || AgvnLibraryFile.write(new File(agvnPlayer, FILE), out.toString());
    }
}
