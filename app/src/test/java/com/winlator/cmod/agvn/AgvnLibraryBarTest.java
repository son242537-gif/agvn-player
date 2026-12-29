/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** The library held upright: the bar has room for its title, and a card has its game's name once. */
public class AgvnLibraryBarTest {
    @Test
    public void theBarHasThreeButtonsAndTheRestIsInTheMenu() throws Exception {
        // 48 dp each: with a fourth one a phone 360 dp wide has 83 dp left, "Thư viện" takes 76, and 99 in large letters
        assertEquals(3, read("ShortcutsFragment.java").split("SHOW_AS_ACTION_ALWAYS", -1).length - 1);
        String more = read("ui/OrientationOverflowView.java");
        assertTrue(more.contains("AgvnGuideActivity.open(activity)"));
        assertTrue(more.contains("library.setGridView(!library.isGridView())"));
    }

    @Test
    public void theNameIsPrintedByTheCardOnly() throws Exception {
        String painter = read("agvn/AgvnCoverPainter.java");
        assertEquals("only the letter of a cover without an icon", 2, painter.split("drawText\\(", -1).length);
        assertTrue(painter.contains("drawText(AgvnCovers.letter(name)"));
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
