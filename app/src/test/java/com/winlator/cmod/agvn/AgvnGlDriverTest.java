package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Arrays;

public class AgvnGlDriverTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void zinkMarkerChangesSoOldContainersReinstall() {
        assertNotEquals("zink", AgvnGlDriver.marker("zink")); // what containers stored for Ludashi's build
        assertEquals("zink@" + AgvnGlDriver.ZINK_REVISION, AgvnGlDriver.marker("zink"));
        assertEquals("freedreno", AgvnGlDriver.marker("freedreno"));
    }

    @Test
    public void onlyLibgalliumFilesAreRemoved() throws Exception {
        File lib = tmp.newFolder("usr", "lib");
        for (String n : new String[]{"libgallium-24.3.0.so", "libgallium-26.3.0-devel.so", "libGL.so.1.5.0", "libglapi.so.0.0.0", "libgallium.txt"})
            assertTrue(new File(lib, n).createNewFile());
        AgvnGlDriver.removeOldGallium(tmp.getRoot());
        assertFalse(new File(lib, "libgallium-24.3.0.so").exists());
        assertFalse(new File(lib, "libgallium-26.3.0-devel.so").exists());
        assertTrue(new File(lib, "libGL.so.1.5.0").exists());
        assertTrue(new File(lib, "libglapi.so.0.0.0").exists());
        assertTrue(new File(lib, "libgallium.txt").exists());
        AgvnGlDriver.removeOldGallium(tmp.newFolder("empty")); // no usr/lib: nothing to do
    }

    /** As XServerDisplayActivity.extractOpenGLDriver at a game's start; true when it had to put the files there. */
    private boolean start(File root, String driver, boolean unpacks) throws Exception {
        String marker = AgvnGlDriver.marker(driver);
        if (marker.equals(AgvnGlDriver.installed(root))) return false;
        AgvnGlDriver.removeOldGallium(root);
        if (!unpacks) return true;
        assertTrue(new File(root, "usr/lib/libgallium-" + driver + ".so").createNewFile());
        AgvnGlDriver.setInstalled(root, marker);
        return true;
    }

    @Test
    public void gamesOfTwoContainersEachFindTheirDriversFiles() throws Exception {
        File root = tmp.getRoot(), lib = tmp.newFolder("usr", "lib");
        assertTrue("an older app left no mark here", start(root, "freedreno", true)); // container 1's game
        assertFalse("again: nothing to unpack", start(root, "freedreno", true));
        assertTrue(start(root, "zink", true)); // container 2's game, on a phone driver
        assertFalse(new File(lib, "libgallium-freedreno.so").exists());
        // container 1's own mark still said freedreno: its game started on Zink's files
        assertTrue(start(root, "freedreno", true));
        assertTrue(new File(lib, "libgallium-freedreno.so").exists());
        assertFalse(new File(lib, "libgallium-zink.so").exists());

        assertTrue(start(root, "zink", false)); // no room for the files
        assertEquals("an unpack that failed leaves no mark", "", AgvnGlDriver.installed(root));
        assertTrue("the next start tries again", start(root, "freedreno", true));
    }

    @Test
    public void onlyTwoContainersWithAMarkOfTheirOwnMayHaveMixed() {
        assertTrue(AgvnGlDriver.mayHaveMixed(Arrays.asList("zink@3", "zink@3"))); // after the failure all go to Zink
        assertTrue(AgvnGlDriver.mayHaveMixed(Arrays.asList("freedreno", "", "zink@3")));
        assertFalse("the second never started a game", AgvnGlDriver.mayHaveMixed(Arrays.asList("zink@3", "")));
        assertFalse(AgvnGlDriver.mayHaveMixed(Arrays.asList("", "")));
    }
}
