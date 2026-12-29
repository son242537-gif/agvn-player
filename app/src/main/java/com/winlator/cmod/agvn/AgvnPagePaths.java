/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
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
    /** The Windows user folder is '/' to an Electron game's main script (html-electron-main.js); AppData is there for any page. */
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
     * Windows' file for {@code path}, there or not. Null for one that may not go there: in an app.asar, or in the place of a
     * file of the game that is no save by its name or its folder.
     */
    File of(String path) {
        if ((path + "/").contains("/../")) return null;
        if (user(path)) {
            String[] parts = path.split("/"); // "", AppData, Roaming, the game's name; or "", Documents, the name
            int name = path.startsWith("/AppData/") ? 3 : 2;
            return profile != null && !(parts.length > name && taken.contains(parts[name])) ? new File(profile, path.substring(1)) : null;
        }
        if (AgvnAsar.archiveOf(new File(root(path), in(path))) != null) return null;
        File there = there(path);
        if (there == null) return new File(root(path), in(path).substring(1));
        if (!there.isFile() || !SAVE.matcher(in(path)).matches()) return null;
        // packed with the pages: on Windows the game writes beside its exe
        return packed(there) ? new File(root(path), in(path).substring(1)) : there;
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
     * True when one of them stays behind on the way to "Chạy nhẹ" ({@code light}) or to Windows: the other side has another
     * file in its place, which is the game's own for all the app knows.
     */
    boolean leaves(AgvnPageWritten own, boolean light) throws IOException {
        for (String path : own.paths()) {
            if (of(path) != null) continue;
            File there = there(path);
            if (there == null ? !light : !own.same(path, there) && (!light || own.older(path, there))) return true;
        }
        return false;
    }

    /** The game's own file at {@code path}, beside its exe or else among its pages; null for none. */
    private File there(String path) {
        if (user(path)) return null;
        String url = in(path).replace("%", "%25");
        File found = AgvnHtmlFs.walk(root(path), url);
        return found != null || pc(path) ? found : AgvnHtmlFs.walk(pages, url);
    }

    /** True when the page finds {@code file}, Windows' for {@code path}, by itself: not in the user folder, nor behind one of its pages'. */
    boolean reads(String path, File file) {
        return pc(path) || !user(path) && file.equals(AgvnHtmlFs.find(pages, path.replace("%", "%25")));
    }

    private boolean packed(File file) {
        return !root("").equals(pages) && file.getPath().startsWith(pages.getPath() + File.separator);
    }

    private boolean user(String path) {
        return path.startsWith("/AppData/") || electron && USER.matcher(path).matches();
    }

    private static boolean pc(String path) {
        return path.startsWith(AgvnElectronFiles.PREFIX + "/");
    }

    private static String in(String path) {
        return pc(path) ? path.substring(AgvnElectronFiles.PREFIX.length()) : path;
    }

    private File root(String path) {
        return pc(path) ? gameDir : AgvnWebPackPlace.savesIn(pages);
    }
}
