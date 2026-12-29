/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** The folder of a game's old version: whether it may be deleted, and its saves kept before ({@link AgvnOldVersion}). Pure Java. */
final class AgvnOldFolder {
    private AgvnOldFolder() {}

    /**
     * True when {@code dir}, a folder below one of {@code volumes}, holds one game and nothing else the app knows of: it is
     * no Download or Games, has no photos of the player's, and neither holds nor lies in one of {@code others}.
     */
    static boolean alone(File dir, List<File> others, List<File> volumes) {
        if (dir == null || !dir.isDirectory() || Files.isSymbolicLink(dir.toPath())) return false;
        String path = path(dir), inside = null;
        for (File volume : volumes) if (path.startsWith(path(volume))) inside = path.substring(path(volume).length());
        if (inside == null || inside.isEmpty() || AgvnNoMedia.shared(dir) || !AgvnNoMedia.own(inside) || AgvnNoMedia.personal(dir, 1))
            return false;
        for (File other : others) if (other != null && (path.startsWith(path(other)) || path(other).startsWith(path))) return false;
        return true;
    }

    /** As the phone's storage tells names apart, not by their case; with "/" at the end, so "Game" is not in "Game 2". */
    private static String path(File f) {
        return AgvnGameScanner.canonical(f).replace(File.separatorChar, '/').toLowerCase(Locale.ROOT) + "/";
    }

    /** What {@code dir} takes, in bytes. */
    static long size(File dir) {
        long sum = 0;
        for (File f : AgvnRgssGame.list(dir))
            if (!Files.isSymbolicLink(f.toPath())) sum += f.isDirectory() ? size(f) : f.length();
        return sum;
    }

    /** The saves of {@code places} in {@code folder}, zipped in {@code to}; null when there are none, an error when not whole. */
    static File keepSaves(List<AgvnSaveLocations.Location> places, File folder, File to, String name) throws IOException {
        List<AgvnSaveLocations.Location> in = new ArrayList<>();
        for (AgvnSaveLocations.Location place : places)
            if (path(place.dir).startsWith(path(folder)) && !AgvnSaveCopy.files(place).isEmpty()) in.add(place);
        if (in.isEmpty()) return null;
        to.mkdirs();
        File zip = new File(to, to.getName() + "_save_" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date()) + ".zip");
        if (AgvnSaveTransfer.export(in, Collections.emptyList(), name, zip) == 0) throw new IOException("no saves in " + zip);
        return zip;
    }
}
