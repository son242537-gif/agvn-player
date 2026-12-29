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
import java.util.regex.Pattern;

/** The folder of a game's old version: whether it may be deleted, and its saves kept before ({@link AgvnOldVersion}). Pure Java. */
final class AgvnOldFolder {
    /** What games call the folder of their saves, and loose ones: also where the app knows no place, for here one missed is lost. */
    private static final Pattern FOLDER = Pattern.compile("(?i)((my|game|player)[ _-]?)?sav(e([ _-]?(data|games?|files?|slots?|[ds]))?)?\\d*|user[ _-]?data");
    private static final Pattern FILES = Pattern.compile("(?i).*\\.sav(e)?|save[ _-]?\\d+\\..*");
    private static final int DEPTH = 3;

    /** Where the old version's saves are, as far as the app can tell. */
    enum Where {INSIDE, ELSEWHERE, NOWHERE}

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

    /** {@code known}, and what else in {@code folder} is called saves: the app knows no place there for most engines. */
    static List<AgvnSaveLocations.Location> places(List<AgvnSaveLocations.Location> known, File folder) {
        List<AgvnSaveLocations.Location> out = new ArrayList<>(known);
        collect(folder, "game", DEPTH, out);
        return out;
    }

    private static void collect(File dir, String zipPath, int depthLeft, List<AgvnSaveLocations.Location> out) {
        boolean loose = false;
        for (File f : AgvnRgssGame.list(dir)) {
            if (Files.isSymbolicLink(f.toPath())) continue;
            String name = f.getName(), below = zipPath + "/" + name;
            if (!f.isDirectory()) loose |= FILES.matcher(name).matches();
            else if (FOLDER.matcher(name).matches()) add(out, new AgvnSaveLocations.Location(f, below, null));
            else if (depthLeft > 0) collect(f, below, depthLeft - 1, out);
        }
        if (!loose) return;
        Pattern files = FILES;
        for (AgvnSaveLocations.Location p : out) // not twice: a zip takes no name a second time
            if (p.files != null && path(p.dir).equals(path(dir))) files = Pattern.compile("(?!(?:" + p.files + ")$)(?:" + FILES + ")");
        add(out, new AgvnSaveLocations.Location(dir, zipPath, files));
    }

    private static void add(List<AgvnSaveLocations.Location> out, AgvnSaveLocations.Location place) {
        for (AgvnSaveLocations.Location p : out) if (p.files == null && path(place.dir).startsWith(path(p.dir))) return;
        out.add(place);
    }

    /** NOWHERE: not one save was found, so the only ones may well be in {@code folder}, under a name nobody knows. */
    static Where where(List<AgvnSaveLocations.Location> places, File folder) throws IOException {
        Where found = Where.NOWHERE;
        for (AgvnSaveLocations.Location place : places) for (File f : AgvnSaveCopy.files(place)) {
            if (path(f).startsWith(path(folder))) return Where.INSIDE;
            if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".log")) found = Where.ELSEWHERE; // Unity writes one there in any case
        }
        return found;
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
