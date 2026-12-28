/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * Whether a game that shows nothing still takes in its data: its memory grows, or it reads from storage (one that opens
 * file after file is {@link AgvnFileLoad}'s). Such a game is neither black ({@link AgvnBlackScreen}) nor frozen
 * ({@link AgvnEvidence#stillLoading}): it needs time. A Wolf RPG Pro game (POCO, 13/12/2026) read its packages into RAM
 * and decrypted them there, 1.4 GB, before its first picture: about 35 MB every 5 s, one thread at a full core, black
 * for 4 minutes. The black-screen bar came at 20 s, under the 64 MB between two samples it asked for then, and when the
 * player gave up at 45, 95 and 183 s "Tự sửa lỗi" said the game had frozen as it changed its display mode.
 *
 * <p>A game that hangs takes in nothing, and one that would for ever is told all the same after {@link #MOST_MS}. Pure
 * Java (JVM-testable).
 */
final class AgvnStillLoading {
    /** How far back it looks: the samples come every 5 s ({@link AgvnMemoryWatch}, {@link AgvnSlowWatch}). */
    static final long WITHIN_MS = 15_000;
    /**
     * MB taken into RAM, or read, over the samples of that time (10 s or more apart): 2 MB a second, for a phone a
     * third as fast as that POCO. Music, or a movie, is read at less; the app's own memory wavers by less.
     */
    static final long MB = 20;
    /** No game loads for longer than this without a picture. */
    static final long MOST_MS = 600_000;

    private AgvnStillLoading() {}

    /** True for a game that grew by {@code ramMb} in RAM and read {@code readMb} within {@link #WITHIN_MS}. */
    static boolean takes(long ramMb, long readMb) {
        return ramMb >= MB || readMb >= MB;
    }

    /** {@link #takes} for the running game. */
    static boolean now(long nowMs) {
        return takes(AgvnSessionTrack.grewMb(nowMs, WITHIN_MS), AgvnSessionTrack.readMb(nowMs, WITHIN_MS));
    }

    /** A sample of what the game has read since it started ({@link AgvnLoadProbe#readMb}). */
    static void read(long mb) {
        if (mb != AgvnLoadProbe.UNKNOWN) AgvnSessionTrack.read(System.currentTimeMillis(), mb);
    }

    /** What the game took in before it ended at {@code endMs}, since its last frame: at most {@link #WITHIN_MS}. */
    static void into(AgvnEvidence ev, long endMs) {
        long within = Math.min(WITHIN_MS, ev.frozenS * 1000);
        ev.ramMb = AgvnSessionTrack.grewMb(endMs, within);
        ev.readMb = AgvnSessionTrack.readMb(endMs, within);
    }

    /** What {@code ev} rests on, for su-kien.txt: "mở 1118 tệp, RAM tăng 70 MB, đọc 210 MB trong 15 giây cuối". */
    static String basis(AgvnEvidence ev) {
        return (ev.filesOpened >= 0 ? "mở " + ev.filesOpened + " tệp, " : "") + "RAM tăng " + ev.ramMb + " MB, đọc "
                + ev.readMb + " MB trong " + WITHIN_MS / 1000 + " giây cuối";
    }
}
