/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * What an unpacking left that was stopped midway (Android ended the app, the battery died): the hidden folder it worked
 * in ({@link AgvnArchiveNames#partialFolder}), often several GB no list of files shows. An archive that fails and "Hủy"
 * remove theirs. Only folders of exactly this kind are found here, and only one that is still what was found is deleted.
 * Pure Java (JVM-testable).
 */
final class AgvnUnpackLeftover {
    /** A file's time may lie this much before the clock's: some storage counts in steps of two seconds. */
    private static final long TIME_STEP_MS = 3_000;

    final File dir;
    /** When that unpacking began: the time of the .nomedia it made first. */
    final long began;

    private AgvnUnpackLeftover(File dir) {
        this.dir = dir;
        this.began = began(dir);
    }

    /** Those of the games folder, the latest first. Slow: off the main thread. */
    static List<AgvnUnpackLeftover> find(File gamesRoot) {
        List<AgvnUnpackLeftover> out = new ArrayList<>();
        File[] files = gamesRoot.listFiles();
        if (files != null) for (File f : files) if (isOne(f)) out.add(new AgvnUnpackLeftover(f));
        out.sort((a, b) -> Long.compare(b.began, a.began));
        return out;
    }

    /** A real folder, no link, named ".<game>.agvn-dang-giai-nen". */
    private static boolean isOne(File file) {
        String name = file.getName();
        return name.startsWith(".") && name.endsWith(AgvnArchiveNames.PARTIAL_SUFFIX) && name.length() > 1 + AgvnArchiveNames.PARTIAL_SUFFIX.length()
                && file.isDirectory() && !AgvnFilePaste.isLink(file);
    }

    private static long began(File dir) {
        return new File(dir, AgvnUnpack.NOMEDIA).lastModified();
    }

    /** The name the game's folder would have got. */
    String name() {
        String name = dir.getName();
        return name.substring(1, name.length() - AgvnArchiveNames.PARTIAL_SUFFIX.length());
    }

    /** Tells it from a later one of the same name. */
    String key() {
        return name() + "|" + began;
    }

    /** The room it takes; links are not followed. Slow for a big game. */
    long bytes() {
        return bytes(dir);
    }

    private static long bytes(File file) {
        if (AgvnFilePaste.isLink(file)) return 0;
        File[] children = file.listFiles();
        if (children == null) return file.length();
        long sum = 0;
        for (File child : children) sum += bytes(child);
        return sum;
    }

    /** Deletes it, unless something else has that name by now: another unpacking of the same game. True when it is gone. */
    boolean delete() {
        if (isOne(dir) && began(dir) == began) AgvnFilePaste.delete(dir, () -> false);
        return !dir.exists();
    }

    /** What is kept of an unpacking that begins, for {@link #archive}. */
    static String note(File archive, long now) {
        return now + "|" + archive.getAbsolutePath();
    }

    /** The archive this is a part of; null when {@code note} tells of an unpacking after this one, or the archive is gone. */
    File archive(String note) {
        int bar = note != null ? note.indexOf('|') : -1;
        if (bar < 0) return null;
        try {
            if (began < Long.parseLong(note.substring(0, bar)) - TIME_STEP_MS) return null;
        } catch (NumberFormatException e) {
            return null;
        }
        File archive = new File(note.substring(bar + 1));
        return archive.isFile() ? archive : null;
    }
}
