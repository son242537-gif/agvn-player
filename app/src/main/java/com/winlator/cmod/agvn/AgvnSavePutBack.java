/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Puts saves into a game: what "Nhập save" picked, or the backup "Khôi phục" offers. A zip the app wrote, of "Xuất save"
 * or of "Sao lưu", goes back where its files belong; other files and zips go to the game's first place. The saves that
 * are there are zipped first, so they can come back the same way, and none is touched before every new one is whole on
 * the disk ({@link AgvnSaveCopy}): a step that fails leaves the old state.
 */
final class AgvnSavePutBack {
    static final String PROFILE = "profile/";

    final List<AgvnSaveLocations.Location> places;
    /** True when the game runs on "Chạy nhẹ" ({@link AgvnRenpySaves}). */
    boolean light;
    /** Set by {@link #run}: files that are no zip of the app went to the first place. */
    boolean plain;
    /** Set by {@link #run}: saves came that the game opens only on "Chạy nhẹ", and it runs with Windows. */
    boolean lightOnly;
    /** Set by {@link #run}: the PlayerPrefs of this game came, and its key in the registry is not known. */
    boolean prefsLeft;
    /** Set by {@link #run} and {@link #lastPlayed}: some saves go where the game reads them, as far as that is known. */
    boolean found;
    /** Set by {@link #run}: the saves are in the game already, so nothing was changed. */
    boolean same;
    /** Set by {@link #lastPlayed}: when the newest save in the zip was written. */
    long saved;
    /** Set by {@link #lastPlayed}: older files would take the place of newer ones, and it is not known whose they are. */
    boolean strangers;
    /** Files a zip replaces in none of {@link #places} (a backup of the whole Windows user folder), and their zip paths. */
    private final Map<File, String> outside = new LinkedHashMap<>();
    private final String name, prefsKey;
    private final AgvnSaveOwners owners;
    private final File profile, userReg;

    /** {@code prefsKey}: the registry key of a Unity game's PlayerPrefs in {@code userReg}, or null. */
    AgvnSavePutBack(String name, List<AgvnSaveLocations.Location> places, AgvnSaveOwners owners, File profile, File userReg,
                    String prefsKey) {
        this.name = name;
        this.places = places;
        this.owners = owners;
        this.profile = profile;
        this.userReg = userReg;
        this.prefsKey = prefsKey;
    }

    /**
     * Puts the saves of {@code from} in their places, those there now zipped to {@code keep} first when there are any.
     * Returns the number of files and values, 0 and nothing changed when they hold no save of this game or {@link #same}.
     */
    int run(List<AgvnSaveTransfer.Source> from, File keep) throws IOException {
        return run(from, false, keep);
    }

    /** As {@link #run}, for a zip in the game's own folder of backups, whose name tells what it is. */
    int restore(File zip, File keep) throws IOException {
        return run(Collections.singletonList(AgvnSaveTransfer.file(zip)), true, keep);
    }

    private int run(List<AgvnSaveTransfer.Source> from, boolean own, File keep) throws IOException {
        List<AgvnSaveTransfer.Source> others = new ArrayList<>();
        List<String> prefs = new ArrayList<>();
        int twice = 0;
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            for (AgvnSaveTransfer.Source source : from) {
                boolean zip = AgvnSaveTransfer.isZip(source);
                // first of all: a backup may hold the marker of an exported zip, of whichever game (AgvnSaveBackups.STRAYS)
                boolean backup = zip && (own ? AgvnSaveBackups.named(source.name())
                        : AgvnSaveBackups.is(source.name(), AgvnSaveTransfer.names(source)));
                String exported = zip && !backup ? AgvnSaveTransfer.exportedGame(source) : null;
                if (backup || exported != null) {
                    AgvnSaveTransfer.Source saves = backup ? AgvnSaveBackups.asExport(source) : source;
                    // another game's export, picked by mistake, has nothing for this one but what its places take
                    boolean all = own || backup || AgvnGameVersions.key(exported).equals(AgvnGameVersions.key(name));
                    AgvnSaveTransfer.Target to = entry -> target(entry, all);
                    int had = prefs.size();
                    AgvnSaveTransfer.unzip(saves, to, prefs, copy);
                    prefsLeft |= all && prefsKey == null && prefs.size() > had;
                    String set = AgvnRenpySaves.forFirst(saves, places, to, light);
                    if (set != null) twice += AgvnRenpySaves.toFirst(saves, set, places, copy);
                    found |= set != null || prefsKey != null && prefs.size() > had;
                } else if (!own) {
                    others.add(source);
                }
            }
            plain = !others.isEmpty() && !places.isEmpty();
            if (plain) AgvnSaveTransfer.copyInto(others, places.get(0), copy);
            found |= plain;
            if (prefsKey == null) prefs.clear();
            if (copy.count() == 0 && prefs.isEmpty()) return 0;
            // a second time: these would be kept as "the replaced ones", and only the last kept ones are offered back
            List<String> now = AgvnSavePrefs.read(userReg, prefsKey);
            same = now.containsAll(prefs) && copy.same(places);
            if (same) return 0;

            int before = AgvnSaveTransfer.export(places, outside, now, AgvnSavePrefs.written(userReg, prefsKey), name, keep);
            if (before == 0) keep.delete(); // nothing is replaced
            int values = AgvnSavePrefs.write(userReg, prefsKey, prefs);
            if (values == 0 && !prefs.isEmpty()) throw new IOException("PlayerPrefs not written");
            int files = copy.finish(before > 0);
            for (AgvnSaveLocations.Location place : places) // a page game has saves of its own, and is to take these
                if (copy.has(new File(place.dir, AgvnHtmlStoreFile.NAME))) AgvnHtmlStoreFile.changed(place.dir);
                else AgvnTyranoSav.into(place, copy);
            return files - twice + values;
        }
    }

    /**
     * When the game's saves, and those {@code zip} would replace, were last written; 0 when there are none. Those of which
     * it is not known whose they are count for a game whose place is not known either.
     */
    long lastPlayed(File zip) throws IOException {
        long last = 0;
        for (AgvnSaveLocations.Location place : places)
            for (File f : AgvnSaveCopy.files(place)) last = Math.max(last, f.lastModified());
        AgvnSaveTransfer.Source source = AgvnSaveTransfer.file(zip);
        if (AgvnSaveBackups.named(zip.getName())) source = AgvnSaveBackups.asExport(source);
        found |= AgvnRenpySaves.forFirst(source, places, entry -> target(entry, true), light) != null;
        try (ZipFile in = new ZipFile(zip)) {
            for (Enumeration<? extends ZipEntry> all = in.entries(); all.hasMoreElements(); ) {
                ZipEntry e = all.nextElement();
                if (!AgvnSaveTransfer.MARKER.equals(e.getName())) saved = Math.max(saved, e.getTime());
                String entry = source.exported(e.getName());
                found |= prefsKey != null && AgvnSaveTransfer.PREFS.equals(entry);
                File f = entry != null ? target(entry, true) : null;
                if (f == null || !f.isFile()) continue;
                boolean unknown = outside.containsKey(f) && owners.whose(inProfile(entry)) == 0;
                if (!unknown || !AgvnSaveLocations.known(places, light)) last = Math.max(last, f.lastModified());
                strangers |= unknown && !owners.alone() && f.lastModified() > e.getTime() + 2_000; // a zip's times are coarse
            }
        }
        if (last > 0 || AgvnSavePrefs.read(userReg, prefsKey).isEmpty()) return last; // else it has nothing but PlayerPrefs,
        long written = AgvnSavePrefs.written(userReg, prefsKey);
        return written > 0 ? written : userReg.lastModified(); // written no later than the registry's file
    }

    /**
     * Where an entry of an exported zip goes: the game's places first, else, when {@code all}, its own path in the
     * Windows user folder. Null to leave it out: a backup of that whole folder has the saves other games had then.
     */
    private File target(String entry, boolean all) throws IOException {
        File to = AgvnSaveTransfer.targetFor(places, entry);
        boolean page = entry.startsWith(AgvnHtmlStorePlace.ZIP + "/");
        // without a place: an Electron game that was never on "Chạy nhẹ" here
        lightOnly |= !light && (to != null ? page || AgvnRenpySaves.light(entry) : page && all);
        String rel = inProfile(entry), first = AgvnSaveLocations.known(places, light) ? places.get(0).zipPath : PROFILE;
        int whose = to != null ? 1 : rel == null || !all ? -1 : owners.whose(rel);
        if (to == null && whose >= 0) {
            to = AgvnSaveBackups.target(profile, rel);
            if (to != null && to.isFile()) outside.put(to, entry);
        }
        // a game that saves in its own folder reads no other, but for a Ren'Py one on Windows
        found |= to != null && whose > 0 && (first.startsWith(PROFILE) || entry.startsWith(first + "/")
                || AgvnRenpySaves.GAME.equals(first) && !light);
        return to;
    }

    /** The path in the Windows user folder that an entry of an exported zip names, or null. */
    static String inProfile(String entry) {
        return entry.startsWith(PROFILE) ? entry.substring(PROFILE.length()) : null;
    }
}
