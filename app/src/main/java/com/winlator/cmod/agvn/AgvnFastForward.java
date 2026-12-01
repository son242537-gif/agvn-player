/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * "Tua nhanh": a key the app adds to the key set of an RPG Maker game run by "Chạy nhẹ" (MV/MZ in the page, XP/VX/VX
 * Ace in mkxp-z). While it is held the game runs {@link #SPEED} of its steps for each picture drawn, to get through
 * a long walk or a slow battle; released, it is back to normal (MTool and GVNVH18 Player both have this:
 * docs/agvn/hoc-tu-app-khac.md, A10). The key's binding is no key of a keyboard: {@link AgvnLightTools} takes it out
 * before the runner's keys and tells the runner ({@link AgvnLightTools.Host#fastForward}). Pure Java.
 */
final class AgvnFastForward {
    static final String BINDING = "AGVN_FAST";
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
}
