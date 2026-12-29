/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.EncryptionMethod;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Random;
import java.util.function.BooleanSupplier;

/** A set whose archives are deleted one by one, and what is left of it wherever it is stopped ({@link AgvnUnpackSpent}). */
public class AgvnUnpackSpentTest {
    private static final int BIG = 60_000;
    /** Not for the three archives and the game, but for the game when each archive goes. */
    private static final long SHORT = AgvnUnpack.SPARE_BYTES + 2 * BIG + 1_000;

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File downloads, games;
    private final byte[][] data = new byte[3][BIG];
    private int made;

    /** Stops the app as a power cut does: nothing after it runs, not even what tidies up. */
    private static final class PowerCut extends Error {}

    private static class Agreed extends AgvnUnpackFixtures.Quiet {
        final BooleanSupplier cut, cancel;

        Agreed(BooleanSupplier cut, BooleanSupplier cancel) {
            this.cut = cut;
            this.cancel = cancel;
        }

        @Override
        public void onProgress(long doneBytes, long totalBytes, String name) {
            if (cut.getAsBoolean()) throw new PowerCut();
        }

        @Override
        public boolean cancelled() {
            return cancel.getAsBoolean();
        }

        @Override
        public boolean deletesArchives() {
            return true;
        }
    }

    private static Agreed agreed() {
        return new Agreed(() -> false, () -> false);
    }

    @Before
    public void folders() throws Exception {
        downloads = tmp.newFolder("Download");
        games = tmp.newFolder("AGVN");
        for (int i = 0; i < data.length; i++) new Random(i).nextBytes(data[i]);
    }

    private File part(int number, String password) throws Exception {
        File src = tmp.newFolder("src" + made++), out = new File(downloads, "Hoa.part" + number + ".zip");
        AgvnUnpackFixtures.write(new File(src, "Hoa/data" + number + ".bin"), data[number - 1]);
        AgvnUnpackFixtures.write(new File(src, "Hoa/readme.txt"), AgvnUnpackFixtures.bytes("part " + number));
        ZipParameters p = new ZipParameters();
        if (password != null) {
            p.setEncryptFiles(true);
            p.setEncryptionMethod(EncryptionMethod.AES);
        }
        try (ZipFile z = password != null ? new ZipFile(out, password.toCharArray()) : new ZipFile(out)) {
            z.addFolder(new File(src, "Hoa"), p);
        }
        return out;
    }

    private File[] set() throws Exception {
        return new File[]{part(1, null), part(2, null), part(3, null)};
    }

    private void whole(AgvnUnpack.Result r) throws Exception {
        assertEquals(new File(games, "Hoa"), r.dir);
        for (int i = 0; i < 3; i++) assertArrayEquals("data" + (i + 1), data[i], AgvnUnpackFixtures.readBytes(new File(r.dir, "data" + (i + 1) + ".bin")));
        assertEquals("the later archive's", "part 3", AgvnUnpackFixtures.read(new File(r.dir, "readme.txt")));
        assertArrayEquals("only the game is left", new String[]{"Hoa"}, games.list());
        assertEquals(6, r.files);
    }

    private AgvnUnpackException stopped(File picked, String password, AgvnUnpack.Listener listener, long free) {
        try {
            AgvnUnpack.extract(picked, password, games, null, listener, free);
        } catch (AgvnUnpackException e) {
            return e;
        }
        fail("unpacked");
        return null;
    }

    @Test
    public void onlyWithThePlayersYes() throws Exception {
        File[] set = set();
        AgvnUnpackException e = stopped(set[0], null, new AgvnUnpackFixtures.Quiet(), SHORT);
        assertEquals(Reason.NO_SPACE, e.reason);
        assertTrue("the question can be asked", e.fitsDeleting);
        assertEquals("and tells what the app takes for the whole set", 3, e.archives);
        assertEquals(set[2].getName(), e.lastArchive);
        assertFalse(e.kept);
        assertEquals("what a memory card must have room for", 3 * BIG + 18, e.total);
        assertEquals(BIG, e.largest);
        for (File f : set) assertTrue("nothing is deleted without it", f.exists());
        assertEquals(0, games.list().length);
        assertFalse("not enough even so", stopped(set[0], null, new AgvnUnpackFixtures.Quiet(), AgvnUnpack.SPARE_BYTES + 1_000).fitsDeleting);

        AgvnUnpack.Result r = AgvnUnpack.extract(set[0], null, games, null, agreed(), SHORT);
        whole(r);
        assertFalse(set[0].exists());
        assertFalse(set[1].exists());
        assertTrue("the last one is asked about as always", set[2].exists());
        assertEquals("[" + set[2] + "]", r.archiveFiles.toString());
    }

    @Test
    public void withRoomForAllNothingIsAsked() throws Exception {
        File[] set = set();
        whole(AgvnUnpack.extract(set[1], null, games, null, new AgvnUnpackFixtures.Quiet(), AgvnUnpack.SPARE_BYTES + 3 * BIG + 1_000));
        for (File f : set) assertTrue(f.exists());
    }

    @Test
    public void aSetWithAnUnreadableArchiveIsNotDeleted() throws Exception {
        File[] set = set();
        AgvnUnpackFixtures.write(set[2], AgvnUnpackFixtures.bytes("PK\u0003\u0004 not a zip at all"));
        assertFalse(stopped(set[0], null, new AgvnUnpackFixtures.Quiet(), AgvnUnpack.SPARE_BYTES + BIG + 1_000).fitsDeleting);
        stopped(set[0], null, agreed(), AgvnUnpack.SPARE_BYTES + 3 * BIG);
        for (File f : set) assertTrue(f.exists());
        assertEquals(0, games.list().length);
    }

    /** The phone goes off at every step of the work; after each, all of the game is still somewhere, and it is finished. */
    @Test
    public void aPowerCutLosesNothing() throws Exception {
        boolean finished = false;
        int resumed = 0;
        for (int step = 1; !finished; step++) {
            for (File f : games.listFiles()) AgvnUnpackFixtures.delete(f);
            File[] set = set();
            File copy = tmp.newFolder("cut" + step);
            int at = step;
            int[] seen = {0};
            boolean[] cut = {false};
            AgvnUnpack.Listener listener = new Agreed(() -> {
                if (++seen[0] != at) return false;
                try { // what is on the storage at this moment: code after it would tidy up, a power cut does not
                    copyTree(downloads, new File(copy, "Download"));
                    copyTree(games, new File(copy, "AGVN"));
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
                return cut[0] = true;
            }, () -> false);
            try {
                AgvnUnpack.extract(set[0], null, games, null, listener, SHORT);
                finished = true;
            } catch (PowerCut e) {
                assertTrue(cut[0]);
                AgvnUnpackFixtures.delete(downloads);
                AgvnUnpackFixtures.delete(games);
                copyTree(new File(copy, "Download"), downloads);
                copyTree(new File(copy, "AGVN"), games);
                File left = null; // as the app's start finds it, or the player picks it
                for (AgvnUnpackLeftover l : AgvnUnpackLeftover.find(games)) if (l.spent != null) left = l.archive(null);
                if (left != null) resumed++;
                whole(AgvnUnpack.extract(left != null ? left : set[2], null, games, null, agreed(), SHORT));
            }
        }
        assertTrue("stopped after an archive was deleted too: " + resumed, resumed > 3);
    }

    private static void copyTree(File from, File to) throws Exception {
        if (!from.isDirectory()) {
            Files.copy(from.toPath(), to.toPath());
            return;
        }
        assertTrue(to.isDirectory() || to.mkdirs());
        for (File f : from.listFiles()) copyTree(f, new File(to, f.getName()));
    }

    @Test
    public void cancelledItGoesOnLater() throws Exception {
        File[] set = set();
        AgvnUnpackException e = stopped(set[0], null, new Agreed(() -> false, () -> !set[0].exists()), SHORT);
        assertEquals(Reason.CANCELLED, e.reason);
        assertTrue("told that it is kept", e.kept);
        assertTrue(set[1].exists());

        // another archive of the same name does not take its place
        File other = new File(tmp.newFolder("khac"), "Hoa.zip");
        try (ZipFile z = new ZipFile(other)) {
            z.addFile(set[1]);
        }
        AgvnUnpack.Result r = AgvnUnpack.extract(other, null, games, new AgvnUnpackFixtures.Quiet());
        AgvnUnpackFixtures.delete(r.dir);
        File card = tmp.newFolder("card");
        assertEquals("found in whichever games folder it is", games, AgvnUnpackSpent.root(set[2], Arrays.asList(card, games)));
        assertNull(AgvnUnpackSpent.root(set[2], Arrays.asList(card, new File(card, "AGVN"))));
        assertNull(AgvnUnpackSpent.root(other, Arrays.asList(card, games)));
        whole(AgvnUnpack.extract(set[2], null, games, null, agreed(), SHORT));
    }

    @Test
    public void aDamagedOneIsDownloadedAgain() throws Exception {
        File[] set = set();
        byte[] bytes = AgvnUnpackFixtures.readBytes(set[1]);
        bytes[bytes.length / 2] ^= 0x55;
        AgvnUnpackFixtures.write(set[1], bytes);
        AgvnUnpackException e = stopped(set[0], null, agreed(), SHORT);
        assertEquals(Reason.DAMAGED, e.reason);
        assertTrue(e.kept);
        assertTrue("a damaged archive is not deleted", set[1].exists());

        assertTrue(set[1].delete());
        e = stopped(set[2], null, agreed(), SHORT);
        assertEquals("the one to download", "Hoa.part2.zip", e.detail);
        assertTrue(e.kept);
        // the last one is moved away: the set is known to have three
        File away = new File(tmp.getRoot(), "away.zip");
        assertTrue(set[2].renameTo(away));
        part(2, null);
        e = stopped(set[1], null, agreed(), SHORT);
        assertEquals("Hoa.part3.zip", e.detail);
        assertTrue(away.renameTo(set[2]));
        whole(AgvnUnpack.extract(set[1], null, games, null, agreed(), SHORT));
    }

    @Test
    public void anotherPasswordHalfWay() throws Exception {
        part(1, "mot");
        File second = part(2, "hai"), last = AgvnArchiveSeries.last(second);
        assertEquals("one that stands alone", second, new File(downloads, last.getName()));
        File third = part(3, "hai");
        assertEquals(third, AgvnArchiveSeries.last(new File(downloads, "Hoa.part1.zip")));
        AgvnUnpackException e = stopped(third, "mot", agreed(), SHORT);
        assertEquals(Reason.WRONG_PASSWORD, e.reason);
        assertTrue(e.kept);
        whole(AgvnUnpack.extract(third, "hai", games, null, agreed(), SHORT));
    }

    @Test
    public void allArchivesBackBeginAgain() throws Exception {
        File[] set = set();
        stopped(set[0], null, new Agreed(() -> false, () -> !set[0].exists()), SHORT);
        assertNotNull(AgvnUnpackSpent.find(AgvnArchiveSeries.find(set[2]), games));
        part(1, null);
        whole(AgvnUnpack.extract(set[2], null, games, new AgvnUnpackFixtures.Quiet()));
        assertNull(AgvnUnpackSpent.find(AgvnArchiveSeries.find(set[2]), games));
    }
}
