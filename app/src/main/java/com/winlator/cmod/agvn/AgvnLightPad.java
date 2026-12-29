/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ExternalController;
import com.winlator.cmod.inputcontrols.GamepadState;

/**
 * "Tay cầm" of a "Chạy nhẹ" game ({@link AgvnPadInput}). Its engine reads the gamepad itself, each in its own way: what
 * the player did not change reaches it as it came, and a changed button is a key of the PC game, as an on-screen one is.
 */
final class AgvnLightPad implements AgvnPadInput.Game {
    private final AgvnLightTools tools;

    private AgvnLightPad(AgvnLightTools tools) {
        this.tools = tools;
    }

    static AgvnPadInput attach(AgvnLightTools tools) {
        return new AgvnPadInput(new AgvnLightPad(tools), tools.prefs, tools.prefs.pad(tools.game)).watch(tools.activity);
    }

    @Override
    public boolean takesPad() {
        return false;
    }

    @Override
    public void pad(int device, GamepadState state) {}

    @Override
    public void key(Binding key, boolean down, float tilt) {
        tools.host.binding(key.name(), down);
    }

    @Override
    public boolean offers(Binding target) {
        return AgvnLightActions.sendable(tools.host.runner(), target.name());
    }

    @Override
    public ExternalController bound(int device) {
        return null;
    }

    @Override
    public void keep(String map) {
        tools.prefs.setPad(tools.game, map);
    }
}
