package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class AgvnWholeButtonsTest {
    private static final File AGVN = new File("src/main/java/com/winlator/cmod/agvn");

    @Test
    public void buttonsUnderEachOtherGetTheRoomOfAll() {
        assertEquals("a row gets its room from Android", 0, AgvnWholeButtons.height(false, 8, 48, 0, 48, 48));
        assertEquals("the space between them takes none", 152, AgvnWholeButtons.height(true, 8, 48, 0, 48, 48));
    }

    /** Boxes whose text is long, or names a button that would be the third. */
    @Test
    public void longQuestionsWithThreeButtonsShowThemAll() throws IOException {
        for (String box : new String[]{"AgvnRemoveEnvironment", "AgvnLightFailure", "AgvnRgssFailure", "AgvnReinstall",
                "AgvnUpdateRetry", "AgvnUpdateInstall", "PreLaunchCheck"})
            assertTrue(box, new String(Files.readAllBytes(new File(AGVN, box + ".java").toPath()), StandardCharsets.UTF_8)
                    .contains("AgvnWholeButtons.show("));
    }
}
