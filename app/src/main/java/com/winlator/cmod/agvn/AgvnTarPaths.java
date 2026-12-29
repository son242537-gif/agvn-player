/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Keeps the entries of one archive in the folder it is unpacked to ({@link com.winlator.cmod.core.TarCompressorUtils}).
 * An entry that climbs out with "..", or that is written through a link the same archive made to a place outside, stops
 * the archive: such a package is broken, or made to write over the app's own files. A link that only points outside is
 * left alone: the app's own system has three (libc.so → /system/lib64/libc.so), and every Windows folder one (z: → /).
 * None of the 20,575 entries that come with the app is stopped by this (29/12/2026). Pure Java.
 */
public final class AgvnTarPaths {
    /** Links followed for one entry; more is a circle. Linux gives up at the same number. */
    private static final int MAX_LINKS = 40;
    private final File folder;
    /** The links of this archive so far: where each really lies in the folder, and what it points to. */
    private final Map<String, String> links = new HashMap<>();

    public AgvnTarPaths(File folder) {
        this.folder = folder;
    }

    /** The file of the entry {@code name}; {@code link}: what it points to when it is a symbolic link, else null. */
    public File file(String name, String link) throws IOException {
        String place = place(name, link == null);
        if (place == null) throw new IOException("the archive writes outside its folder: " + name);
        if (link != null) links.put(place, link);
        return new File(folder, name);
    }

    /**
     * Where {@code path} really lies once this archive's links are followed; null when that is outside the folder.
     * {@code last}: its last part is followed too, as writing a file does; making a link there replaces it instead.
     */
    private String place(String path, boolean last) {
        ArrayDeque<String> todo = new ArrayDeque<>(Arrays.asList(path.split("/")));
        ArrayList<String> place = new ArrayList<>();
        int followed = 0;
        while (!todo.isEmpty()) {
            String part = todo.poll();
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..")) {
                if (place.isEmpty()) return null;
                place.remove(place.size() - 1);
                continue;
            }
            place.add(part);
            if (links.isEmpty() || (todo.isEmpty() && !last)) continue;
            String target = links.get(String.join("/", place));
            if (target == null) continue;
            if (target.startsWith("/") || ++followed > MAX_LINKS) return null;
            place.remove(place.size() - 1);
            String[] parts = target.split("/");
            for (int i = parts.length - 1; i >= 0; i--) todo.push(parts[i]);
        }
        return String.join("/", place);
    }
}
