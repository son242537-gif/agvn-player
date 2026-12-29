/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Where Windows has the files a page game's scripts write with Node's fs, by the paths they have for them on "Chạy nhẹ":
 * in the Windows user folder, or beside the exe, also of a game whose pages the app unpacked ({@link AgvnWebPackPlace}).
 * For {@link AgvnWindowsPageSaves}.
 */
final class AgvnPagePaths {
    /** The Windows user folder is '/' to a page (os.homedir()) and to an Electron game's main script, as the game's is. */
    private static final Pattern USER = Pattern.compile("/(?:Desktop|Documents|Downloads|Music|Pictures|Saved Games|Videos)/.*");
    /** In a save folder, or a save by its own name; a script or a page of the game is none. */
    private static final Pattern SAVE = Pattern.compile("(?i)(?!.*\\.(?:js|css|html?)$)/(?:(?:.*/)?(?:user)?sav[^/]*/.*|.*sav[^/]*)");

    private final File gameDir, pages, profile;
    private final boolean electron;
    private final Set<String> taken;

    /** {@code pages}: the folder of the first page; {@code taken}: the names whose folders may be another game's. */
    AgvnPagePaths(File gameDir, File pages, File profile, boolean electron, Set<String> taken) {
        this.gameDir = gameDir;
        this.pages = pages;
        this.profile = profile;
        this.electron = electron;
        this.taken = taken;
    }

    /**
     * Windows' file for {@code path}, there or not. Null for one that may not go there, in the place of a file of the game
     * that is no save by its name or its folder, and for one that may be meant for more than one place: the page knows the
     * user folder, the exe's and its own all as '/'.
     */
    File of(String path) {
        String[] parts = path.split("/"); // "", then a folder or the file
        if ((path + "/").contains("/../") || parts.length < 2) return null;
        if (pc(path)) return AgvnAsar.archiveOf(new File(gameDir, in(path))) == null ? save(gameDir, in(path)) : null;
        boolean data = path.startsWith("/AppData/"), ours = there("/" + parts[1]) != null || find(gameDir, "/" + parts[1]) != null;
        if (data || USER.matcher(path).matches() || !ours && profile != null && new File(profile, parts[1]).exists()) {
            if (profile == null || !data && ours) return null;
            for (int i = 1; i < Math.min(parts.length, 4); i++) if (taken.contains(parts[i])) return null; // AppData/Roaming/<name>
            return at(profile, path);
        }
        if (parts[1].startsWith(".")) return null; // mostly in the user folder
        File root = AgvnWebPackPlace.savesIn(pages);
        if (root.equals(gameDir)) return save(root, path);
        // what Windows has already tells whether the game goes by its page's folder or by the exe's (process.cwd(), execPath)
        for (String known : new String[]{path, "/" + parts[1]}) {
            boolean page = there(known) != null, exe = find(gameDir, known) != null;
            if (page != exe) return save(exe ? gameDir : root, path);
        }
        return electron ? null : save(root, path); // an app.asar takes none, and beside resources/app both are common
    }

    private File save(File root, String path) {
        File there = root.equals(AgvnWebPackPlace.savesIn(pages)) ? there(path) : find(root, path);
        // one packed with the pages: on Windows the game writes beside its exe
        return there == null || there.isFile() && SAVE.matcher(path).matches() ? at(root, path) : null;
    }

    /** {@code path} in {@code root}, by the names of what is there in any case, as Windows finds it. */
    private static File at(File root, String path) {
        File out = root;
        for (String part : path.split("/")) {
            if (part.isEmpty() || part.equals(".")) continue;
            File exact = new File(out, part), other = exact.exists() ? null : AgvnHtmlNames.find(out, part);
            out = other != null ? other : exact;
        }
        return out;
    }

    private static File find(File root, String path) {
        return AgvnHtmlFs.walk(root, path.replace("%", "%25"));
    }

    /** Those of the files the page wrote that have a place on Windows, by their paths. */
    Map<String, File> of(AgvnPageWritten own) throws IOException {
        Map<String, File> out = new LinkedHashMap<>();
        for (String path : own.paths()) {
            File to = of(path);
            if (to != null) out.put(path, to);
        }
        return out;
    }

    /**
     * True when one of them stays behind on the way to "Chạy nhẹ" ({@code light}) or to Windows: it may be meant for more
     * than one place, or another file is there, which is the game's own for all the app knows.
     */
    boolean leaves(AgvnPageWritten own, boolean light) throws IOException {
        for (String path : own.paths()) {
            if (of(path) != null) continue;
            boolean same = false, older = false;
            for (File there : pc(path) ? Collections.singletonList(find(gameDir, in(path)))
                    : Arrays.asList(there(path), find(gameDir, path), profile != null ? find(profile, path) : null)) {
                if (there == null) continue;
                boolean one = own.same(path, there);
                same |= one;
                older |= !one && own.older(path, there);
            }
            if (light ? older : !same) return true;
        }
        return false;
    }

    /** The game's own file or folder at {@code path} among its pages, or where those packed in its exe are on Windows. */
    private File there(String path) {
        File found = find(AgvnWebPackPlace.savesIn(pages), path);
        return found != null ? found : find(pages, path);
    }

    /** True when the page finds {@code file}, Windows' for {@code path}, by itself: not in another folder, nor behind one of its pages'. */
    boolean reads(String path, File file) {
        return pc(path) || file.equals(AgvnHtmlFs.find(pages, path.replace("%", "%25")));
    }

    private static boolean pc(String path) {
        return path.startsWith(AgvnElectronFiles.PREFIX + "/");
    }

    private static String in(String path) {
        return path.substring(AgvnElectronFiles.PREFIX.length());
    }
}
