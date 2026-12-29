/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** "Chụp ảnh game": the player says once where the pictures go, and the black bars beside the game stay out. */
public class AgvnShotFileTest {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void whereThePicturesGoIsAskedOnceAndCanBeChanged() throws Exception {
        File files = folder.newFolder("files");
        assertNull("not asked yet", AgvnShotFile.gallery(files));
        AgvnShotFile.choose(files, false);
        assertEquals(Boolean.FALSE, AgvnShotFile.gallery(files));
        AgvnShotFile.choose(files, true);
        assertEquals(Boolean.TRUE, AgvnShotFile.gallery(files));
        Files.write(new File(files, AgvnShotFile.CHOICE_FILE).toPath(), "to=elsewhere".getBytes(StandardCharsets.ISO_8859_1));
        assertNull("a file it does not understand: asked again", AgvnShotFile.gallery(files));
    }

    @Test
    public void theAppsOwnFolderIsHiddenFromTheGallery() throws Exception {
        File pictures = new File(folder.getRoot(), "Pictures"), app = new File(folder.getRoot(), "AGVN-Player");
        File shown = AgvnShotFile.fresh(pictures, app, true, "20261229-101530");
        assertEquals(new File(pictures, "AGVN-Player/AGVN-20261229-101530.png"), shown);
        assertFalse(new File(shown.getParentFile(), ".nomedia").exists());
        File own = AgvnShotFile.fresh(pictures, app, false, "20261229-101530");
        assertEquals(new File(app, "screenshots/AGVN-20261229-101530.png"), own);
        assertTrue(new File(own.getParentFile(), ".nomedia").isFile());
        assertFalse("nor the rest of the app's folder", new File(app, ".nomedia").exists());
    }

    @Test
    public void twoPicturesInTheSameSecondAreBothKept() throws Exception {
        File pictures = folder.newFolder("Pictures"), app = folder.newFolder("AGVN-Player");
        assertEquals("AGVN-20261229-101530.png", AgvnShotFile.fresh(pictures, app, true, "20261229-101530").getName());
        assertEquals("AGVN-20261229-101530-2.png", AgvnShotFile.fresh(pictures, app, true, "20261229-101530").getName());
        assertEquals("AGVN-20261229-101530-3.png", AgvnShotFile.fresh(pictures, app, true, "20261229-101530").getName());
    }

    @Test
    public void theBlackBarsBesideTheGameStayOut() {
        assertEquals("a 4:3 game on a 2400x1080 screen", 480, AgvnShotFile.bar(2400, i -> i < 480 || i >= 1920));
        assertEquals("one line more at one end", 481, AgvnShotFile.bar(2403, i -> i < 481 || i >= 1921));
        assertEquals("a game as wide as the screen", 0, AgvnShotFile.bar(2400, i -> false));
        assertEquals("a dark picture inside its own bars", 480, AgvnShotFile.bar(2400, i -> i < 480 || i >= 1920 || i == 1000));
    }

    @Test
    public void aDarkSceneIsKeptWhole() {
        assertEquals("black all over, between two scenes", 0, AgvnShotFile.bar(2400, i -> true));
        assertEquals("dark at one side only", 0, AgvnShotFile.bar(2400, i -> i < 700));
        assertEquals("more at one side than at the other", 0, AgvnShotFile.bar(2400, i -> i < 700 || i >= 1920));
        assertEquals("one light in the middle of the night", 0, AgvnShotFile.bar(2400, i -> i < 1190 || i >= 1210));
        assertEquals("a single line", 0, AgvnShotFile.bar(1, i -> true));
    }

    /** The menu of a Windows game and the menu of a "Chạy nhẹ" game: the same picture, and a long press asks again. */
    @Test
    public void bothMenusHaveIt() throws Exception {
        for (String menu : new String[]{"AgvnRecordRow", "AgvnLightMenu"}) {
            String code = new String(Files.readAllBytes(
                    new File("src/main/java/com/winlator/cmod/agvn/" + menu + ".java").toPath()), StandardCharsets.UTF_8);
            assertTrue(menu, code.contains("R.string.agvn_nc_shot") && code.contains("AgvnShot.take("));
            assertTrue(menu, code.contains("setOnLongClickListener") && code.contains("AgvnShot.askWhere("));
        }
    }
}
