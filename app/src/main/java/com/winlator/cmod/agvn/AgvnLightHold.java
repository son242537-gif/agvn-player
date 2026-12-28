/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * What the fingers on the on-screen keys of a "Chạy nhẹ" game ({@link AgvnLightKeys}) make of the game's keys: each
 * pressed once and let go once, however many fingers hold it, and down long enough for the game to see it. EasyRPG
 * Player, mkxp-z and RPG Maker's page read the keys once a frame: one pressed and let go between two readings was never
 * there (an adb tap in EasyRPG Player, 29/12/2026; at 20 frames a second a quick tap of a finger). A finger that lifts
 * lets its key go {@link #HOLD} ms after the press at the earliest; a finger that slides on a pad changes the direction
 * at once. Pure Java, on the UI thread.
 */
final class AgvnLightHold {
    /** Two frames of a game at 20 frames a second, as a tap on the game's picture ({@link AgvnTouchMouse#HOLD}). */
    static final int HOLD = 100;

    /** Does {@code action} in {@code ms} milliseconds, on the UI thread. */
    interface Later {
        void run(Runnable action, long ms);
    }

    private final AgvnLightKeys.Sink game;
    private final Later later;
    private final LongSupplier clock;
    private final Map<String, Integer> fingers = new HashMap<>();
    private final Map<String, Long> pressedAt = new HashMap<>();
    /** The releases still to come. */
    private final Map<String, Runnable> waiting = new LinkedHashMap<>();

    AgvnLightHold(AgvnLightKeys.Sink game, Later later, LongSupplier clock) {
        this.game = game;
        this.later = later;
        this.clock = clock;
    }

    /** A finger held the bindings {@code before} and holds {@code after} now; {@code lifted}: it left the screen. */
    void change(String[] before, String[] after, boolean lifted) {
        Set<String> old = new LinkedHashSet<>(Arrays.asList(before)), now = new LinkedHashSet<>(Arrays.asList(after));
        for (String b : old) if (!now.contains(b) && fingers.merge(b, -1, Integer::sum) == 0) release(b, lifted);
        for (String b : now) if (!old.contains(b) && fingers.merge(b, 1, Integer::sum) == 1) press(b);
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
        long left = HOLD - (clock.getAsLong() - pressedAt.get(binding));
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
