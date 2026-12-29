/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.GameSaveManager;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.zip.CRC32;
import java.util.zip.CheckedInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The saves a game has now, wherever it keeps them: the files in its places ({@link AgvnSaveLocations}) and its PlayerPrefs.
 * "Sao lưu ngay" knew the Windows user folder only: of a game that saves in its own folder it copied nothing, or all of
 * that shared folder, 375 MB of it, and said "done". Now every copy is one of "Xuất save" ({@link AgvnSaveTransfer}).
 * Reads files: worker threads.
 */
final class AgvnSaveSet {
    /** False when the app does not surely know where the game saves: the files are all it may have written. */
    final boolean known;
    /** False when there is not even a folder with a name like the game's: {@link #ofPlaces} finds nothing. */
    final boolean placed;
    final List<AgvnSaveLocations.Location> places;
    private final String game;
    /** The files, and what each is called in a copy. */
    private final Map<File, String> files = new LinkedHashMap<>();
    /** The player's name and id for games made for Steam, which goes with their saves and is none itself. */
    private final Map<File, String> player = new LinkedHashMap<>();
    private final List<String> prefs;
    private final long prefsTime;
    private long size, last;

    /** For a copy the player asks for: of a game whose place is not known, all that it may have written. */
    static AgvnSaveSet of(Shortcut s) throws IOException {
        return of(s, AgvnRunMode.isLight(s) ? null : () -> AgvnSaveOwners.of(s));
    }

    /** What is in the places the app knows of, and no more. */
    static AgvnSaveSet ofPlaces(Shortcut s) throws IOException {
        return of(s, null);
    }

    private static AgvnSaveSet of(Shortcut s, Supplier<AgvnSaveOwners> owners) throws IOException {
        File root = s.container.getRootDir();
        return new AgvnSaveSet(s.name, AgvnSaveLocations.find(s), new File(root, ".wine/drive_c/users/" + ImageFs.USER),
                owners, new File(root, ".wine/user.reg"), AgvnSaveDialogs.prefsKey(s));
    }

    /**
     * {@code owners} tells whose the files of {@code profile}, the Windows user folder, are; null to leave out what is in
     * none of {@code places}. {@code prefsKey}: of its PlayerPrefs, or null.
     */
    AgvnSaveSet(String game, List<AgvnSaveLocations.Location> places, File profile, Supplier<AgvnSaveOwners> owners,
                File userReg, String prefsKey) throws IOException {
        this.game = game;
        this.places = places;
        placed = !places.isEmpty() || prefsKey != null;
        boolean sure = prefsKey != null;
        prefs = AgvnSavePrefs.read(userReg, prefsKey);
        prefsTime = AgvnSavePrefs.written(userReg, prefsKey);
        for (String line : prefs) {
            size += line.length();
            if (!AgvnSaveNoise.value(line)) last = prefsTime;
        }
        for (AgvnSaveLocations.Location place : places) {
            sure |= place.sure;
            int base = place.dir.getPath().length();
            for (File f : AgvnSaveCopy.files(place))
                add(f, place.zipPath + f.getPath().substring(base).replace(File.separatorChar, '/'));
        }
        known = sure;
        if (!known && owners != null) mayBe(profile, "", owners.get());
        for (String rel : GameSaveManager.IDENTITY_ROOTS) {
            File dir = new File(profile, rel);
            int base = dir.getPath().length();
            for (File f : AgvnSaveCopy.files(new AgvnSaveLocations.Location(dir, null, null)))
                player.put(f, AgvnSavePutBack.PROFILE + rel + f.getPath().substring(base).replace(File.separatorChar, '/'));
        }
    }

    private void add(File file, String name) {
        if (files.put(file, name) != null) return;
        size += file.length();
        if (!AgvnSaveNoise.file(file.getName())) last = Math.max(last, file.lastModified());
    }

    /**
     * The files in {@code dir} of the Windows user folder that this game may have written, as no one knows which it did: not
     * those of Windows, of a cache or a log, and not another game's.
     */
    private void mayBe(File dir, String rel, AgvnSaveOwners owners) {
        File[] inside = dir.listFiles();
        if (inside != null) for (File f : inside) {
            String name = rel + f.getName();
            if (Files.isSymbolicLink(f.toPath())) continue;
            if (f.isDirectory()) {
                if (!AgvnSaveNoise.folder(f.getName())) mayBe(f, name + "/", owners);
            } else if (!AgvnSaveNoise.file(f.getName()) && AgvnSaveBackups.mayBeSave(name)
                    && !GameSaveManager.isIdentityPath(name) && owners.whose(name) >= 0) {
                add(f, AgvnSavePutBack.PROFILE + name);
            }
        }
    }

    /** True when there is nothing worth a copy: no save yet, or only what the engine writes by itself. */
    boolean isEmpty() {
        return !anyIn(null);
    }

    /** True when saves lie in the environment {@code root}, and are gone with it; null: anywhere. */
    boolean anyIn(File root) {
        for (File f : files.keySet())
            if (!AgvnSaveNoise.file(f.getName()) && (root == null || AgvnProfileValidator.isInside(f, root))) return true;
        return values();
    }

    /** True when it has PlayerPrefs that are saves. */
    boolean values() {
        for (String line : prefs) if (!AgvnSaveNoise.value(line)) return true;
        return false;
    }

    /** The bytes of all of them; a copy is no larger than about that. */
    long size() {
        return size;
    }

    /** When the newest of them was written; 0 when there is none, or it is not known. */
    long last() {
        return last;
    }

    /**
     * True when {@code zip}, one of the game's copies, has each of them as it is now: of the same size and time, or else the
     * same bytes. {@code read}: only what comes out of the zip again counts, byte for byte.
     */
    boolean in(File zip, boolean read) {
        AgvnSaveTransfer.Source source = AgvnSaveTransfer.file(zip);
        if (AgvnSaveBackups.named(zip.getName())) source = AgvnSaveBackups.asExport(source);
        Map<String, ZipEntry> entries = new HashMap<>();
        try (ZipFile in = new ZipFile(zip)) {
            for (Enumeration<? extends ZipEntry> all = in.entries(); all.hasMoreElements(); ) {
                ZipEntry e = all.nextElement();
                entries.put(source.exported(e.getName()), e);
            }
            for (Map.Entry<File, String> file : files.entrySet()) {
                File f = file.getKey();
                if (AgvnSaveNoise.file(f.getName())) continue;
                ZipEntry e = entries.get(file.getValue());
                if (e == null || e.getSize() != f.length()) return false;
                if (!read && Math.abs(e.getTime() - f.lastModified()) <= 2_000) continue; // a zip's times are coarse
                if (sum(new FileInputStream(f)) != (read ? sum(in.getInputStream(e)) : e.getCrc())) return false;
            }
            ZipEntry e = entries.get(AgvnSaveTransfer.PREFS);
            List<String> values = e == null ? Collections.emptyList()
                    : Arrays.asList(new String(AgvnSaveTransfer.readAll(in.getInputStream(e)), StandardCharsets.UTF_8).split("\n"));
            for (String line : prefs) if (!AgvnSaveNoise.value(line) && !values.contains(line)) return false;
            return true;
        } catch (IOException | RuntimeException e) { // a broken zip has nothing
            return false;
        }
    }

    private static long sum(InputStream in) throws IOException {
        try (CheckedInputStream all = new CheckedInputStream(in, new CRC32())) {
            byte[] buffer = new byte[64 * 1024];
            while (all.read(buffer) != -1) { /* counted */ }
            return all.getChecksum().getValue();
        }
    }

    /** Writes them all to {@code zip}, which is whole or not there; returns the number of files and values, 0: no zip. */
    int write(File zip) throws IOException {
        if (isEmpty()) return 0;
        Map<File, String> all = new LinkedHashMap<>(files);
        all.putAll(player);
        return AgvnSaveTransfer.export(Collections.emptyList(), all, prefs, prefsTime, game, zip) - player.size();
    }
}
