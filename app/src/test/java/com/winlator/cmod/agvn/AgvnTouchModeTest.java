/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnTouchMode.PAD;
import static com.winlator.cmod.agvn.AgvnTouchMode.TAP;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** "Cách chạm": what a finger on a Windows game's picture does, as the game keeps it. */
public class AgvnTouchModeTest {
    @Test
    public void eachWayIsReadBackAsStored() {
        for (AgvnTouchMode mode : AgvnTouchMode.values()) {
            String[] stored = mode.stored();
            assertEquals(mode, AgvnTouchMode.of(stored[0], stored[1] == null ? "" : stored[1]));
        }
    }

    /** The library's "Giả lập màn hình cảm ứng" means what it meant. */
    @Test
    public void gamesAlreadyThereGoOnAsTheyWere() {
        assertEquals(TAP, AgvnTouchMode.of("1", ""));
        assertEquals(PAD, AgvnTouchMode.of("0", ""));
        assertEquals("never set", PAD, AgvnTouchMode.of("", ""));
        assertEquals("turned off in the library since", PAD, AgvnTouchMode.of("0", "1"));
    }

    /** The profile of a Windows game turns the switch on: a touchpad must be a choice against it, not a setting missing. */
    @Test
    public void aGameAddedAgainKeepsIt() {
        for (AgvnTouchMode mode : AgvnTouchMode.values()) {
            Map<String, String> old = new HashMap<>();
            old.put(AgvnTouchMode.SIM, mode.stored()[0]);
            if (mode.stored()[1] != null) old.put(AgvnTouchMode.EXTRA_POINT, mode.stored()[1]);
            old.put(AgvnTouchMode.EXTRA_HOLD, "1");
            Map<String, String> now = new HashMap<>(Collections.singletonMap(AgvnTouchMode.SIM, "1"));
            now.putAll(AgvnReimport.kept(old, Collections.singletonMap(AgvnTouchMode.SIM, "1")));
            assertEquals(old, now);
        }
    }
}
