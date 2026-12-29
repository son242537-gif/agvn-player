/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.agvn.AgvnNoMedia.Mark;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

public class AgvnNoMediaTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();
    private File internal, card;
    private List<File> volumes;

    @Before
    public void storages() throws IOException {
        internal = tmp.newFolder("0");
        card = tmp.newFolder("1A2B-3C4D");
        volumes = Arrays.asList(internal, card);
    }

    private File game(File volume, String path, String... files) throws IOException {
        File dir = new File(volume, path);
        assertTrue(dir.mkdirs() || dir.isDirectory());
        for (String name : files) {
            File f = new File(dir, name);
            f.getParentFile().mkdirs();
            assertTrue(f.createNewFile());
        }
        return dir;
    }

    private static boolean marked(File dir) {
        return new File(dir, ".nomedia").isFile();
    }

    @Test
    public void aGameCopiedByHandIsMarkedOnce() throws IOException {
        File inDownload = game(internal, "Download/Gemu 日本", "Game.exe", "www/img/pictures/cg01.png", "icon.png");
        assertEquals(Mark.NEW, AgvnNoMedia.mark(inDownload, volumes));
        assertTrue(marked(inDownload));
        assertFalse("Download itself keeps its pictures", marked(new File(internal, "Download")));
        assertEquals("Android is not asked to look again", Mark.HAD, AgvnNoMedia.mark(inDownload, volumes));

        File onCard = game(card, "Game Viet/Truyen", "Truyen.exe");
        assertEquals(Mark.NEW, AgvnNoMedia.mark(onCard, volumes));
        assertFalse("a folder of games is not the game's own", marked(new File(card, "Game Viet")));
    }

    @Test
    public void aFolderSharedWithOtherThingsIsLeftAlone() throws IOException {
        for (String path : new String[]{"Download", "AGVN", "Games", "DCIM/Camera", "Pictures/Game", "Download/Telegram",
                "Telegram/Telegram Files", "Movies/x"}) {
            File dir = game(internal, path, "Game.exe", "data.dll");
            assertEquals(path, Mark.NO, AgvnNoMedia.mark(dir, volumes));
            assertFalse(path, marked(dir));
        }
        File root = game(internal, ".", "Game.exe");
        assertEquals("the storage itself", Mark.NO, AgvnNoMedia.mark(root, volumes));
        assertFalse(marked(root));
        assertEquals(Mark.NO, AgvnNoMedia.mark(card, volumes));
    }

    @Test
    public void aFolderWithThePlayersOwnPicturesIsLeftAlone() throws IOException {
        File beside = game(internal, "Linh tinh", "Game.exe", "IMG_20260102_120000.jpg");
        assertEquals(Mark.NO, AgvnNoMedia.mark(beside, volumes));
        File below = game(internal, "Do cua toi", "Game.exe", "anh/IMG-20260102-WA0003.jpg");
        assertEquals(Mark.NO, AgvnNoMedia.mark(below, volumes));
        assertFalse(marked(beside));
        assertFalse(marked(below));
    }

    @Test
    public void namesOfCamerasAndChatApps() {
        for (String own : new String[]{"IMG_20260102_120000.jpg", "IMG20260102120000.jpg", "PXL_20260102_120000123.jpg",
                "VID_20260102_120000.mp4", "20260102_120000.jpg", "Screenshot_2026-01-02-12-33-44-123_com.app.jpg",
                "Screenshot_20260102-120000.png", "IMG-20260102-WA0003.jpg", "photo_2026-01-02_12-00-00.jpg",
                "z5012345678901_abcdef0123456789.jpg", "FB_IMG_1700000000000.jpg", "received_1234567890.jpeg",
                "IMG_1234.JPG", "DSC_0001.JPG"})
            assertTrue(own, AgvnNoMedia.isPersonal(own));
        for (String game : new String[]{"icon.png", "cover.jpg", "screenshot0001.png", "img_0001.png", "bg01.jpg", "z01.png",
                "Actor1.png", "video.mp4", "opening.mkv", "IMG_20260102_120000.exe", "20th.jpg"})
            assertFalse(game, AgvnNoMedia.isPersonal(game));
    }

    @Test
    public void driveCNeedsNoneAndACardThatIsOutIsTriedAgain() throws IOException {
        File driveC = game(tmp.newFolder("app"), "drive_c/Game", "Game.exe");
        assertEquals(Mark.NO, AgvnNoMedia.mark(driveC, volumes));
        assertFalse(marked(driveC));
        assertEquals(Mark.LATER, AgvnNoMedia.mark(new File("/storage/AAAA-BBBB/Games/X"), volumes));
        assertEquals("deleted from a storage that is there", Mark.NO, AgvnNoMedia.mark(new File(internal, "AGVN/Gone"), volumes));
    }
}
