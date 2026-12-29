/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * "Tự hạ FPS khi nóng" ({@link AgvnHeatFps}): the FPS limit of the running game, from one sample of the phone's heat every
 * 10 s. Hot: one step down, to 60, 45, 30 or 20 FPS, and no further however long it stays hot, as the game should still
 * play well. Cool for {@link #COOL_MS}: the player's own limit again. Each time it has to go down once more, the phone has
 * to stay cool twice as long before the limit comes back, so the game does not change its pace every few minutes. A limit
 * the player sets meanwhile is left alone until the game ends ({@link #chosen}). Pure Java (JVM-testable).
 */
final class AgvnHeatStep {
    private static final int[] STEPS = {60, 45, 30, 20};
    /** A step is this much of what the game reaches, at most: less of a cut would not cool the phone. */
    private static final double AT_MOST = 0.85;
    /** A game this near its limit runs at it. */
    private static final double AT_LIMIT = 0.9;
    static final long COOL_MS = 60_000, COOL_MAX_MS = 16 * COOL_MS;

    private int own, held;
    private long coolSinceMs, coolMs;
    private boolean leftAlone;

    /** The limit held for heat; 0 while the game runs at the player's own. */
    int held() {
        return held;
    }

    /**
     * The limit the game runs at now that the menu gives {@code limit} (0 = none) as the player's. His own one again is no
     * change, as the menu gives it whatever he touches there: the lower one stays. Any other is his from here on, the one
     * held for heat too.
     */
    int chosen(int limit) {
        if (held == 0) return limit;
        if (limit == own) return held;
        held = 0;
        leftAlone = true;
        return limit;
    }

    /**
     * The limit the game runs at from now on (0 = none). {@code limit}: the one it runs at; {@code fps}: the frame rate it
     * reaches, -1 when not known.
     */
    int next(long nowMs, int limit, double fps, boolean hot, boolean cool) {
        if (leftAlone) return limit;
        if (held == 0) {
            int lower = hot ? below(limit, fps) : 0;
            if (lower == 0) return limit;
            own = limit;
            held = lower;
            coolSinceMs = -1;
            coolMs = coolMs == 0 ? COOL_MS : Math.min(2 * coolMs, COOL_MAX_MS);
            return held;
        }
        if (!cool) coolSinceMs = -1;
        else if (coolSinceMs < 0) coolSinceMs = nowMs;
        return cool && nowMs - coolSinceMs >= coolMs ? giveBack(limit) : held;
    }

    /** The player's own limit, where the game does not run at it already: the phone has cooled, or the switch is off. */
    int giveBack(int limit) {
        int back = held > 0 ? own : limit;
        held = 0;
        leftAlone = false; // the switch, off and on again, starts anew
        return back;
    }

    /** The step below what a game reaches under {@code limit}; 0 when there is none. */
    static int below(int limit, double fps) {
        int most = limit > 0 ? limit : STEPS[0];
        double reached = fps >= STEPS[STEPS.length - 1] && (limit == 0 || fps < limit * AT_LIMIT) ? fps : most;
        for (int step : STEPS) if (step <= reached * AT_MOST) return step;
        return 0;
    }
}
