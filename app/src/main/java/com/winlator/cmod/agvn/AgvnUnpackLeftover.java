/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * What an unpacking left that was stopped midway (Android ended the app, the battery died): the hidden folder it worked
 * in ({@link AgvnArchiveNames#partialFolder}), often several GB no list of files shows. An archive that fails and "Hủy"
 * remove theirs. So it is with a paste of the file manager and a patch of a game, which may be anywhere: a note tells the
 * place ({@link #copying}). Only folders of exactly this kind are found here, and only one that is still what was
 * found is deleted. Pure Java (JVM-testable).
 */
final class AgvnUnpackLeftover {
    /** A file's time may lie this much before the clock's: some storage counts in steps of two seconds. */
    private static final long TIME_STEP_MS = 3_000;

    final File dir;
    /** When that unpacking began: the time of the .nomedia it made first; of a copy, the time noted. */
    final long began;
    /** Of a copy, not of an unpacked game. */
    final boolean copy;
    /** Some of it is nowhere else: the set's archives were being deleted one by one. Null for any other. */
    final AgvnUnpackSpent spent;
    private final String name;

    private AgvnUnpackLeftover(File dir, long began, String name, boolean copy) {
        this.dir = dir;
        this.began = began;
        this.name = name;
        this.copy = copy;
        this.spent = copy ? null : AgvnUnpackSpent.of(dir);
    }

    /** Those of the games folder, the latest first. Slow: off the main thread. */
    static List<AgvnUnpackLeftover> find(File gamesRoot) {
        List<AgvnUnpackLeftover> out = new ArrayList<>();
        File[] files = gamesRoot.listFiles();
        if (files != null) for (File f : files) if (isOne(f)) out.add(new AgvnUnpackLeftover(f, began(f), nameOf(f), false));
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

    /** What is noted while {@code name} is copied by way of {@code work}. */
    static String copying(File work, String name, long now) {
        return now + "\n" + work.getAbsolutePath() + "\n" + name;
    }

    /** What the copy {@code note} tells of has left; null for nothing. */
    static AgvnUnpackLeftover ofCopy(String note) {
        String[] lines = note.split("\n", 3);
        File work = lines.length < 3 ? null : new File(lines[1]), game = work != null ? work.getParentFile() : null;
        if (game != null && work.equals(AgvnWebPackPlace.work(game))) { // whole pages are none
            AgvnWebPackPlace.mend(game);
            AgvnWebPackPlace.clear(game);
        }
        if (work == null || !isCopy(work)) return null;
        try {
            return new AgvnUnpackLeftover(work, Long.parseLong(lines[0]), lines[2], true);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** What {@link AgvnFilePaste}, {@link AgvnPatch} or {@link AgvnWebPack} works in, no link. */
    private static boolean isCopy(File file) {
        File parent = file.getParentFile();
        boolean named = file.getName().equals(AgvnFilePaste.PARTIAL)
                || parent != null && file.equals(AgvnWebPackPlace.work(parent))
                || parent != null && parent.getName().equals(AgvnPatch.DIR) && file.equals(AgvnPatch.staging(parent.getParentFile()));
        return named && file.exists() && !AgvnFilePaste.isLink(file);
    }

    /** The name the game's folder would have got, or of what was copied. */
    String name() {
        return name;
    }

    private static String nameOf(File dir) {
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
        if (copy ? isCopy(dir) : isOne(dir) && began(dir) == began) AgvnFilePaste.delete(dir, () -> false);
        return !dir.exists();
    }

    /** What is kept of an unpacking that begins, for {@link #archive}. */
    static String note(File archive, long now) {
        return now + "|" + archive.getAbsolutePath();
    }

    /** The archive this is a part of; null when {@code note} tells of an unpacking after this one, or the archive is gone. */
    File archive(String note) {
        if (spent != null) return spent.archive();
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
