/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;

/**
 * Writes saves into their places. Each file is written beside its place and its size checked; only when every one is
 * whole do they take their places. FileUtils.copy, which copied saves before, says "copied" also for a file a full phone
 * cut short or one it could not read, and gives every copy the time of the copying, so a game whose "Continue" opens
 * the newest save opened another one than the last played. Here a copy that fails throws and leaves the saves that were
 * there as they were, and each file keeps its time.
 */
public class AgvnSaveCopy implements AutoCloseable {
    /** The end of a save's name while it is written; one left behind by a phone that went off is no save. */
    static final String PART = ".agvn-part";
    /** What an engine writes beside the saves at every start: another one there makes no other save. */
    private static final Pattern LOG = Pattern.compile("(?i).*\\.log|output_log\\.txt");
    /** Between the times of saves put over others ({@link #finish}): the smallest step an SD card (exFAT) keeps. */
    private static final long STEP_MS = 10;

    private static final class Entry {
        final File part, to;
        long time;

        Entry(File part, File to, long time) {
            this.part = part;
            this.to = to;
            this.time = time;
        }
    }

    private final Map<File, Entry> entries = new LinkedHashMap<>();

    /** Every save of {@code place} (not of a folder that is not there), without what a copy cut short left. */
    static List<File> files(AgvnSaveLocations.Location place) throws IOException {
        List<File> out = new ArrayList<>();
        if (place.dir.exists()) list(place, place.dir, out);
        return out;
    }

    private static void list(AgvnSaveLocations.Location place, File dir, List<File> out) throws IOException {
        File[] files = dir.listFiles();
        if (files == null) throw new IOException("cannot read the folder " + dir.getName());
        for (File f : files) {
            if (Files.isSymbolicLink(f.toPath()) || f.getName().endsWith(PART)) continue;
            if (f.isDirectory()) {
                if (place.files == null) list(place, f, out);
            } else if (place.takes(f.getName())) {
                out.add(f);
            }
        }
    }

    /**
     * Every save of {@code place} into the folder {@code to}, but for one that is newer there, or the same. The newest
     * last: a storage may refuse to set times.
     */
    void addAll(AgvnSaveLocations.Location place, File to) throws IOException {
        List<File> files = files(place);
        files.sort(Comparator.comparingLong(File::lastModified));
        int base = place.dir.getPath().length() + 1;
        for (File f : files) {
            File there = new File(to, f.getPath().substring(base));
            long newer = there.isFile() ? there.lastModified() - f.lastModified() : -1;
            if (newer < 0 || newer == 0 && there.length() != f.length()) add(f, there);
        }
    }

    /** {@code from} to {@code to}, with its time. */
    void add(File from, File to) throws IOException {
        long size = from.length(), read;
        try (InputStream in = new FileInputStream(from)) {
            read = add(in, to, from.lastModified());
        }
        if (read != size) throw new IOException(from.getName() + ": " + read + " of " + size + " bytes read");
    }

    /** What {@code in} holds to {@code to}, a save last written at {@code time}; returns its size. */
    long add(InputStream in, File to, long time) throws IOException {
        if (to.isDirectory()) throw new IOException("a folder is in the place of " + to.getName());
        File dir = to.getParentFile();
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create the folder " + dir.getName());
        String name = to.getName(); // at most 255 bytes, for the side file too
        if (name.getBytes(StandardCharsets.UTF_8).length + PART.length() > 255) name = String.valueOf(entries.size());
        Entry twice = entries.get(to); // one save in two of the files picked: the last counts
        File part = twice != null ? twice.part : new File(dir, name + PART);
        entries.put(to, new Entry(part, to, time));
        long size = 0;
        try (FileOutputStream out = open(part)) {
            byte[] buffer = new byte[64 * 1024];
            for (int n; (n = in.read(buffer)) != -1; size += n) out.write(buffer, 0, n);
            if (to.exists()) out.getFD().sync(); // on the disk before the old one goes, should the phone go off
        }
        if (part.length() != size) throw new IOException(to.getName() + ": " + part.length() + " of " + size + " bytes written");
        return size;
    }

    /** How many saves are written, and wait for {@link #finish}. */
    int count() {
        return entries.size();
    }

    /** True when one of them goes to {@code to}. */
    boolean has(File to) throws IOException {
        return entries.containsKey(to.getCanonicalFile());
    }

    /** True when {@link #finish} will put one of them over another, logs aside. */
    boolean replaces() {
        for (File to : entries.keySet()) if (to.exists() && !LOG.matcher(to.getName()).matches()) return true;
        return false;
    }

    /**
     * True when {@link #finish} would change nothing for the game: each save is there already, byte for byte, and no other
     * one of {@code places} is newer, which "Continue" would open instead.
     */
    boolean same(List<AgvnSaveLocations.Location> places) throws IOException {
        long oldest = Long.MAX_VALUE;
        for (Entry e : entries.values()) {
            if (LOG.matcher(e.to.getName()).matches()) continue;
            if (!FileUtils.contentEquals(e.part, e.to)) return false;
            oldest = Math.min(oldest, e.to.lastModified());
        }
        for (AgvnSaveLocations.Location place : places) for (File f : files(place))
            if (f.lastModified() > oldest && !LOG.matcher(f.getName()).matches() && !entries.containsKey(f.getCanonicalFile()))
                return false;
        return entries.isEmpty() || oldest < Long.MAX_VALUE; // nothing but logs is no save
    }

    /** The file a save is written to first; a test makes the disk full here. */
    FileOutputStream open(File part) throws IOException {
        return new FileOutputStream(part);
    }

    /**
     * Puts the files in their places and returns how many. {@code newest}: the game has saves already, so these get times
     * of just now, in their order: a Ren'Py game on Wine keeps each save in two folders and loads the newer of the
     * two, and "Continue" is to open the newest one put back, not one left from before.
     */
    int finish(boolean newest) throws IOException {
        List<Entry> order = new ArrayList<>(entries.values());
        if (newest) {
            order.sort(Comparator.comparingLong(e -> e.time));
            long time = System.currentTimeMillis() - STEP_MS * order.size();
            for (Entry e : order) e.time = time += STEP_MS;
        }
        for (Entry e : order) {
            if (e.time > 0) e.part.setLastModified(e.time);
            replace(e.part, e.to);
        }
        return order.size();
    }

    /** What did not get to its place is removed. */
    @Override
    public void close() {
        for (Entry e : entries.values()) e.part.delete();
    }

    /** A zip entry with the time of {@code file}, for {@link #finish}: the newest save is the newest again put back. */
    public static ZipEntry zipEntry(String name, File file) {
        ZipEntry e = new ZipEntry(name);
        e.setLastModifiedTime(FileTime.fromMillis(file.lastModified()));
        return e;
    }

    /** {@code part} takes the place of {@code target}, whose old file stays when it cannot. */
    public static void replace(File part, File target) throws IOException {
        try {
            Files.move(part.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE); // over the old file, in one step
        } catch (IOException e) { // a storage that does not rename over a file: the old one steps aside
            if (!target.isFile()) throw e;
            File old = new File(target.getPath() + ".agvn-old");
            Files.move(target.toPath(), old.toPath(), StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(part.toPath(), target.toPath());
            } catch (IOException again) {
                Files.move(old.toPath(), target.toPath());
                throw again;
            }
            old.delete();
        }
    }
}
