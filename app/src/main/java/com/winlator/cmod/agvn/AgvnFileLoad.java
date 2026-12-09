/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayDeque;

/**
 * How many files the game has opened in its folders lately, from the count libagvnfastdir.so keeps
 * ({@link AgvnFastDir}): a game black and still while it opens file after file loads, it is not frozen. Huyết Long
 * (Wolf RPG, 72,874 loose files, POCO, 09/12/2026) opened 2,073 icons as it started, each a trip to Android's storage
 * service, and showed nothing for 90-180 s with its busiest thread at 11-25% of a core: the black-screen bar came at
 * 20 s and "Tự sửa lỗi" called it frozen, its threads waiting on each other, so the player quit a game that loaded.
 * Sampled by the black-screen and slow-game polls; pure Java but the file.
 */
final class AgvnFileLoad {
    /** Opens a second, over the time looked at, that tell a loading game. */
    static final double LOADING_PER_S = 5;
    private static final int KEPT = 40;
    private static final ArrayDeque<long[]> seen = new ArrayDeque<>();
    private static volatile File counter;

    private AgvnFileLoad() {}

    /** A game starts: the counter file AgvnFastDir made for it, or null when the library is off. */
    static synchronized void start(File file) {
        counter = file;
        seen.clear();
    }

    /** The count now, or -1 when unknown; kept with {@code nowMs}. */
    static synchronized long sample(long nowMs) {
        long n = read(counter);
        if (n < 0) return -1;
        if (seen.isEmpty() || nowMs - seen.peekLast()[0] >= 500) seen.addLast(new long[]{nowMs, n});
        while (seen.size() > KEPT) seen.removeFirst();
        return n;
    }

    /** Files opened within the last {@code withinMs}, sampled now; -1 when unknown. */
    static synchronized long openedWithin(long nowMs, long withinMs) {
        long now = sample(nowMs);
        return now < 0 ? -1 : opened(seen, nowMs, withinMs, now);
    }

    /** True when the game opened files at {@link #LOADING_PER_S} or more over the last {@code withinMs}. */
    static boolean loadingNow(long nowMs, long withinMs) {
        return loading(openedWithin(nowMs, withinMs), withinMs);
    }

    /** As above, for {@code opened} files over {@code withinMs} (-1: not known). */
    static boolean loading(long opened, long withinMs) {
        return opened >= 0 && opened >= LOADING_PER_S * withinMs / 1000.0;
    }

    /** {@code now} less the oldest count in {@code samples} within {@code withinMs} of {@code nowMs}; -1 for none. */
    static long opened(Iterable<long[]> samples, long nowMs, long withinMs, long now) {
        for (long[] s : samples) if (nowMs - s[0] <= withinMs && s[0] < nowMs) return Math.max(0, now - s[1]);
        return -1;
    }

    /** The second count (files opened) of the library's shared file, little-endian; -1 without it. */
    static long read(File file) {
        if (file == null) return -1;
        try (RandomAccessFile f = new RandomAccessFile(file, "r")) {
            if (f.length() < 16) return -1;
            f.seek(8);
            long v = 0;
            for (int i = 0; i < 8; i++) v |= (long) (f.read() & 0xff) << (8 * i);
            return v;
        } catch (IOException e) {
            return -1;
        }
    }
}
