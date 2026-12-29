/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Moves saves in and out of a game, for "Xuất save" / "Nhập save". An exported zip holds game-folder saves under
 * game/, Windows user folder saves under profile/, Unity PlayerPrefs in registry/playerprefs.txt, and the marker file
 * agvn-save.txt. Such a zip is restored to the same places, and so is a backup of "Sao lưu" (AgvnSavePutBack). Any other
 * file is a save copied into the game's main save place, and any other zip is unpacked there (dropping one top folder
 * they all share). Nothing is written outside a save place: entries that would are skipped.
 */
final class AgvnSaveTransfer {
    static final String MARKER = "agvn-save.txt";
    static final String PREFS = "registry/playerprefs.txt";

    /** A picked file: its display name and a way to read it. */
    interface Source {
        String name();
        InputStream open() throws IOException;
        /** What {@code entry} of this zip is called in one of {@link #export}, or null: no save ({@link AgvnSaveBackups#asExport}). */
        default String exported(String entry) { return entry; }
    }

    /** Where a zip's entry goes, or null to leave it out. */
    interface Target {
        File of(String entry) throws IOException;
    }

    private AgvnSaveTransfer() {}

    static Source file(File file) {
        return new Source() {
            @Override public String name() { return file.getName(); }
            @Override public InputStream open() throws IOException { return new FileInputStream(file); }
        };
    }

    static boolean isZip(Source source) {
        return source.name().toLowerCase(Locale.ROOT).endsWith(".zip");
    }

    /** Zips every save file of {@code places} plus {@code prefs}; returns the number of save files and values. */
    static int export(List<AgvnSaveLocations.Location> places, List<String> prefs, String game, File zip) throws IOException {
        return export(places, Collections.emptyMap(), prefs, 0, game, zip);
    }

    /**
     * As above, with {@code more}: files outside {@code places}, and their paths in the zip. {@code prefsTime}: when
     * {@code prefs} were written, 0 unknown.
     */
    static int export(List<AgvnSaveLocations.Location> places, Map<File, String> more, List<String> prefs, long prefsTime,
                      String game, File zip) throws IOException {
        int count = 0;
        File part = new File(zip.getPath() + AgvnSaveCopy.PART); // a zip a full phone cut short is not taken for one
        try {
            try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(part))) {
                put(out, MARKER, 0, "AGVN Player save\ngame=" + game + "\n");
                for (AgvnSaveLocations.Location place : places) count += zipPlace(out, place);
                for (Map.Entry<File, String> file : more.entrySet()) zipFile(out, file.getValue(), file.getKey());
                count += more.size();
                if (!prefs.isEmpty()) {
                    put(out, PREFS, prefsTime, String.join("\n", prefs) + "\n");
                    count += prefs.size();
                }
            }
            AgvnSaveCopy.replace(part, zip);
            AgvnSaveBackups.tidy(zip.getParentFile());
        } finally {
            part.delete();
        }
        return count;
    }

    private static int zipPlace(ZipOutputStream out, AgvnSaveLocations.Location place) throws IOException {
        List<File> files = AgvnSaveCopy.files(place);
        int base = place.dir.getPath().length();
        for (File f : files) zipFile(out, place.zipPath + f.getPath().substring(base).replace(File.separatorChar, '/'), f);
        return files.size();
    }

    private static void zipFile(ZipOutputStream out, String name, File file) throws IOException {
        out.putNextEntry(AgvnSaveCopy.zipEntry(name, file));
        Files.copy(file.toPath(), out);
        out.closeEntry();
    }

    private static void put(ZipOutputStream out, String name, long time, String text) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        if (time > 0) entry.setLastModifiedTime(FileTime.fromMillis(time));
        out.putNextEntry(entry);
        out.write(text.getBytes(StandardCharsets.UTF_8));
        out.closeEntry();
    }

    /** The game that the marker of a zip written by {@link #export} names, or null for any other zip. */
    static String exportedGame(Source zip) throws IOException {
        try (ZipInputStream in = new ZipInputStream(new BufferedInputStream(zip.open()))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                if (!MARKER.equals(e.getName())) continue;
                return new String(readAll(in), StandardCharsets.UTF_8).replaceFirst("(?s).*?game=", "").trim();
            }
        }
        return null;
    }

    /** The names of the files in {@code zip}. */
    static List<String> names(Source zip) throws IOException {
        List<String> names = new ArrayList<>();
        try (ZipInputStream in = new ZipInputStream(new BufferedInputStream(zip.open()))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                String name = e.isDirectory() ? null : zip.exported(e.getName());
                if (name != null) names.add(name);
            }
        }
        return names;
    }

    /** Every file of {@code zip} to its {@code target}; the PlayerPrefs lines of an exported one to {@code prefsOut}. */
    static void unzip(Source zip, Target target, List<String> prefsOut, AgvnSaveCopy copy) throws IOException {
        try (ZipInputStream in = new ZipInputStream(new BufferedInputStream(zip.open()))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                String name = e.isDirectory() ? null : zip.exported(e.getName());
                if (name == null) continue;
                if (PREFS.equals(name)) {
                    for (String line : new String(readAll(in), StandardCharsets.UTF_8).split("\n"))
                        if (!line.trim().isEmpty()) prefsOut.add(line);
                    continue;
                }
                File to = target.of(name);
                if (to != null) copy.add(in, to, e.getTime());
            }
        }
    }

    /** Where a zip entry of an exported save goes, or null when it is outside every save place. */
    static File targetFor(List<AgvnSaveLocations.Location> places, String entry) throws IOException {
        for (AgvnSaveLocations.Location place : places) {
            String prefix = place.zipPath + "/";
            if (!entry.startsWith(prefix)) continue;
            String rel = entry.substring(prefix.length());
            if (place.files != null && (rel.contains("/") || !place.takes(rel))) continue;
            File target = inside(place.dir, rel);
            if (target != null) return target;
        }
        return null;
    }

    /** Copies plain save files, or unpacks other zips, into {@code place}. */
    static void copyInto(List<Source> sources, AgvnSaveLocations.Location place, AgvnSaveCopy copy) throws IOException {
        for (Source source : sources) {
            if (isZip(source)) {
                String top = sharedTopFolder(names(source));
                unzip(source, entry -> {
                    String rel = entry.substring(top.length());
                    return place.files != null && (rel.contains("/") || !place.takes(rel)) ? null : inside(place.dir, rel);
                }, new ArrayList<>(), copy);
            } else if (place.takes(source.name())) {
                File target = inside(place.dir, source.name());
                try (InputStream in = source.open()) {
                    if (target != null) copy.add(in, target, System.currentTimeMillis());
                }
            }
        }
    }

    /** "folder/" when every name starts with the same top folder, else "". */
    static String sharedTopFolder(List<String> names) {
        if (names.isEmpty() || !names.get(0).contains("/")) return "";
        String top = names.get(0).substring(0, names.get(0).indexOf('/') + 1);
        for (String n : names) if (!n.startsWith(top)) return "";
        return top;
    }

    /** {@code dir/rel} when it stays inside {@code dir} (no "..", no absolute path), else null. */
    static File inside(File dir, String rel) throws IOException {
        if (rel.isEmpty()) return null;
        File base = dir.getCanonicalFile(), target = new File(base, rel).getCanonicalFile();
        return target.getPath().startsWith(base.getPath() + File.separator) ? target : null;
    }

    private static byte[] readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[16 * 1024];
        for (int n; (n = in.read(buffer)) != -1; ) out.write(buffer, 0, n);
        return out.toByteArray();
    }
}
