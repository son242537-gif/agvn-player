/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Moves saves in and out of a game, for "Xuất save" / "Nhập save". An exported zip holds game-folder saves under
 * game/, Windows user folder saves under profile/, Unity PlayerPrefs in registry/playerprefs.txt, and the marker file
 * agvn-save.txt. Such a zip is restored to the same places. Any other file is a save copied into the game's main save
 * place, and any other zip is unpacked there (dropping one top folder they all share). Nothing is written outside a
 * save place: entries that would are skipped.
 */
final class AgvnSaveTransfer {
    static final String MARKER = "agvn-save.txt";
    static final String PREFS = "registry/playerprefs.txt";

    /** A picked file: its display name and a way to read it. */
    interface Source {
        String name();
        InputStream open() throws IOException;
    }

    private AgvnSaveTransfer() {}

    /** Zips every save file of {@code places} plus {@code prefs}; returns the number of save files and values. */
    static int export(List<AgvnSaveLocations.Location> places, List<String> prefs, String game, File zip) throws IOException {
        int count = 0;
        File part = new File(zip.getPath() + AgvnSaveCopy.PART); // a zip a full phone cut short is not taken for one
        try {
            try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(part))) {
                put(out, MARKER, ("AGVN Player save\ngame=" + game + "\n").getBytes(StandardCharsets.UTF_8));
                for (AgvnSaveLocations.Location place : places) count += zipPlace(out, place);
                if (!prefs.isEmpty()) {
                    put(out, PREFS, (String.join("\n", prefs) + "\n").getBytes(StandardCharsets.UTF_8));
                    count += prefs.size();
                }
            }
            AgvnSaveCopy.replace(part, zip);
        } finally {
            part.delete();
        }
        return count;
    }

    private static int zipPlace(ZipOutputStream out, AgvnSaveLocations.Location place) throws IOException {
        List<File> files = AgvnSaveCopy.files(place);
        int base = place.dir.getPath().length();
        for (File f : files) {
            String name = place.zipPath + f.getPath().substring(base).replace(File.separatorChar, '/');
            out.putNextEntry(AgvnSaveCopy.zipEntry(name, f));
            Files.copy(f.toPath(), out);
            out.closeEntry();
        }
        return files.size();
    }

    private static void put(ZipOutputStream out, String name, byte[] data) throws IOException {
        out.putNextEntry(new ZipEntry(name));
        out.write(data);
        out.closeEntry();
    }

    /** True when the stream is a zip written by {@link #export}. */
    static boolean isAgvnZip(InputStream in) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(in)) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) if (MARKER.equals(e.getName())) return true;
        }
        return false;
    }

    /** Restores an exported zip into {@code places}; PlayerPrefs lines go to {@code prefsOut}. */
    static void restore(InputStream in, List<AgvnSaveLocations.Location> places, List<String> prefsOut, AgvnSaveCopy copy)
            throws IOException {
        try (ZipInputStream zip = new ZipInputStream(in)) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                if (e.isDirectory()) continue;
                if (PREFS.equals(e.getName())) {
                    for (String line : new String(readAll(zip), StandardCharsets.UTF_8).split("\n"))
                        if (!line.trim().isEmpty()) prefsOut.add(line);
                    continue;
                }
                File target = targetFor(places, e.getName());
                if (target != null) copy.add(zip, target, e.getTime());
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
            if (source.name().toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) {
                unzipInto(source, place, copy);
            } else if (place.takes(source.name())) {
                File target = inside(place.dir, source.name());
                try (InputStream in = source.open()) {
                    if (target != null) copy.add(in, target, System.currentTimeMillis());
                }
            }
        }
    }

    private static void unzipInto(Source source, AgvnSaveLocations.Location place, AgvnSaveCopy copy) throws IOException {
        List<String> names = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(source.open())) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) if (!e.isDirectory()) names.add(e.getName());
        }
        String top = sharedTopFolder(names);
        try (ZipInputStream zip = new ZipInputStream(source.open())) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                if (e.isDirectory()) continue;
                String rel = e.getName().substring(top.length());
                if (place.files != null && (rel.contains("/") || !place.takes(rel))) continue;
                File target = inside(place.dir, rel);
                if (target != null) copy.add(zip, target, e.getTime());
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
