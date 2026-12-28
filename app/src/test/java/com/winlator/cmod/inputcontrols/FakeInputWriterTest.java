/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.inputcontrols;

import static org.junit.Assert.assertEquals;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

public class FakeInputWriterTest {
    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void everythingAtOnceFitsInOneUpdate() {
        GamepadState state = new GamepadState();
        for (int button = 0; button < 10; button++) state.setPressed(button, true);
        state.thumbLX = state.thumbLY = state.thumbRX = state.thumbRY = 1.0f;
        state.triggerL = state.triggerR = 1.0f;
        state.dpad[0] = state.dpad[1] = true;

        FakeInputWriter writer = new FakeInputWriter(folder.getRoot().getPath(), 0);
        writer.writeGamepadState(state); // was a BufferOverflowException, which closed the app
        writer.close();
        // 10 buttons with two events each, 4 stick axes, 2 triggers, 2 d-pad axes and the end mark, 24 bytes each
        assertEquals((10 * 2 + 4 + 2 + 2 + 1) * 24, new File(folder.getRoot(), "event0").length());
    }
}
