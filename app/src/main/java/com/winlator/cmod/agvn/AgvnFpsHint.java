/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.widget.TextView;

import com.winlator.cmod.R;

/**
 * One line under the in-game "Giới hạn FPS": a strong phone starts most games at 30 FPS ({@link AgvnQuality}) and could
 * often run them at 60, which nothing told the player. Shown only there, while the limit is lower than 60; the app asks
 * nothing during play and raises nothing by itself.
 */
public final class AgvnFpsHint extends TextView {
    private final DeviceTier tier;

    public AgvnFpsHint(Context context, int color) {
        super(context);
        tier = DeviceTierManager.current(context);
        setText(R.string.agvn_nc_try_60);
        setTextColor(color);
        setTextSize(12);
    }

    /** {@code limit}: the FPS chosen now, 0 for none. */
    public void show(int limit) {
        setVisibility(helps(tier, limit) ? VISIBLE : GONE);
    }

    static boolean helps(DeviceTier tier, int limit) {
        return tier == DeviceTier.FLAGSHIP && limit > 0 && limit < AgvnFrameLock.FPS;
    }
}
