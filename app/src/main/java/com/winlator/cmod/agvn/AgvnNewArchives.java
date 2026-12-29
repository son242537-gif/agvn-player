/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Which archive in Download is new and may be offered ({@link AgvnNewArchive}), from the folder's files and the
 * archives known from earlier looks. An archive is offered when it was not there before, is a game's size, and is
 * whole: nothing wrote to it (or to a part of its set) in the last seconds, and no browser download is still coming
 * in, which could be a part of the same set. Pure Java.
 */
final class AgvnNewArchives {
    /** Smaller archives are saves, patches and documents far more often than games. */
    static final long MIN_BYTES = 16L << 20;
    /** A file written to this short a time ago may still be coming in. */
    static final long SETTLE_MS = 5_000;
    /** An unfinished download older than this was given up; it no longer holds anything back. */
    static final long GIVEN_UP_MS = 10 * 60_000L;
    /** At the first look, an archive older than this was there before: it is known and never offered. */
    static final long FRESH_MS = 24 * 60 * 60_000L;
    /** The endings browsers give a download that is not whole yet. */
    static final String[] UNFINISHED = {".crdownload", ".part", ".partial", ".download", ".tmp", ".opdownload"};
    /** Archives remembered at most: the names of files that are gone are dropped first. */
    static final int KEPT = 300;

    static final class Entry {
        final String name;
        /** The file's own size and time; for a split archive {@link #total} and {@link #latest} cover every part. */
        final long size, modified;
        long total, latest;

        Entry(String name, long size, long modified) {
            this.name = name;
            this.size = total = size;
            this.modified = latest = modified;
        }
    }

    static final class Found {
        /** The archive to offer; null for none. */
        Entry offer;
        /** What is known for the next look. */
        Set<String> known;
    }

    private AgvnNewArchives() {}

    static String key(String name, long size) {
        return name + "|" + size;
    }

    /** A browser is still downloading into the folder. */
    static boolean downloading(List<Entry> files, long now) {
        for (Entry f : files) {
            String name = f.name.toLowerCase(Locale.ROOT);
            for (String end : UNFINISHED) {
                if (name.endsWith(end) && now - f.modified < GIVEN_UP_MS) return true;
            }
        }
        return false;
    }

    /** The archives of the folder, one for a split archive, with the size and the latest time of all its parts. */
    static List<Entry> archives(List<Entry> files) {
        String[] names = new String[files.size()];
        Map<String, Entry> byName = new HashMap<>();
        for (int i = 0; i < names.length; i++) byName.put(names[i] = files.get(i).name, files.get(i));
        List<Entry> out = new java.util.ArrayList<>();
        for (String name : AgvnArchiveKind.pickable(names)) {
            Entry head = byName.get(name);
            head.total = head.size; // counted anew: the entries may have been looked at before
            head.latest = head.modified;
            out.add(head);
        }
        for (Entry part : files) {
            String head = AgvnArchiveKind.isArchiveName(part.name) ? AgvnArchiveKind.headName(part.name) : null;
            Entry of = head != null ? byName.get(head) : null;
            if (of == null || !out.contains(of)) continue;
            of.total += part.size;
            of.latest = Math.max(of.latest, part.modified);
        }
        return out;
    }

    /** {@link #archives}, the one that came last first. */
    static List<Entry> newestFirst(List<Entry> files) {
        List<Entry> out = archives(files);
        out.sort((a, b) -> a.latest != b.latest ? Long.compare(b.latest, a.latest) : a.name.compareToIgnoreCase(b.name));
        return out;
    }

    /** Those of the folder whose keys are in {@code offered}, the one that came last first. */
    static List<Entry> waiting(List<Entry> files, Set<String> offered) {
        List<Entry> out = newestFirst(files);
        out.removeIf(e -> !offered.contains(key(e.name, e.size)));
        return out;
    }

    /**
     * {@code known}: the keys from earlier looks and of archives the player unpacked. At the {@code first} look the
     * archives of more than a day ago become known too and are never offered (an update of the app must not ask
     * about every old download), and one of the last day may be offered: a new player downloads the game first and
     * opens the app afterwards.
     */
    static Found decide(List<Entry> files, Set<String> known, boolean first, long now) {
        Found found = new Found();
        List<Entry> archives = archives(files);
        Set<String> present = new HashSet<>();
        for (Entry a : archives) present.add(key(a.name, a.size));
        found.known = new HashSet<>(known);
        if (found.known.size() > KEPT) found.known.retainAll(present);
        for (Entry a : archives) if (first && now - a.latest >= FRESH_MS) found.known.add(key(a.name, a.size));
        if (downloading(files, now)) return found;
        for (Entry a : archives) {
            boolean whole = now - a.latest >= SETTLE_MS || a.latest > now;
            // as often one of a console's games, or an app for the phone: only when it is picked
            if (AgvnArchiveKind.isDiscName(a.name) || AgvnApkSet.isPackage(a.name)) continue;
            if (a.total < MIN_BYTES || !whole || found.known.contains(key(a.name, a.size))) continue;
            if (found.offer == null || a.latest > found.offer.latest) found.offer = a;
        }
        return found;
    }
}
