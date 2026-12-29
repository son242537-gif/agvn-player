/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * What the fingers on the on-screen keys of a "Chạy nhẹ" game ({@link AgvnLightKeys}) make of the game's keys: each
 * pressed once and let go once, however many fingers hold it, and down long enough for the game to see it. EasyRPG
 * Player, mkxp-z and RPG Maker's page read the keys once a frame: one pressed and let go between two readings was never
 * there (an adb tap in EasyRPG Player, 29/12/2026; at 20 frames a second a quick tap of a finger). A finger that lifts
 * lets its key go {@link #HOLD} ms after the press at the earliest, later in a slower game ({@link #fps}); a finger that slides on a pad changes the direction
 * at once. A key with "Giữ" ({@link AgvnLightLayout.Element#toggle}) stays down after a tap until the next one, as the
 * Windows controls do ({@link #latch}). Pure Java, on the UI thread.
 */
final class AgvnLightHold {
    /** Two frames of a game at 20 frames a second, as a tap on the game's picture ({@link AgvnTouchMouse#HOLD}). */
    static final int HOLD = 100;
    /**
     * A press of a key with "Giữ" up to this long is a tap, which leaves it down; a longer one holds it only as long as
     * the finger does. These keys knew nothing else before 12/2026: a reader who holds "Tua" still stops with the finger.
     */
    static final int TAP = 500;
    /** A release waits no longer than for a Windows game: a longer press could read as one held. */
    static final int LONGEST = (int) AgvnInputHold.MAX_HOLD_MS;
    private static final String[] NOTHING = new String[0];

    /** Does {@code action} in {@code ms} milliseconds, on the UI thread. */
    interface Later {
        void run(Runnable action, long ms);
    }

    private final AgvnLightKeys.Sink game;
    private final Later later;
    private final LongSupplier clock;
    /** How long a key stays down now: {@link #HOLD}, or more in a game slower than that ({@link #fps}). */
    private volatile long hold = HOLD;
    private final Map<String, Integer> fingers = new HashMap<>();
    private final Map<String, Long> pressedAt = new HashMap<>();
    /** The releases still to come. */
    private final Map<String, Runnable> waiting = new LinkedHashMap<>();
    /** The keys down with no finger on them, by their place in the layout, and what each holds. */
    private final Map<Integer, String[]> latched = new LinkedHashMap<>();

    AgvnLightHold(AgvnLightKeys.Sink game, Later later, LongSupplier clock) {
        this.game = game;
        this.later = later;
        this.clock = clock;
    }

    /**
     * The game draws {@code fps} frames a second; 0 or less when that is not known, or its page stands still. One under
     * 20 gets two of its own frames to see a tap: a web game of 10 may read the keys once in 100 ms. From any thread.
     */
    void fps(int fps) {
        hold = fps <= 0 ? HOLD : Math.max(HOLD, Math.min(LONGEST, 2000 / fps));
    }

    /** A finger held the bindings {@code before} and holds {@code after} now; {@code lifted}: it left the screen. */
    void change(String[] before, String[] after, boolean lifted) {
        Set<String> old = new LinkedHashSet<>(Arrays.asList(before)), now = new LinkedHashSet<>(Arrays.asList(after));
        for (String b : old) if (!now.contains(b) && fingers.merge(b, -1, Integer::sum) == 0) release(b, lifted);
        for (String b : now) if (!old.contains(b) && fingers.merge(b, 1, Integer::sum) == 1) press(b);
    }

    /**
     * The finger on key {@code key}, one with "Giữ", is about to lift from {@code bindings}: after a tap they stay down
     * without it, and if they did so already they go up with it.
     */
    void latch(int key, String[] bindings) {
        String[] down = latched.remove(key);
        if (down != null) {
            change(down, NOTHING, false);
        } else if (bindings.length > 0 && clock.getAsLong() - pressedAt.get(bindings[0]) <= TAP) {
            latched.put(key, bindings);
            change(NOTHING, bindings, false);
        }
    }

    /** What key {@code key} holds without a finger; nothing when it does not. */
    String[] latched(int key) {
        return latched.getOrDefault(key, NOTHING);
    }

    /** Every key goes up that a tap left down. */
    void unlatch() {
        List<String[]> down = new ArrayList<>(latched.values());
        latched.clear();
        for (String[] bindings : down) change(bindings, NOTHING, false);
    }

    /** Every key whose release still waits goes up now: the game leaves the screen, or its keys do. */
    void flush() {
        for (String b : new ArrayList<>(waiting.keySet())) goUp(b);
    }

    private void press(String binding) {
        if (waiting.containsKey(binding)) goUp(binding); // of a tap right before: the game gets two presses
        pressedAt.put(binding, clock.getAsLong());
        game.press(binding, true);
    }

    private void release(String binding, boolean lifted) {
        long left = hold - (clock.getAsLong() - pressedAt.get(binding));
        if (!lifted || left <= 0) {
            game.press(binding, false);
            return;
        }
        Runnable up = new Runnable() {
            @Override
            public void run() {
                if (waiting.get(binding) == this) goUp(binding); // else it went up already, and may be down again
            }
        };
        waiting.put(binding, up);
        later.run(up, left);
    }

    private void goUp(String binding) {
        waiting.remove(binding);
        game.press(binding, false);
    }
}
