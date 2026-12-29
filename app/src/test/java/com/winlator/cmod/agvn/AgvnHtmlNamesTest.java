/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

/** The names of a folder are read once ({@link AgvnHtmlNames}), and never told once they are old. */
public class AgvnHtmlNamesTest {
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void aFolderIsReadOnceUntilItChanges() throws Exception {
        File dir = tmp.newFolder("pictures");
        assertTrue(new File(dir, "Actor1.png").createNewFile());
        assertTrue(dir.setLastModified(1700000000000L));
        assertEquals("Actor1.png", AgvnHtmlNames.find(dir, "ACTOR1.PNG").getName());
        assertNull(AgvnHtmlNames.find(dir, "actor2.png"));
        long now = System.currentTimeMillis();
        AgvnHtmlNames kept = AgvnHtmlNames.of(dir, now);
        assertSame("not read again", kept, AgvnHtmlNames.of(dir, now));
        assertNotSame("but not kept for ever", kept, AgvnHtmlNames.of(dir, now + AgvnHtmlNames.LONGEST));

        assertTrue(new File(dir, "Actor2.png").createNewFile()); // by the game, the app or a file manager
        assertEquals("Actor2.png", AgvnHtmlNames.find(dir, "actor2.png").getName());
        assertNotSame(kept, AgvnHtmlNames.of(dir, now));
        assertTrue(new File(dir, "Actor1.png").delete());
        assertNull(AgvnHtmlNames.find(dir, "actor1.png"));
        assertTrue(new File(dir, "Actor2.png").renameTo(new File(dir, "Actor3.png")));
        assertNull(AgvnHtmlNames.find(dir, "actor2.png"));
        assertEquals("Actor3.png", AgvnHtmlNames.find(dir, "actor3.png").getName());
    }

    /** A memory card that counts whole seconds: the second file leaves the folder's time as the first one set it. */
    @Test
    public void aFolderThatJustChangedIsReadEachTime() throws Exception {
        File dir = tmp.newFolder("save");
        long second = System.currentTimeMillis() / 2000 * 2000;
        assertTrue(new File(dir, "file1.rpgsave").createNewFile());
        assertTrue(dir.setLastModified(second));
        assertNotNull(AgvnHtmlNames.find(dir, "FILE1.rpgsave"));
        assertTrue(new File(dir, "file2.rpgsave").createNewFile());
        assertTrue(dir.setLastModified(second));
        assertNotNull(AgvnHtmlNames.find(dir, "FILE2.rpgsave"));
        AgvnHtmlNames then = AgvnHtmlNames.of(dir, second + AgvnHtmlNames.SETTLED + 1);
        assertSame("kept from then on", then, AgvnHtmlNames.of(dir, second + AgvnHtmlNames.SETTLED + 2));
    }

    @Test
    public void aFolderThatIsNotThereHasNoNames() throws Exception {
        assertNull(AgvnHtmlNames.of(new File(tmp.getRoot(), "none"), 0));
        assertNull(AgvnHtmlNames.find(tmp.newFile("a.txt"), "b"));
    }
}
