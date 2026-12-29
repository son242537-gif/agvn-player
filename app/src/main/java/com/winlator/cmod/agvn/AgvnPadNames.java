/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ExternalControllerBinding;

/** What the app calls the buttons, sticks and d-pad of a gamepad: "A", "L3 (nhấn cần trái)", "Cần phải ↑". */
public final class AgvnPadNames {
    private static final String[] BUTTONS = {"A", "B", "X", "Y", "L1", "R1", "Select", "Start", "L3", "R3", "L2", "R2"};
    /** Up, right, down, left: the order of Binding's four ways. */
    private static final String[] WAYS = {" ↑", " →", " ↓", " ←"};

    private AgvnPadNames() {}

    /** A gamepad's control, or one way the mouse moves. */
    static String of(Context ctx, Binding b) {
        switch (b) {
            case GAMEPAD_BUTTON_L3: return ctx.getString(R.string.agvn_nc_pad_l3);
            case GAMEPAD_BUTTON_R3: return ctx.getString(R.string.agvn_nc_pad_r3);
            case MOUSE_MOVE_UP: return ctx.getString(R.string.agvn_nc_pad_mouse) + WAYS[0];
            case MOUSE_MOVE_RIGHT: return ctx.getString(R.string.agvn_nc_pad_mouse) + WAYS[1];
            case MOUSE_MOVE_DOWN: return ctx.getString(R.string.agvn_nc_pad_mouse) + WAYS[2];
            case MOUSE_MOVE_LEFT: return ctx.getString(R.string.agvn_nc_pad_mouse) + WAYS[3];
            default:
                int i = AgvnPadMap.index(b);
                return i < AgvnPadMap.BUTTONS ? BUTTONS[i] : ctx.getString(group(i)) + WAYS[i % 4];
        }
    }

    /** The name of the stick or d-pad control {@code i} is a way of. */
    static int group(int i) {
        return i < AgvnPadMap.RIGHT ? R.string.agvn_nc_pad_left : i < AgvnPadMap.DPAD ? R.string.agvn_nc_pad_right
                : R.string.agvn_nc_pad_dpad;
    }

    /** The control {@code item} is about; as upstream writes it for one the app has no name for. */
    public static String of(Context ctx, ExternalControllerBinding item) {
        Binding control = AgvnPadMap.of(item.getKeyCode());
        return control != null ? of(ctx, control) : item.toString();
    }
}
