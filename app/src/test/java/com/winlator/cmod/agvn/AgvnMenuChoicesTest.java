/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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

    /** "Kéo giãn mềm" was a plain row: nothing in the menu said that it was on, least of all after a restart. */
    @Test
    public void theSoftStretchIsASwitchAsTheMouseRowsAre() throws IOException {
        String menu = new String(Files.readAllBytes(new File("src/main/res/layout/left_sidebar_original.xml").toPath()),
                StandardCharsets.UTF_8).replaceAll("\\s+", " ");
        for (String row : new String[]{"SWRelativeMouse", "SWDisableMouse", "BTItemSoftStretch"})
            assertTrue(row, menu.contains("<Switch android:id=\"@+id/" + row + "\""));
    }
}
