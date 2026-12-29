/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * What a download-on-demand part must not do, found by a review before the first build without the parts in the APK:
 * fetch a wrong file again and again, ask for a download the phone has no room to unpack, keep asking after "Để
 * sau", count a fix that never ran as tried, or leave its files behind.
 */
public class AgvnPartLeftoversTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private AgvnPartHost host;
    private File part;
    private long waitBefore;
    private final AtomicBoolean go = new AtomicBoolean();

    @Before
    public void setUp() throws IOException {
        byte[] file = new byte[700_000];
        new Random(11).nextBytes(file);
        host = new AgvnPartHost(file);
        part = new File(tmp.newFolder(), "part.wcp.part");
        waitBefore = AgvnPartFetch.waitMs;
        AgvnPartFetch.waitMs = 5;
    }

    @After
    public void tearDown() throws IOException {
        AgvnPartFetch.waitMs = waitBefore;
        host.close();
    }

    private void refused(long pinned, int requests) throws IOException {
        long[] fetched = {0};
        try {
            AgvnPartFetch.download(host.url(), pinned, part, (have, size) -> fetched[0] = have, go);
            fail("a file of " + host.file.length + " bytes taken for one of " + pinned);
        } catch (AgvnPartFetch.Refused e) {
            assertEquals("not the file the app knows", 0, e.status);
        }
        assertEquals(host.asked.toString(), requests, host.asked.size());
        assertEquals("known from the host's answer, before a byte is fetched", 0, fetched[0]);
        assertFalse("its bytes go", part.exists());
    }

    @Test
    public void aFileOfAnotherSizeOnTheHostIsRefusedAtOnce() throws Exception {
        refused(900_000, 1); // the host's is shorter: this was fetched whole, refused, and fetched again, without end
        host.asked.clear();
        refused(500_000, 1); // the host's is longer
        host.asked.clear();
        // a part left by an older, longer file: the host cannot go on from there, and the start over ends it
        Files.write(part.toPath(), new byte[800_000]);
        refused(900_000, 2);
        assertEquals(700_000, AgvnPartFetch.total("bytes 1000-699999/700000"));
        assertEquals(-1, AgvnPartFetch.total("bytes 1000-699999/*"));
        assertEquals(-1, AgvnPartFetch.total(null));
    }

    @Test
    public void theRoomToUnpackIsAskedForBeforeTheDownload() {
        long mb = 1L << 20, margin = AgvnPartDialog.MARGIN;
        assertEquals(109 * mb + 900 * mb + margin, AgvnPartDialog.need(109 * mb, 0, 900 * mb));
        long resumed = AgvnPartDialog.need(109 * mb, 100 * mb, 900 * mb);
        assertEquals("what came before counts", 9 * mb + 900 * mb + margin, resumed);
        assertEquals(margin, AgvnPartDialog.need(109 * mb, 200 * mb, -1));
        // each caller names what its part takes to unpack
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        assertTrue(source(dir + "AgvnWine10.java").contains("await(asker, AgvnParts.PROTON10, NEEDED_BYTES)"));
        assertTrue(source(dir + "AgvnWine11.java").contains("await(asker, AgvnParts.PROTON11, NEEDED_BYTES)"));
        assertTrue(source(dir + "AgvnWineMono.java").contains("await(a, AgvnParts.MONO, UNPACKED_BYTES)"));
        assertTrue(source(dir + "AgvnRenpy86Gate.java").contains("await(this, AgvnParts.RENPY86, AgvnRenpy86.UNPACKED_BYTES, later)"));
    }

    @Test
    public void aWineThatDidNotComeIsNotAskedForAtEveryStartNorCountedAsTried() {
        // "wine-new" is on only when the game runs on Proton 10 (or went on to 11); "wine-11" only on Proton 11
        assertFalse(AgvnRepairCheck.onWine(AgvnWine10Fix.ID, false, false));
        assertTrue(AgvnRepairCheck.onWine(AgvnWine10Fix.ID, true, false));
        assertTrue(AgvnRepairCheck.onWine(AgvnWine10Fix.ID, false, true));
        assertFalse(AgvnRepairCheck.onWine(AgvnWine11Fix.ID, true, false));
        assertTrue(AgvnRepairCheck.onWine(AgvnWine11Fix.ID, false, true));
        assertTrue("every other fix is not a Wine's matter", AgvnRepairCheck.onWine("wined3d", false, false));
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        for (String name : new String[] {"AgvnWine10Fix.java", "AgvnWine11Fix.java"}) {
            String fix = source(dir + name);
            assertTrue(name, fix.contains("            s.putExtra(EXTRA_WANTED, null);\n")
                    || fix.contains("                s.putExtra(EXTRA_WANTED, null);\n"));
            boolean stays = fix.contains("if (fetched) s.putExtra(EXTRA_WANTED");
            assertFalse(name + ": the mark stays after \"Để sau\"", stays);
            assertTrue(name, fix.contains("AgvnRepairCheck.notFetched(a, s, ID);"));
        }
        assertTrue(source(dir + "AgvnRepairCheck.java").contains(
                "if (!onWine(id, AgvnWine10.runs(s.container), AgvnWine11.runs(s.container))) return false;"));
    }

    @Test
    public void whatNoDownloadGoesOnWithGivesItsRoomBack() throws Exception {
        File folder = tmp.newFolder("agvn-parts");
        long now = 1_800_000_000_000L, old = now - AgvnParts.STALE_MS - 1000, fresh = now - 3_600_000;
        File monoKept = file(folder, AgvnParts.MONO.file, old);
        File tenWhole = file(folder, AgvnParts.PROTON10.file, old);
        File tenFresh = file(folder, AgvnParts.PROTON11.file, fresh);
        File halfOld = file(folder, AgvnParts.PROTON10.file + ".part", old);
        File halfFresh = file(folder, AgvnParts.MONO.file + ".part", fresh);
        File other = file(folder, "old-part.bin", fresh);
        AgvnParts.cleanup(folder, now);
        assertTrue("Wine Mono's package stays: it is unpacked again for another Wine", monoKept.exists());
        assertTrue(AgvnParts.MONO.kept && !AgvnParts.PROTON10.kept && !AgvnParts.PROTON11.kept);
        assertFalse("never unpacked, for a week", tenWhole.exists());
        assertTrue("downloaded today", tenFresh.exists());
        assertFalse(halfOld.exists());
        assertTrue("a download the player may go on with", halfFresh.exists());
        assertFalse("no part's file", other.exists());
        AgvnParts.cleanup(new File(folder, "none"), now); // no folder yet: nothing to do
        String start = source("src/main/java/com/winlator/cmod/agvn/AgvnUpdateDialogs.java");
        assertTrue(start.contains("AgvnParts.cleanup(activity);"));
    }

    private static File file(File folder, String name, long modified) throws IOException {
        File f = new File(folder, name);
        Files.write(f.toPath(), new byte[3]);
        assertTrue(f.setLastModified(modified));
        return f;
    }

    private static String source(String path) {
        try {
            byte[] bytes = Files.readAllBytes(new File(path).toPath());
            return new String(bytes, StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }
}
