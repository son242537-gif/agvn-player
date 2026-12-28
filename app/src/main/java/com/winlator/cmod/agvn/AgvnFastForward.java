/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * "Tua nhanh": a key the app adds to the key set of an RPG Maker game run by "Chạy nhẹ" (MV/MZ in the page, XP/VX/VX
 * Ace in mkxp-z, 2000/2003 in EasyRPG Player). While it is held, or from two taps to the next one ({@link Lock}), the
 * game runs several of its steps for each picture drawn, to get through a long walk or a slow battle; then it is back
 * to normal (MTool and GVNVH18 Player both have this: docs/agvn/hoc-tu-app-khac.md, A10). The key's binding is no key
 * of a keyboard: {@link AgvnLightTools} takes it out before the runner's keys, and {@link AgvnFastKey} tells the
 * runner ({@link AgvnLightTools.Host#fastForward}). Pure Java.
 */
final class AgvnFastForward {
    static final String BINDING = "AGVN_FAST";
    /** How many times as fast: the speeds to pick from, and the one until the player picks, which every runner has. */
    static final int[] SPEEDS = {2, 3, 4};
    static final int SPEED = 3;
    /** Where the added key goes: at the left edge, above the arrow pad of the RPG key set. */
    static final float X = 0.05f, Y = 0.42f;

    private AgvnFastForward() {}

    /** Adds the key to {@code layout} as {@code label}, unless a key of it has the binding already. */
    static boolean add(AgvnLightLayout layout, String label) {
        for (AgvnLightLayout.Element e : layout.elements) {
            for (String b : e.bindings) if (BINDING.equals(b)) return false;
        }
        AgvnLightLayout.Element key = AgvnLightLayout.Element.button(label, BINDING);
        key.x = X;
        key.y = Y;
        layout.elements.add(key);
        return true;
    }

    /**
     * Whether to add the key as a game starts. A game on the app's own key set gets it at every start. A game with
     * keys the player arranged ({@code own}) gets it once, the first start after this was made ({@code offered}
     * false): from then on those keys are the player's, and a key they took away stays away.
     */
    static boolean adds(boolean own, boolean offered) {
        return !own || !offered;
    }

    /** The game's speed: the one kept for it ({@link AgvnLightPrefs#fastSpeed}) where its runner has it. */
    static int speed(int[] speeds, int kept) {
        for (int speed : speeds) if (speed == kept) return kept;
        return SPEED;
    }

    /** The speed after {@code speed}; after the last one, the first. */
    static int next(int[] speeds, int speed) {
        for (int i = 0; i < speeds.length - 1; i++) if (speeds[i] == speed) return speeds[i + 1];
        return speeds[0];
    }

    /** The key over time: on while it is held; two quick taps lock it on, and the next press only ends that. */
    static final class Lock {
        /** A press up to this long is a tap, and a tap this soon after another one is its second (ms). */
        static final long TAP_MS = 300;
        private static final long NEVER = Long.MIN_VALUE / 2;

        private boolean on, locked, second;
        private long downAt, tapAt = NEVER;

        void key(boolean down, long now) {
            if (down && locked) {
                stop();
            } else if (down) {
                on = true;
                second = now - tapAt <= TAP_MS;
                downAt = now;
            } else if (on && !locked) {
                boolean tap = now - downAt <= TAP_MS;
                on = locked = tap && second;
                tapAt = tap ? now : NEVER;
            }
        }

        void stop() {
            on = locked = false;
            tapAt = NEVER; // the press that ended it is no first tap: two taps to stop would lock it again
        }

        boolean on() {
            return on;
        }

        boolean locked() {
            return locked;
        }
    }
}
