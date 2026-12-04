/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.List;

/**
 * How hard a frozen game's busiest thread worked while it showed nothing, from {@link AgvnSlowWatch}'s last polls.
 * A game that stops drawing with a thread near a full core still loads or loops; one whose busiest thread stays near
 * rest waits for something that does not come: its threads wait on each other.
 *
 * <p>Fuck Everything (Unity 6000.3 Mono, Naninovel, vivo V2453A Adreno 825, app 0.1.112, 30/11/2026) froze 28 s
 * into every start, 10 times: it drew its logo, loaded steam_api64.dll, and 1-2 s later its main thread and its
 * render thread ran no new code, the busiest thread at 1-17% of a core for minutes, no line in any log. Wine printed
 * no critical section timeout ({@link AgvnLockWatch}): Mono and Unity wait through SRW locks, condition variables and
 * WaitOnAddress, which Wine does not report. "Tắt Present Wait" and "Đồng bộ khung hình" changed nothing. Its FEX
 * ran with half-barrier rewrites on, the setting {@link AgvnLockFixes} turns off for a game stuck on a lock.
 *
 * <p>Kameko (Unity 6000.0, Naninovel, POCO F8 Pro, 01/12/2026) stopped at the same step and went on after 3.5 minutes:
 * with WINEDEBUG=+file its main thread looked for UnityEditor.CoreModule 250,000 times, each miss on shared storage a
 * trip to Android's storage service, at about 10% of a core. Fuck Everything most likely did the same; 0.1.114 answers
 * those misses ({@link AgvnFastDir}), and a game that still freezes while they come is told so ("froze-probing", before
 * "froze-waiting"). Pure Java but for {@link AgvnSlowWatch.Sample}, itself pure.
 */
final class AgvnFrozenRest {
    /** A busiest thread under this share of a core, frozen: at rest. */
    static final double REST = 0.3;
    private static volatile double cpu = -1;

    private AgvnFrozenRest() {}

    /** A game starts (AgvnSessionTrack.start): nothing measured yet. */
    static void reset() {
        cpu = -1;
    }

    /** The game ends with these last polls (AgvnSlowWatch.finish). */
    static void ended(List<AgvnSlowWatch.Sample> window) {
        cpu = of(window);
    }

    /** {@link #of} for the game that just ended; -1 when not measured. */
    static double cpu() {
        return cpu;
    }

    /**
     * The busiest thread's highest share of a core over the polls without a frame that end {@code window}, oldest
     * first; -1 when there are none or one is not known. The first such poll is left out when a poll with frames comes
     * before it: the game froze within it, and its load may still count.
     */
    static double of(List<AgvnSlowWatch.Sample> window) {
        int first = window.size();
        while (first > 0 && still(window.get(first - 1))) first--;
        if (first == window.size()) return -1;
        if (first > 0) first++; // frames came before: the freeze began within this poll
        if (first >= window.size()) return -1;
        double most = -1;
        for (AgvnSlowWatch.Sample s : window.subList(first, window.size())) {
            if (s.cpu < 0) return -1;
            most = Math.max(most, s.cpu);
        }
        return most;
    }

    private static boolean still(AgvnSlowWatch.Sample s) {
        return s.fps >= 0 && s.fps < 1;
    }
}
