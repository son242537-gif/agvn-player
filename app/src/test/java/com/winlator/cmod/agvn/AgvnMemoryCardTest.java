/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.agvn.AgvnMemoryCard.Fit;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/** Which game may go to a memory card ({@link AgvnMemoryCard}), and which folder may be moved ({@link AgvnCardMove}). */
public class AgvnMemoryCardTest {
    private static final long GB = 1L << 30;
    private static final File ROOT = new File("/storage/1234-ABCD");

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void theKindOfCardIsRead() {
        String mounts = "/dev/fuse /storage/emulated fuse rw 0 0\n"
                + "/dev/block/vold/public:179,65 /mnt/media_rw/1234-ABCD vfat rw,dirsync 0 0\n"
                + "/dev/block/vold/public:8,1 /mnt/media_rw/5678-EF01 exfat rw 0 0\n"
                + "/dev/fuse /storage/1234-ABCD fuse rw 0 0\n";
        assertArrayEquals(new String[]{"/dev/block/vold/public:179,65", "vfat"}, AgvnMemoryCard.mount(mounts, "1234-ABCD"));
        assertEquals("exfat", AgvnMemoryCard.mount(mounts, "5678-EF01")[1]);
        assertNull("not told", AgvnMemoryCard.mount(mounts, "9999-9999"));
        assertNull(AgvnMemoryCard.mount("", "1234-ABCD"));
        assertTrue("a stick on the USB port", AgvnMemoryCard.isUsb("/dev/block/vold/public:8,1"));
        assertTrue(AgvnMemoryCard.isUsb("/dev/block/vold/public:65,17"));
        assertFalse(AgvnMemoryCard.isUsb("/dev/block/vold/public:179,65"));
        assertFalse(AgvnMemoryCard.isUsb("/dev/block/vold/public:180,8"));
    }

    @Test
    public void whatSpeaksAgainstIt() {
        AgvnMemoryCard fat = new AgvnMemoryCard(ROOT, 20 * GB, "vfat", 33);
        assertEquals(Fit.YES, fat.fit(10 * GB, AgvnMemoryCard.FAT32_LARGEST));
        assertEquals("a file above 4 GB", Fit.BIG_FILE, fat.fit(10 * GB, 4 * GB));
        assertEquals("room comes first: nothing is said of a card that is full", Fit.NO_ROOM, fat.fit(20 * GB, 4 * GB));
        assertEquals(Fit.YES, new AgvnMemoryCard(ROOT, 20 * GB, "exfat", 30).fit(10 * GB, 5 * GB));
        assertEquals("a kind Android does not tell is tried", Fit.YES, new AgvnMemoryCard(ROOT, 20 * GB, null, 30).fit(10 * GB, 5 * GB));
        assertEquals("Android 10", Fit.OLD_ANDROID, new AgvnMemoryCard(ROOT, 20 * GB, "exfat", 29).fit(GB, GB));
        assertTrue(fat.holds(new File(fat.games(), "Hoa")));
        assertFalse(fat.holds(new File("/storage/1234-ABCDE/AGVN/Hoa")));
    }

    @Test
    public void onlyAFolderOfTheGameAloneIsMoved() throws Exception {
        File phone = tmp.newFolder("phone"), card = tmp.newFolder("card");
        List<File> volumes = Arrays.asList(phone, card);
        for (String own : new String[]{"AGVN/Hoa", "Download/Hoa", "Games/Bo/Hoa"}) {
            File dir = new File(phone, own);
            assertTrue(dir.mkdirs());
            assertEquals(own, AgvnCardMove.Not.NONE, AgvnCardMove.check(dir, volumes));
        }
        for (String shared : new String[]{"Download", "AGVN", "DCIM/Hoa"}) {
            File dir = new File(card, shared);
            assertTrue(dir.mkdirs());
            assertEquals(shared, AgvnCardMove.Not.SHARED, AgvnCardMove.check(dir, volumes));
        }
        assertEquals("the storage itself", AgvnCardMove.Not.SHARED, AgvnCardMove.check(card, volumes));
        assertEquals("in the environment", AgvnCardMove.Not.UNKNOWN, AgvnCardMove.check(tmp.newFolder("drive_c"), volumes));
        assertEquals("gone", AgvnCardMove.Not.UNKNOWN, AgvnCardMove.check(new File(phone, "AGVN/Mat"), volumes));
        assertEquals(AgvnCardMove.Not.UNKNOWN, AgvnCardMove.check(null, volumes));
    }

    @Test
    public void theGameIsMeasured() throws Exception {
        File dir = tmp.newFolder("Hoa");
        AgvnUnpackFixtures.write(new File(dir, "Game.exe"), new byte[10]);
        AgvnUnpackFixtures.write(new File(dir, "www/data/big.bin"), new byte[300]);
        AgvnUnpackFixtures.write(new File(dir, "www/a.bin"), new byte[5]);
        long[] size = new long[2];
        AgvnCardMove.measure(dir, size);
        assertArrayEquals(new long[]{315, 300}, size);
    }
}
