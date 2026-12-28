/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.cmod.agvn.AgvnSystemInstall.Failure;
import com.winlator.cmod.agvn.AgvnSystemInstall.Problem;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/** The app's own system, upgraded, installed again or missing a part: what the player has there stays. */
public class AgvnSystemUpgradeTest extends AgvnSystemFixture {
    @Test
    public void anUpgradeKeepsWhatIsThePlayers() throws Exception {
        old(21);
        App app = new App(700, "1");
        assertNull(app.run(false, SPARE));
        assertWhole();
        assertPlayersOwnStays();
        assertFalse(new File(root, "usr/lib/old.so").exists());
        assertEquals("the app's own Proton is the new one", 4 * MB, new File(root, "opt/proton-9.0-arm64ec/bin/wine").length());
        assertEquals(1, app.replaced);
    }

    @Test
    public void anUpgradeOnAFullPhoneLeavesTheSystemThatWorks() throws Exception {
        old(21);
        Failure f = new App(50, "1").run(false, SPARE);
        assertEquals(Problem.NO_SPACE, f.problem);
        assertEquals("the old one's 15 MB are free then", (30 - 10) * MB + (12 - 5) * MB + 4 * MB + SPARE, f.need, 1000);
        assertOldStays(21);
        assertPlayersOwnStays();
        // the same for a package that is not in the APK
        assertEquals(Problem.DAMAGED, new App(700, "1", 0).run(false, SPARE).problem);
        assertOldStays(21);
    }

    @Test
    public void anUpgradeFromADamagedPackageIsNotMarkedInstalled() throws Exception {
        for (String at : new String[]{"lib/wine/ntdll.so", "vulkan.so"}) { // Proton, a driver: both were passed over
            old(21);
            Failure f = new App(700, "1").stop(at, new IOException("Corrupted TAR archive.")).run(false, SPARE);
            assertEquals(Problem.DAMAGED, f.problem);
            assertFalse("the next start goes on", image.isValid());
            assertPlayersOwnStays();
            assertNull(new App(700, "1").run(false, SPARE));
            assertWhole();
            assertPlayersOwnStays();
            image.getImgVersionFile().delete();
        }
    }

    @Test
    public void installedAgainItIsAllNew() throws Exception {
        old(22);
        assertEquals(Problem.NO_SPACE, new App(50, "1").run(true, SPARE).problem);
        assertOldStays(22);
        try {
            new App(700, "1").stop("bin/wine", new Closed()).run(true, SPARE);
            fail();
        } catch (Closed expected) {
        }
        assertFalse("closed midway: not whole", image.isValid());
        App next = new App(700, "1");
        assertNull(next.run(false, SPARE));
        assertTrue(next.cutOff);
        assertFalse(next.written.contains("libc.so"));
        assertWhole();
        assertPlayersOwnStays();
        App again = new App(700, "1");
        assertNull(again.run(true, SPARE));
        assertEquals(7, again.written.size());
        assertWhole();
    }

    @Test
    public void aWholeSystemWithoutItsProtonGetsOnlyThat() throws Exception {
        assertNull(new App(700, "1").run(false, SPARE));
        assertTrue(new File(root, "opt/proton-9.0-arm64ec/bin/wine").delete());
        assertTrue(new File(root, "opt/proton-9.0-arm64ec/lib/wine/ntdll.so").delete());
        deleteEmpty(new File(root, "opt/proton-9.0-arm64ec"));
        try {
            new App(700, "1").stop("lib/wine/ntdll.so", new Closed()).run(false, SPARE);
            fail();
        } catch (Closed expected) {
        }
        assertTrue("the next start sees it", AgvnSystemInstall.stateFile(image).isFile());
        App next = new App(700, "2"); // half of it is there: not taken for a whole one
        assertNull(next.run(false, SPARE));
        assertEquals("[wine, ntdll.so]", next.written.toString());
        assertEquals("the games' environments keep their files", 0, next.replaced);
        assertWhole();
    }

    private static void deleteEmpty(File dir) {
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) deleteEmpty(f);
        dir.delete();
    }

    @Test
    public void aMarkCutOffAsItWasWrittenIsNoVersion() throws Exception {
        old(22);
        Files.write(image.getImgVersionFile().toPath(), new byte[0]);
        assertEquals(0, image.getVersion()); // it threw, at every start of the app
        assertNull(new App(700, "1").run(false, SPARE));
        assertWhole();
        assertPlayersOwnStays();
    }
}
