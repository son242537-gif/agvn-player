/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ExternalController;
import com.winlator.cmod.inputcontrols.GamepadState;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The keys a changed gamepad ("Tay cầm") holds in a game, and what the choices offer. */
public class AgvnPadInputTest {
    @Rule public final TemporaryFolder files = new TemporaryFolder();
    private final List<String> sent = new ArrayList<>();
    private final AgvnPadInput.Pad pad = new AgvnPadInput.Pad();
    private String kept;
    private AgvnPadInput input;

    @Before
    public void attach() {
        input = new AgvnPadInput(new Game(), new AgvnLightPrefs(files.getRoot()), null);
    }

    /** Takes keys and no gamepad, as a "Chạy nhẹ" game does. */
    private class Game implements AgvnPadInput.Game {
        @Override public boolean takesPad() { return false; }
        @Override public void pad(int device, GamepadState state) {}
        @Override public void key(Binding key, boolean down, float tilt) { sent.add((down ? "+" : "-") + key.name() + (down ? tilt : "")); }
        @Override public boolean offers(Binding target) { return target.isKeyboard(); }
        @Override public ExternalController bound(int device) { return null; }
        @Override public void keep(String map) { kept = map; }
    }

    private void press(Object... keysAndTilts) {
        Map<Binding, Float> now = new EnumMap<>(Binding.class);
        for (int i = 0; i < keysAndTilts.length; i += 2) now.put((Binding) keysAndTilts[i], (Float) keysAndTilts[i + 1]);
        input.press(pad, now);
    }

    @Test
    public void aKeyGoesDownOnceAndComesUpOnce() {
        press(Binding.KEY_W, 1f);
        press(Binding.KEY_W, 1f);
        press(Binding.KEY_W, 1f, Binding.KEY_D, 1f);
        press(Binding.KEY_D, 1f);
        press();
        press();
        assertEquals(List.of("+KEY_W1.0", "+KEY_D1.0", "-KEY_W", "-KEY_D"), sent);
    }

    @Test
    public void aStickThatTurnsRoundLetsGoFirst() {
        press(Binding.MOUSE_MOVE_LEFT, 0.5f);
        press(Binding.MOUSE_MOVE_LEFT, 0.8f);
        press(Binding.MOUSE_MOVE_RIGHT, 0.3f);
        assertEquals(List.of("+MOUSE_MOVE_LEFT0.5", "+MOUSE_MOVE_LEFT0.8", "-MOUSE_MOVE_LEFT", "+MOUSE_MOVE_RIGHT0.3"), sent);
    }

    @Test
    public void whatIsSetIsKeptForTheGame() {
        AgvnPadMap map = new AgvnPadMap();
        map.set(Binding.GAMEPAD_BUTTON_A, Binding.KEY_Z);
        input.set(map);
        assertEquals("GAMEPAD_BUTTON_A=KEY_Z;", kept);
        input.set(new AgvnPadMap());
        assertEquals("", kept);
        input.setDead(0.4f);
        assertEquals("for every game", 0.4f, new AgvnPadInput(new Game(), new AgvnLightPrefs(files.getRoot()), null).dead(), 0);
    }

    @Test
    public void aGameThatIsGivenKeysOnlyIsOfferedNoOtherButton() {
        assertTrue(AgvnPadPick.others(new Game(), Binding.GAMEPAD_BUTTON_A).isEmpty());
        List<Binding> all = AgvnPadPick.others(new Game() {
            @Override public boolean offers(Binding target) { return true; }
        }, Binding.GAMEPAD_BUTTON_A);
        assertFalse("not itself", all.contains(Binding.GAMEPAD_BUTTON_A));
        assertEquals("eleven buttons and the d-pad", 15, all.size());
    }
}
