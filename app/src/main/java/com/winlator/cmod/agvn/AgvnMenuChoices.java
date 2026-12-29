/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.widget.CompoundButton;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;

import java.util.Objects;

/**
 * What the player turns on or off in the in-game menu stays with the game: "Chuột tương đối", "Tắt chuột", "Bật/tắt toàn
 * màn hình" and "Kéo giãn mềm" changed the running game only and were gone the next time, while the picture settings
 * beside them were kept. The first three are the game's own settings in the library, so both places show the same.
 */
public final class AgvnMenuChoices {
    public static final String RELATIVE_MOUSE = "enableRelativeMouse", MOUSE_OFF = "disableMouse";
    /** "Kéo giãn mềm": how the full screen is drawn. The library has no switch for it. */
    public static final String SOFT_STRETCH = "agvnSoftStretch";

    private AgvnMenuChoices() {}

    /** The menu shows the game's choices, and its soft stretch comes back. Once, when the game's screen is set up. */
    public static void restore(XServerDisplayActivity activity) {
        Shortcut game = activity.agvnShortcut();
        if (game == null) return;
        check(activity.findViewById(R.id.SWRelativeMouse), game, RELATIVE_MOUSE);
        check(activity.findViewById(R.id.SWDisableMouse), game, MOUSE_OFF);
        CompoundButton softStretch = activity.findViewById(R.id.BTItemSoftStretch);
        if (softStretch == null || !game.getExtra(SOFT_STRETCH).equals("1")) return;
        if (activity.getXServerView().isFullscreen()) softStretch.setChecked(true);
        else keep(game, SOFT_STRETCH, false); // the library turned the full screen off since
    }

    private static void check(CompoundButton menu, Shortcut game, String key) {
        if (menu != null) menu.setChecked(game.getExtra(key).equals("1"));
    }

    /** The player turned {@code key} {@code on} or off; {@code game}: null on an environment's own desktop. */
    public static void keep(Shortcut game, String key, boolean on) {
        if (game == null || Objects.equals(game.getExtra(key, null), stored(key, on))) return;
        game.putExtra(key, stored(key, on));
        game.saveData();
    }

    /**
     * The full screen was turned on or off. Turned off, the soft stretch ({@code soft}: it is on) goes too: it went on
     * filling the width while the touches were read for the picture between its black bars.
     */
    public static void fullscreen(XServerDisplayActivity activity, boolean soft) {
        boolean on = activity.getXServerView().isFullscreen();
        keep(activity.agvnShortcut(), AgvnFullscreen.EXTRA, on);
        if (soft && !on) activity.<CompoundButton>findViewById(R.id.BTItemSoftStretch).setChecked(false);
    }

    /** As the library's settings store it: a full screen turned off is a choice too, against the one for all games. */
    static String stored(String key, boolean on) {
        return on ? "1" : key.equals(AgvnFullscreen.EXTRA) ? "0" : null;
    }
}
