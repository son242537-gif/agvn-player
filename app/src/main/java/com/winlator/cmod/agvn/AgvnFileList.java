/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The list of a game's files that came with it: a .sha256 as sha256sum writes it, "<hash>  <path>" or "<hash> *<path>"
 * on a line. It lies beside the game's folder and is called as that is ("Hoa.sha256" next to "Hoa"), or names that
 * folder in its paths ("Hoa/Game.exe"), or lies in the folder itself. Any other list is another game's: games of one
 * engine have files of the same names. One called as a file beside it ("Hoa.zip.sha256") is of that file alone. Pure
 * Java (JVM-testable).
 */
final class AgvnFileList {
    static final String EXTENSION = ".sha256";
    /** No list is bigger: 12,000 files take 1 MB. */
    private static final long MAX_BYTES = 32L << 20;
    /** Looked for in the game's folder and this many above it: the exe may lie deeper than the game's top folder. */
    private static final int ABOVE = 2;
    private static final Pattern LINE = Pattern.compile("\\\\?([0-9a-fA-F]{64})[ \\t]+\\*?(.+)");

    /** The folder the paths start from. */
    final File dir;
    /** Path → SHA-256 in lower case, in the list's order. */
    final Map<String, String> files;
    /** How many of the files are there. */
    private final int there;

    private AgvnFileList(File dir, Map<String, String> files) {
        this.dir = dir;
        this.files = files;
        int found = 0;
        for (String path : files.keySet()) if (new File(dir, path).isFile()) found++;
        there = found;
    }

    /** The list of the game in {@code game}, the nearest one; null for none. Slow: off the main thread. */
    static AgvnFileList find(File game) {
        File top = game, at = game;
        for (int above = 0; above <= ABOVE && at != null; above++) {
            File[] lists = at.listFiles((d, name) -> name.toLowerCase(Locale.ROOT).endsWith(EXTENSION)
                    && !new File(d, name.substring(0, name.length() - EXTENSION.length())).isFile());
            AgvnFileList best = null;
            if (lists != null) {
                Arrays.sort(lists);
                for (File list : lists) {
                    AgvnFileList one = of(read(list), top, above == 0 || list.getName().equalsIgnoreCase(top.getName() + EXTENSION));
                    if (one.there > (best != null ? best.there : 0)) best = one;
                }
            }
            if (best != null) return best;
            top = at;
            at = at.getParentFile();
        }
        return null;
    }

    /** What a list says of the files in {@code top}. {@code own}: it is this game's by its place or its name. */
    private static AgvnFileList of(Map<String, String> all, File top, boolean own) {
        AgvnFileList named = new AgvnFileList(top, below(all, top.getName()));
        if (named.there > 0 || !own || all.isEmpty()) return named;
        // its paths start in the game's folder, or at a folder with the name the game had where the list was made
        String first = all.keySet().iterator().next();
        AgvnFileList bare = new AgvnFileList(top, all);
        AgvnFileList renamed = new AgvnFileList(top, below(all, first.substring(0, Math.max(0, first.indexOf('/')))));
        return renamed.there > bare.there ? renamed : bare;
    }

    /** Those in the folder {@code name}, by their paths in it. */
    private static Map<String, String> below(Map<String, String> all, String name) {
        Map<String, String> out = new LinkedHashMap<>();
        String start = name + "/";
        for (Map.Entry<String, String> e : all.entrySet())
            if (e.getKey().regionMatches(true, 0, start, 0, start.length())) out.put(e.getKey().substring(start.length()), e.getValue());
        return out;
    }

    /** Path → hash; empty for what is no such list. A path that would leave the folder is left out. */
    static Map<String, String> read(File list) {
        Map<String, String> out = new LinkedHashMap<>();
        if (list.length() > MAX_BYTES) return out;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(list), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                Matcher m = LINE.matcher(line.startsWith("\uFEFF") ? line.substring(1) : line);
                String path = m.matches() ? AgvnArchiveNames.clean(m.group(2)) : null;
                if (path != null) out.put(path, m.group(1).toLowerCase(Locale.ROOT));
            }
        } catch (IOException e) { // gone meanwhile, or not readable: nothing to compare with
            out.clear();
        }
        return out;
    }
}
