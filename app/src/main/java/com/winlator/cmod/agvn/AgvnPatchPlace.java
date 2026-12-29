/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Where the files of an unpacked patch go in a game's folder. Patches are packed in every way: as the game's folder, as
 * the one folder in it they change, in a folder of their own beside a readme. The files of the same name tell, then the
 * folders the game has; names that differ in case only are the same name, as on Windows. Pure Java
 * (JVM-testable); slow, off the main thread.
 */
final class AgvnPatchPlace {
    /** Folders of the game looked into, and how deep: "Game_Data/StreamingAssets/aa" is the deepest seen. */
    private static final int FOLDERS = 600, DEPTH = 3;
    /** What comes with a patch for the player to read: it tells nothing of the place. */
    private static final Set<String> NOTES = new HashSet<>(Arrays.asList("txt", "md", "url", "nfo", "rtf", "pdf", "docx"));

    /** The folder in the game's folder, "/" between names; "" for the game's own. */
    final String into;
    /** By their path in the game's folder: the files of the patch. */
    final Map<String, File> files = new LinkedHashMap<>();
    /** Those of {@link #files} the game has already. */
    final Set<String> replaced = new TreeSet<>();

    private AgvnPatchPlace(String into) {
        this.into = into;
    }

    /** {@code top}: the name of the folder {@code patch} was in its archive ({@link AgvnUnpack.Result#top}), or null. */
    static AgvnPatchPlace find(File game, File patch, String top) {
        Names names = new Names(game);
        File from = patch;
        String name = top;
        while (true) {
            AgvnPatchPlace found = in(names, from, name);
            if (found != null) return found;
            // its folders are the game's: no deeper, where a translation's script.rpy would pass for the game's own
            String home = home(names, from, name);
            if (home != null) return at(names, from, home);
            File only = onlyFolder(from);
            if (only == null) break;
            from = only;
            name = only.getName();
        }
        // nothing of it is in the game: all of it is new
        return at(names, patch, "");
    }

    /** The folder of the game that {@code from} is, or whose folders it has: its own, or game/ of Ren'Py; null for none. */
    private static String home(Names names, File from, String name) {
        for (String base : new String[]{"", names.folder("", "game")}) {
            if (base == null) break;
            String own = name != null ? names.folder(base, name) : null;
            int here = shared(names, from, base);
            if (own != null && shared(names, from, own) >= here) return own;
            if (here > 0) return base;
        }
        return null;
    }

    /** How many folders of {@code from} the game has in {@code dir}. */
    private static int shared(Names names, File from, String dir) {
        File[] folders = from.listFiles(f -> f.isDirectory() && !AgvnFilePaste.isLink(f) && names.folder(dir, f.getName()) != null);
        return folders != null ? folders.length : 0;
    }

    /** The folder of the game that has files of {@code from}; null for none. */
    private static AgvnPatchPlace in(Names names, File from, String name) {
        AgvnPatchPlace root = at(names, from, ""), best = root;
        String folder = name != null ? names.actual("", name) : null;
        if (folder != null) {
            AgvnPatchPlace own = at(names, from, folder);
            if (own.known() > best.known()) best = own;
        }
        if (best.known() > 0) return best.onlySaves() ? inPages(names, from, best) : best;
        File[] tops = from.listFiles(f -> !isNote(f.getName()) && !f.getName().equals(AgvnUnpack.NOMEDIA));
        if (tops == null || tops.length == 0) return null;
        Deque<String> open = new ArrayDeque<>(names.folders(""));
        for (int seen = 0; !open.isEmpty() && seen < FOLDERS; seen++) {
            String dir = open.poll();
            int same = 0;
            for (File f : tops) if (names.actual(dir, f.getName()) != null) same++;
            if (same * 2 >= tops.length) { // a name or two in common is chance
                AgvnPatchPlace here = at(names, from, dir);
                if (here.known() > best.known()) best = here;
            }
            if (dir.split("/").length < DEPTH) open.addAll(names.folders(dir));
        }
        return best.known() > 0 ? best : null;
    }

    /** Of {@code from} the game has only {@code saves} in its own folder: the rest may be in the pages the app unpacked ({@link AgvnWebPack}). */
    private static AgvnPatchPlace inPages(Names names, File from, AgvnPatchPlace saves) {
        String pages = names.folder("", AgvnWebPack.FOLDER), into = pages == null || saves.into.isEmpty() ? pages : names.folder(pages, saves.into);
        AgvnPatchPlace place = into != null ? at(names, from, into) : saves;
        return place.onlySaves() ? saves : place;
    }

    private static AgvnPatchPlace at(Names names, File from, String into) {
        AgvnPatchPlace place = new AgvnPatchPlace(into);
        place.add(names, from, into, true);
        return place;
    }

    /** {@code dir}: where the content of {@code from} goes. */
    private void add(Names names, File from, String dir, boolean first) {
        File[] children = from.listFiles();
        if (children == null) return;
        Arrays.sort(children);
        for (File child : children) {
            if (AgvnFilePaste.isLink(child) || first && child.getName().equals(AgvnUnpack.NOMEDIA)) continue; // the app's own
            String there = names.actual(dir, child.getName());
            String path = there != null ? there : join(dir, child.getName());
            if (child.isDirectory()) {
                add(names, child, path, false);
            } else {
                files.put(path, child);
                if (there != null) replaced.add(path);
            }
        }
    }

    /** How many files of the patch the game has, but for those to read. */
    private int known() {
        int n = 0;
        for (String path : replaced) if (!isNote(path)) n++;
        return n;
    }

    /** The files the game has already are saves of an RPG Maker MV or MZ game, if any. */
    private boolean onlySaves() {
        for (String path : replaced) if (!isNote(path) && !path.matches("(?i)(" + AgvnWebPack.FOLDER + "/)?(www/)?save/.*")) return false;
        return true;
    }

    /** The one folder of {@code dir}, with nothing beside it but something to read. */
    private static File onlyFolder(File dir) {
        File only = null;
        File[] children = dir.listFiles();
        if (children != null) for (File child : children) {
            if (child.isDirectory() && only == null) only = child;
            else if (child.isDirectory() || !isNote(child.getName()) && !child.getName().equals(AgvnUnpack.NOMEDIA)) return null;
        }
        return only;
    }

    private static boolean isNote(String name) {
        return NOTES.contains(name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT));
    }

    private static String join(String dir, String name) {
        return dir.isEmpty() ? name : dir + "/" + name;
    }

    /** The names in the game's folders, each folder read once. */
    private static final class Names {
        private final File game;
        private final Map<String, Map<String, String>> read = new HashMap<>();

        Names(File game) {
            this.game = game;
        }

        /** The path of {@code name} in {@code dir} as the game writes it; null when it is not there. */
        String actual(String dir, String name) {
            Map<String, String> names = read.computeIfAbsent(dir, d -> {
                Map<String, String> found = new HashMap<>();
                String[] list = new File(game, d).list();
                if (list != null) for (String n : list) found.put(n.toLowerCase(Locale.ROOT), n);
                return found;
            });
            String there = names.get(name.toLowerCase(Locale.ROOT));
            return there != null ? join(dir, there) : null;
        }

        /** As {@link #actual}, for a folder. Ren'Py's translations go to game/tl, also when the game had none so far. */
        String folder(String dir, String name) {
            String there = actual(dir, name);
            if (there != null) return new File(game, there).isDirectory() ? there : null;
            return dir.equalsIgnoreCase("game") && name.equalsIgnoreCase("tl") ? join(dir, "tl") : null;
        }

        /** The folders in {@code dir}, but for hidden ones and links. */
        List<String> folders(String dir) {
            List<String> out = new ArrayList<>();
            File[] list = new File(game, dir).listFiles(f -> !f.getName().startsWith(".") && f.isDirectory() && !AgvnFilePaste.isLink(f));
            if (list != null) for (File f : list) out.add(join(dir, f.getName()));
            Collections.sort(out);
            return out;
        }
    }
}
