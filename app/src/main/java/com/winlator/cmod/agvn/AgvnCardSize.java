/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * How large the covers in the library are on a tablet or an open folding phone. There the size made for a phone gave seven
 * small columns; the player may choose another. On a phone they stay as they were, whichever way it is held. Pure Java.
 */
public enum AgvnCardSize {
    SMALL(172), MEDIUM(220), LARGE(290);

    /** From here on Android counts a screen as a tablet's: its shorter side, in dp. */
    private static final int WIDE = 600;
    /** A cover on a phone; and where letters are large, as a cover's words lie on the cover. */
    private static final int PHONE = 172, LARGE_LETTERS = 240;
    /** A game's row in the list. */
    private static final int ROW = 360;
    private final int width;

    AgvnCardSize(int width) {
        this.width = width;
    }

    /** {@code shorter}: the shorter side of the screen, or of the app's part of it, in dp. */
    public static boolean wide(int shorter) {
        return shorter >= WIDE;
    }

    /** The least width of a card in dp; as many columns as fit are shown. */
    public int cell(boolean covers, int shorter, float fontScale) {
        if (!covers) return ROW;
        int cell = wide(shorter) ? width : PHONE;
        return fontScale > 1.3f ? Math.max(cell, LARGE_LETTERS) : cell;
    }

    /** The size the player chose last ({@code saved}), else the middle one. */
    public static AgvnCardSize of(String saved) {
        for (AgvnCardSize size : values()) if (size.name().equals(saved)) return size;
        return MEDIUM;
    }
}
