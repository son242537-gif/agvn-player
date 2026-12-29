/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/** How high the buttons of {@link AgvnMenuRail} are. Pure Java. */
final class AgvnMenuFit {
    /** An icon, its word and some air, in dp: more on a tall screen would only tear them apart. */
    static final int TALLEST = 56;

    private AgvnMenuFit() {}

    /** The height of each of {@code buttons} in {@code room} px, so that all are in view. */
    static int button(int room, int buttons, float density) {
        return Math.min(Math.max(room, 0) / Math.max(buttons, 1), Math.round(TALLEST * density));
    }
}
