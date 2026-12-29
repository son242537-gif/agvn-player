/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ControlElement;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Another key for a button of the key editor. */
public class AgvnKeyChordTest {
    private static ControlElement button(String text, Binding... keys) {
        ControlElement button = new ControlElement(null);
        for (int i = 0; i < keys.length; i++) button.setBindingAt(i, keys[i]);
        button.setText(text);
        return button;
    }

    @Test
    public void ctrlGoesDownBeforeTheKeyItIsFor() {
        ControlElement save = button("S", Binding.KEY_S);
        AgvnKeyChord.add(null, save, Binding.KEY_CTRL_L);
        assertEquals(Arrays.asList(Binding.KEY_CTRL_L, Binding.KEY_S), AgvnKeyChord.of(save));
        assertEquals("Ctrl+S", save.getText());
        AgvnKeyChord.add(null, save, Binding.KEY_SHIFT_L);
        assertEquals("Ctrl+Shift+S", save.getText());
        AgvnKeyChord.add(null, save, Binding.KEY_S);
        assertEquals("a key it has is no second one", 3, AgvnKeyChord.of(save).size());
    }

    @Test
    public void thePlayersNameStays() {
        ControlElement skill = button("Đại chiêu", Binding.KEY_Q);
        AgvnKeyChord.add(null, skill, Binding.KEY_E);
        assertEquals("Đại chiêu", skill.getText());
        assertEquals(Arrays.asList(Binding.KEY_Q, Binding.KEY_E), AgvnKeyChord.of(skill));
    }

    @Test
    public void aButtonHoldsNoMoreThanTheEditorShows() {
        ControlElement full = button("", Binding.KEY_A, Binding.KEY_B, Binding.KEY_C, Binding.KEY_D);
        AgvnKeyChord.add(null, full, Binding.KEY_CTRL_L);
        assertEquals(AgvnKeyChord.MOST, AgvnKeyChord.of(full).size());
    }

    @Test
    public void noKeyJoinsAGamepadButtonOrTheMouse() {
        assertEquals(Collections.emptyList(), AgvnKeyChord.of(button("", Binding.GAMEPAD_BUTTON_A)));
        assertTrue("a new button has no key yet", AgvnKeyChord.of(button("")).isEmpty());
        ControlElement mouse = button("", Binding.KEY_A);
        mouse.setMouseMoveMode(true);
        assertTrue(AgvnKeyChord.of(mouse).isEmpty());
    }
}
