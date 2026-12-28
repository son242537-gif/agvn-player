/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** What the player turns on or off in the in-game menu comes back at the game's next start. */
public class AgvnMenuChoicesTest {
    @Test
    public void fullScreenComesBackAsLeft() {
        assertTrue(AgvnFullscreen.stretch(AgvnMenuChoices.stored(AgvnFullscreen.EXTRA, true), false, false));
        assertFalse("turned off here, whatever the environment and \"Toàn màn hình cho mọi game\" say",
                AgvnFullscreen.stretch(AgvnMenuChoices.stored(AgvnFullscreen.EXTRA, false), true, true));
    }

    @Test
    public void theOthersAreStoredAsTheLibraryStoresThem() {
        for (String key : new String[]{AgvnMenuChoices.RELATIVE_MOUSE, AgvnMenuChoices.MOUSE_OFF, AgvnMenuChoices.SOFT_STRETCH}) {
            assertEquals("1", AgvnMenuChoices.stored(key, true));
            assertNull("off leaves nothing behind", AgvnMenuChoices.stored(key, false));
        }
    }

    @Test
    public void aGameAddedAgainKeepsAllFour() {
        Map<String, String> old = new HashMap<>();
        for (String key : new String[]{AgvnMenuChoices.RELATIVE_MOUSE, AgvnMenuChoices.MOUSE_OFF, AgvnMenuChoices.SOFT_STRETCH,
                AgvnFullscreen.EXTRA}) old.put(key, AgvnMenuChoices.stored(key, true));
        assertEquals(old, AgvnReimport.kept(old, Collections.emptyMap()));
    }
}
