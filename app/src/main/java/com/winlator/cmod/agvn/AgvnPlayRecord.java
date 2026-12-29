/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.Map;
import java.util.Properties;

/**
 * How long and how often a game was played, in a small file named after the game's id (its card's "uuid"): another game
 * of the same name does not get it, and a renamed game keeps it. A file per game, not one preferences file for all: a
 * light game runs in a process of its own, and two processes cannot share preferences. Pure Java.
 */
public final class AgvnPlayRecord {
    /** Up to version 0.1.148 the numbers were kept under the game's name and these endings. */
    static final String OLD_TIME = "_playtime", OLD_STARTS = "_play_count";

    /** Milliseconds the game was in front. */
    public final long time;
    /** How many times it was started. */
    public final int starts;

    AgvnPlayRecord(long time, int starts) {
        this.time = time;
        this.starts = starts;
    }

    /** What is kept in {@code dir} for the game {@code id}, or null when nothing is. */
    static AgvnPlayRecord read(File dir, String id) {
        if (id == null || id.isEmpty()) return null;
        Properties p = AgvnPropsFile.load(file(dir, id));
        return p.isEmpty() ? null : new AgvnPlayRecord(number(p, "time"), (int) number(p, "starts"));
    }

    /** Adds to it; false, and the record as it was, when the game has no id or the phone is full. */
    static synchronized boolean add(File dir, String id, long time, int starts) {
        if (id == null || id.isEmpty()) return false;
        AgvnPlayRecord old = read(dir, id);
        Properties p = new Properties();
        p.setProperty("time", String.valueOf(time + (old != null ? old.time : 0)));
        p.setProperty("starts", String.valueOf(starts + (old != null ? old.starts : 0)));
        dir.mkdirs();
        return AgvnPropsFile.store(p, file(dir, id), "AGVN Player: how long a game was played");
    }

    /** What {@code old} has under the game's {@code name}, or null. */
    static AgvnPlayRecord byName(Map<String, ?> old, String name) {
        Object time = old.get(name + OLD_TIME), starts = old.get(name + OLD_STARTS);
        if (!(time instanceof Number || starts instanceof Number)) return null;
        return new AgvnPlayRecord(time instanceof Number ? ((Number) time).longValue() : 0,
                starts instanceof Number ? ((Number) starts).intValue() : 0);
    }

    /** What is known of the game {@code id}: its record, else what {@code old} has under its name; never null. */
    static AgvnPlayRecord of(File dir, String id, Map<String, ?> old, String name) {
        AgvnPlayRecord known = read(dir, id);
        if (known == null) known = byName(old, name);
        return known != null ? known : new AgvnPlayRecord(0, 0);
    }

    /** Puts what {@code old} has under its name into the record of a game that has none yet; true when it did. */
    static boolean takeOver(File dir, String id, Map<String, ?> old, String name) {
        AgvnPlayRecord known = read(dir, id) == null ? byName(old, name) : null;
        return known != null && add(dir, id, known.time, known.starts);
    }

    private static File file(File dir, String id) {
        return new File(dir, id.replaceAll("[^0-9A-Za-z-]", "_") + ".properties");
    }

    private static long number(Properties p, String key) {
        try {
            return Math.max(0, Long.parseLong(p.getProperty(key, "0")));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Measures the time a game is in front, by a clock that never jumps, and adds it to the game's record. */
    static final class Meter {
        private long since = -1, waiting;

        /** The game is in front from {@code at} on. */
        synchronized void front(long at) {
            if (since < 0) since = at;
        }

        /** It is not any more. */
        synchronized void away(long at) {
            if (since >= 0) waiting += at - since;
            since = -1;
        }

        private synchronized long take(long at) {
            if (since >= 0) {
                waiting += at - since;
                since = at;
            }
            long taken = waiting;
            waiting = 0;
            return taken;
        }

        private synchronized void giveBack(long taken) {
            waiting += taken;
        }

        /** Adds what was measured until {@code at}, once: what cannot be written is added the next time. */
        void save(long at, File dir, String id) {
            synchronized (AgvnPlayRecord.class) { // the game's end waits for a save going on: its process is killed next
                long taken = take(at);
                if (taken > 0 && !add(dir, id, taken, 0)) giveBack(taken);
            }
        }
    }
}
