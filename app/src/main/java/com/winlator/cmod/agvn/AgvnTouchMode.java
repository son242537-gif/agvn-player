/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

/**
 * "Cách chạm" ({@link AgvnTouchDialog}): what a finger on a Windows game's picture does, kept for the game. It was read
 * once as the game started, from a switch in the library that knows two ways, so a game that explains its items only while
 * the mouse rests on them could not be played by touch: a finger pressed them. The first and the last way are that switch
 * ({@link #SIM}), so both places show the same. {@link AgvnTouchPress} makes the presses.
 */
public enum AgvnTouchMode {
    /** The finger is the left button: a touch clicks there, a drag drags. */
    TAP(R.string.agvn_nc_touch_tap, R.string.agvn_nc_touch_tap_note),
    /** The finger takes the pointer along and presses nothing; a tap clicks there. */
    POINT(R.string.agvn_nc_touch_point, R.string.agvn_nc_touch_point_note),
    /** The finger pushes the pointer, as on a laptop; a tap clicks where the pointer is. */
    PAD(R.string.agvn_nc_touch_pad, R.string.agvn_nc_touch_pad_note);

    /** The library's "Giả lập màn hình cảm ứng"; {@link #POINT} is that one with {@link #EXTRA_POINT}. */
    static final String SIM = "simTouchScreen", EXTRA_POINT = "agvnTouchPoint";
    /** "Nhấn giữ là chuột phải", off unless the player turns it on: a finger that stays then drags nothing. */
    static final String EXTRA_HOLD = "agvnTouchHoldRight";

    final int title, note;

    AgvnTouchMode(int title, int note) {
        this.title = title;
        this.note = note;
    }

    /** The game's; {@code game}: null on an environment's own desktop. */
    public static AgvnTouchMode of(Shortcut game) {
        return game == null ? PAD : of(game.getExtra(SIM), game.getExtra(EXTRA_POINT));
    }

    static AgvnTouchMode of(String sim, String point) {
        return !sim.equals("1") ? PAD : point.equals("1") ? POINT : TAP;
    }

    static boolean holdsRight(Shortcut game) {
        return game != null && game.getExtra(EXTRA_HOLD).equals("1");
    }

    /** What {@link #of(String, String)} reads back: {@link #SIM} and {@link #EXTRA_POINT}, the latter null for none. */
    String[] stored() {
        return new String[]{this == PAD ? "0" : "1", this == POINT ? "1" : null};
    }

    void keep(Shortcut game, boolean holdRight) {
        if (game == null) return;
        String[] stored = stored();
        game.putExtra(SIM, stored[0]);
        game.putExtra(EXTRA_POINT, stored[1]);
        game.putExtra(EXTRA_HOLD, holdRight ? "1" : null);
        game.saveData();
    }
}
