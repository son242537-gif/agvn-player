/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** When the layer over a stopped game shows: ⏸ is pressed in the menu, which has to close first. */
public class AgvnPausedCoverTest {
    @Test
    public void aStoppedGameIsCovered() {
        assertTrue(AgvnPausedCover.up(true, 0f));
        assertFalse(AgvnPausedCover.up(false, 0f));
    }

    @Test
    public void theMenuIsNeverUnderTheCover() {
        assertFalse("⏸ was just pressed, the menu is still open", AgvnPausedCover.up(true, 1f));
        assertFalse("Back opens the menu over a stopped game", AgvnPausedCover.up(true, 0.01f));
        assertFalse(AgvnPausedCover.up(false, 1f));
    }

    /** A warning that was up as ⏸ was pressed lay under the layer: a tap on "Thoát game" went on with the game. */
    @Test
    public void aWarningStaysAboveIt() throws IOException {
        String cover = new String(Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/agvn/AgvnPausedCover.java").toPath()), StandardCharsets.UTF_8);
        int added = cover.indexOf("activity.addContentView(cover,"), shown = cover.indexOf("cover.setVisibility(");
        int front = cover.indexOf("if (isUp()) AgvnWarningBar.toFront(activity);");
        assertTrue("each time it shows, the first time too", 0 < added && added < shown && shown < front);
        String screen = new String(Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/XServerDisplayActivity.java").toPath()), StandardCharsets.UTF_8);
        assertTrue("the touches come through", screen.contains("if (isPaused && !agvnPausedCover.isUp() && "));
    }
}
