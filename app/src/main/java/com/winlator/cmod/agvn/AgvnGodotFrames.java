/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.SystemClock;

import org.godotengine.godot.Godot;
import org.godotengine.godot.plugin.GodotPlugin;

import javax.microedition.khronos.opengles.GL10;

/**
 * Counts a Godot game's frames, for the HUD and the slow-game check ({@link AgvnLightSlow}): Godot tells its Android
 * plugins each frame, whichever way it draws. Its own --print-fps says the same once a second, in the log and in
 * logcat, where an hour of play would push out what a report needs. The game sees a plugin of this name with nothing
 * in it.
 */
final class AgvnGodotFrames extends GodotPlugin {
    private final AgvnFrameRate rate;

    AgvnGodotFrames(Godot godot, AgvnFrameRate rate) {
        super(godot);
        this.rate = rate;
    }

    @Override
    public String getPluginName() {
        return "AgvnFrames";
    }

    @Override
    public void onGLDrawFrame(GL10 gl) {
        rate.drew(SystemClock.uptimeMillis());
    }

    @Override
    public void onVkDrawFrame() {
        rate.drew(SystemClock.uptimeMillis());
    }
}
