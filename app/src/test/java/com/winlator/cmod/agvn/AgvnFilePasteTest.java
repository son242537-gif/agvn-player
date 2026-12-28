/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnUnpackFixtures.bytes;
import static com.winlator.cmod.agvn.AgvnUnpackFixtures.read;
import static com.winlator.cmod.agvn.AgvnUnpackFixtures.write;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.cmod.agvn.AgvnFilePaste.Spot;

import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/** Pasting and deleting in the file manager: what the player did not mean stays. */
public class AgvnFilePasteTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** Cancels ({@code fail}: breaks) once {@code after} bytes are copied. */
    private static AgvnFilePaste.Listener stop(long after, boolean fail) {
        return new AgvnFilePaste.Listener() {
            private long done;

            @Override
            public void onProgress(long doneBytes, long totalBytes) {
                done = doneBytes;
                if (fail && done >= after) throw new IllegalStateException("card pulled out");
            }

            @Override
            public boolean cancelled() {
                return !fail && done >= after;
            }
        };
    }

    private static final AgvnFilePaste.Listener QUIET = stop(Long.MAX_VALUE, false);

    private File file(File dir, String path, String text) throws IOException {
        return write(new File(dir, path), bytes(text));
    }

    /** A game with a save and a mod of the player's, and a newer copy of it elsewhere. */
    private File[] gameAndUpdate() throws IOException {
        File games = tmp.newFolder("AGVN"), download = tmp.newFolder("Download");
        file(games, "Hoa/Hoa.exe", "old");
        file(games, "Hoa/save/1.sav", "my save");
        file(games, "Hoa/data/mod.txt", "my mod");
        file(download, "Hoa/Hoa.exe", "new");
        file(download, "Hoa/data/map.bin", "new map");
        return new File[]{new File(download, "Hoa"), new File(games, "Hoa")};
    }

    private static void assertUntouched(File game) throws IOException {
        assertEquals("old", read(new File(game, "Hoa.exe")));
        assertEquals("my save", read(new File(game, "save/1.sav")));
        assertEquals("my mod", read(new File(game, "data/mod.txt")));
        assertFalse(new File(game, "data/map.bin").exists());
        assertEquals("nothing left beside it", 1, game.getParentFile().list().length);
    }

    private static void assertMerged(File game) throws IOException {
        assertEquals("a file of the same name is replaced", "new", read(new File(game, "Hoa.exe")));
        assertEquals("new map", read(new File(game, "data/map.bin")));
        assertEquals("the save stays", "my save", read(new File(game, "save/1.sav")));
        assertEquals("the mod stays", "my mod", read(new File(game, "data/mod.txt")));
        assertEquals("nothing left beside it", 1, game.getParentFile().list().length);
    }

    @Test
    public void pastingOverAGameKeepsItsOtherFiles() throws Exception {
        File[] f = gameAndUpdate();
        assertEquals(Spot.TAKEN, AgvnFilePaste.spot(f[0], f[1].getParentFile()));
        file(f[1].getParentFile(), AgvnFilePaste.PARTIAL + "/half.bin", "left by a run the phone killed");
        assertTrue(AgvnFilePaste.run(f[0], f[1], false, QUIET));
        assertMerged(f[1]);
        assertEquals("a copy leaves its source", "new", read(new File(f[0], "Hoa.exe")));
    }

    @Test
    public void aCancelledOrBrokenPasteTakesBackOnlyWhatItWrote() throws Exception {
        File[] f = gameAndUpdate();
        assertFalse(AgvnFilePaste.run(f[0], f[1], true, false, stop(1, false)));
        assertUntouched(f[1]);
        try {
            AgvnFilePaste.run(f[0], f[1], true, false, stop(1, true));
            fail();
        } catch (IllegalStateException expected) {
            assertUntouched(f[1]);
        }
        File free = new File(f[1].getParentFile(), "Hoa (1)");
        assertFalse(AgvnFilePaste.run(f[0], free, false, stop(1, false)));
        assertUntouched(f[1]); // half a copy is no game: it is gone too
        assertEquals("the source is whole", "new", read(new File(f[0], "Hoa.exe")));
        assertEquals("new map", read(new File(f[0], "data/map.bin")));
    }

    @Test
    public void aFolderIsNeverPastedIntoItself() throws Exception {
        File[] f = gameAndUpdate();
        assertEquals(Spot.INSIDE, AgvnFilePaste.spot(f[1], f[1]));
        assertEquals(Spot.INSIDE, AgvnFilePaste.spot(f[1], new File(f[1], "data")));
        assertEquals("beside itself: under another name only", Spot.SAME, AgvnFilePaste.spot(f[1], f[1].getParentFile()));
        assertEquals("a longer name is another folder", Spot.FREE, AgvnFilePaste.spot(f[1], tmp.newFolder("AGVN", "Hoa 2")));
        for (File into : new File[]{f[1], new File(f[1], "data/Hoa")}) {
            try {
                AgvnFilePaste.run(f[1], into, true, QUIET);
                fail();
            } catch (IOException expected) {
                assertEquals("my save", read(new File(f[1], "save/1.sav")));
                assertFalse(new File(f[1], "data/Hoa").exists());
            }
        }
    }

    @Test
    public void aMoveIsPutTogetherToo() throws Exception {
        File[] f = gameAndUpdate();
        assertTrue(AgvnFilePaste.run(f[0], f[1], true, QUIET));
        assertMerged(f[1]);
        assertFalse("moved", f[0].exists());
        File out = new File(tmp.newFolder("card"), "Hoa");
        assertTrue("to another storage: by a copy", AgvnFilePaste.run(f[1], out, true, false, QUIET));
        assertMerged(out);
        assertFalse(f[1].exists());
    }

    @Test
    public void aFileAndAFolderOfOneNameStayBothThere() throws Exception {
        File[] f = gameAndUpdate();
        file(f[0], "save", "a file here, a folder there");
        assertFalse(AgvnFilePaste.fits(new File(f[0], "save"), new File(f[1], "save")));
        assertTrue(AgvnFilePaste.run(f[0], f[1], false, QUIET));
        assertMerged(f[1]);
        assertEquals("a file here, a folder there", read(new File(f[1], "save (2)")));
    }

    @Test
    public void whatALinkLeadsToIsNeitherDeletedNorCopied() throws Exception {
        File phone = tmp.newFolder("phone"), prefix = tmp.newFolder("prefix"), out = tmp.newFolder("out");
        File photo = file(phone, "DCIM/photo.jpg", "a photo of the player");
        file(prefix, "wine/system.reg", "reg");
        File link = new File(prefix, "wine/f_drive");
        link(link, phone);
        assertTrue(AgvnFilePaste.run(new File(prefix, "wine"), new File(out, "wine"), false, QUIET));
        assertEquals("only what is really in it", 1, new File(out, "wine").list().length);
        assertTrue(AgvnFilePaste.run(new File(prefix, "wine"), new File(out, "moved"), true, false, QUIET));
        assertTrue("not copied, so not deleted", AgvnFilePaste.isLink(link));
        file(prefix, "wine/system.reg", "reg");
        AgvnFilePaste.delete(new File(prefix, "wine"), () -> true);
        assertTrue("cancelled", new File(prefix, "wine/system.reg").exists());
        AgvnFilePaste.delete(new File(prefix, "wine"), () -> false);
        assertFalse(new File(prefix, "wine").exists());
        assertEquals("a photo of the player", read(photo));
        try {
            link(link, phone);
            AgvnFilePaste.run(link, new File(out, "f_drive"), false, QUIET);
            fail();
        } catch (IOException expected) {
            assertFalse("a link itself is not pasted", new File(out, "f_drive").exists());
        }
    }

    /** A link to a folder: a symbolic one, or a junction where Windows keeps those from a normal user. */
    static void link(File link, File target) throws Exception {
        link.getParentFile().mkdirs();
        try {
            Files.createSymbolicLink(link.toPath(), target.toPath());
        } catch (IOException e) {
            if (File.separatorChar == '\\')
                new ProcessBuilder("cmd", "/c", "mklink", "/J", link.getPath(), target.getPath()).start().waitFor();
        }
        Assume.assumeTrue("this machine makes links", AgvnFilePaste.isLink(link));
    }
}
