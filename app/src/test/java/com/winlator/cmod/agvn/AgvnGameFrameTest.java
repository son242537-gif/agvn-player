/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;

/** A game larger than its screen: its size from its files, the screen that holds it, and when the app gives it that. */
public class AgvnGameFrameTest {
    private static final String WOLF = "WOLFRPG";

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void aWolfGamesOwnSize() {
        // as the plain files of games made with WOLF RPG 3 are: 23 numbers after the texts
        assertEquals("1728x972", AgvnWolfSize.parse(gameDat('U', 40, 23, 1728, 972)));
        assertEquals("1280x960", AgvnWolfSize.parse(gameDat(0, 40, 23, 1280, 960)));
        // an older editor writes fewer: 20 x 15 tiles
        assertEquals("800x600", AgvnWolfSize.parse(gameDat(0, 40, 15, 0, 0)));
        assertEquals("640x480", AgvnWolfSize.parse(gameDat(0, 32, 23, 0, 0)));
    }

    @Test
    public void aFileThatDoesNotTell() {
        byte[] plain = gameDat(0, 40, 23, 1280, 960);
        byte[] locked = plain.clone();
        locked[0] = 0x7a;
        assertNull("protected", AgvnWolfSize.parse(locked));
        for (int cut = 0; cut < plain.length; cut++)
            assertNull("cut at " + cut, AgvnWolfSize.parse(Arrays.copyOf(plain, cut)));
        assertNull("no size at all", AgvnWolfSize.parse(gameDat(0, 0, 0, 0, 0)));
        plain[10] = plain[11] = plain[12] = plain[13] = (byte) 0xff; // a count below zero
        assertNull(AgvnWolfSize.parse(plain));
    }

    @Test
    public void readAsTheGameIsAdded() throws Exception {
        File game = tmp.newFolder("Ice");
        Files.write(new File(game, "Game.exe").toPath(), new byte[]{'M', 'Z'});
        Files.write(new File(game, "GuruguruSMF4.dll").toPath(), new byte[]{'M', 'Z'});
        File data = new File(game, "data/BASICDATA"); // Windows does not mind the case
        assertTrue(data.mkdirs());
        assertNull("not in the folder", AgvnGameFrame.size(GameExeResolver.Engine.WOLFRPG, game));
        Files.write(new File(data, "game.dat").toPath(), gameDat(0, 40, 23, 1280, 960));
        assertEquals("1280x960", AgvnGameImporter.load(game).gameSize);
        assertNull("only for its engine", AgvnGameFrame.size(GameExeResolver.Engine.UNITY, game));
        assertNull(AgvnGameFrame.size(GameExeResolver.Engine.WOLFRPG, new File(tmp.getRoot(), "none")));
    }

    /** WOLF RPG 3 makes a 1728x972 game smaller to fit 1280x720: a 1848x1040 screen would only cost it frames. */
    @Test
    public void aWolf3GameFitsItselfAndKeepsThePhonesScreen() throws Exception {
        File game = tmp.newFolder("Three"), data = new File(game, "Data/BasicData");
        assertTrue(data.mkdirs());
        Files.write(new File(game, "GamePro.exe").toPath(), new byte[]{'M', 'Z'});
        Files.write(new File(game, "GuruguruSMF4.dll").toPath(), new byte[]{'M', 'Z'});
        File dat = new File(data, "Game.dat");
        Files.write(dat.toPath(), gameDat('U', 40, 23, 1728, 972));
        String size = AgvnGameImporter.load(game).gameSize;
        assertNull(size);
        assertEquals("the phone's", "1280x720", AgvnGameFrame.screen(WOLF, "1280x720", size));
        assertEquals("854x480", AgvnGameFrame.screen(WOLF, "854x480", size));
        assertEquals("still known while it runs, should its window be cut", "1728x972", AgvnWolfSize.read(game));
        Files.write(dat.toPath(), gameDat(0, 40, 23, 1728, 972)); // one of WOLF RPG 2 is cut
        assertEquals("1728x972", AgvnGameImporter.load(game).gameSize);
    }

    @Test
    public void itsScreenHoldsIt() {
        assertEquals("1824x1024", AgvnGameFrame.screen(WOLF, "1280x720", "1280x960")); // the words were cut off
        assertEquals("1808x1024", AgvnGameFrame.screen(WOLF, "960x544", "1280x960"));
        assertEquals("1848x1040", AgvnGameFrame.screen(WOLF, "1280x720", "1728x972"));
        // a profile's screen of the game's own size, for an exe without a title bar, stays
        assertEquals("1728x972", AgvnGameFrame.screen(WOLF, "1728x972", "1728x972"));
        assertEquals("1280x1024", AgvnGameFrame.screen(WOLF, "1280x1024", "1280x960"));
        assertEquals("size not read", "1280x720", AgvnGameFrame.screen(WOLF, "1280x720", null));
        assertEquals("1280x1024", AgvnGameFrame.screen(WOLF, null, "1280x720"));
        // KAG3 hangs on a screen of its size (AgvnKirikiriScreen); other engines tell no size
        assertEquals("1400x784", AgvnGameFrame.screen("KIRIKIRI", "1280x720", "1280x720"));
        assertEquals("1280x720", AgvnGameFrame.screen("UNITY", "1280x720", null));
        assertNull(AgvnGameFrame.screen(null, null, null));
    }

    @Test
    public void aWindowWineCutTellsNoSize() {
        // the 1280x960 game on 1280x720: Wine let its window be 1288x732, and on 1288x732 it would be 1288x744
        assertEquals("1824x1024", AgvnGameFrame.holding(1288, 732, 1280, 720, "1280x960"));
        assertEquals("1808x1024", AgvnGameFrame.holding(972, 556, 960, 544, "1280x960")); // cut both ways
        assertEquals("its size not read: a 4:3 picture", "1832x1032", AgvnGameFrame.holding(1288, 732, 1280, 720, ""));
        assertEquals("1400x800", AgvnGameFrame.holding(972, 556, 960, 544, null));
        // a WOLF RPG 3 game makes itself smaller to fit: whole on a screen of its own size
        assertEquals("1848x1040", AgvnGameFrame.holding(1287, 732, 1280, 720, "1728x972"));
        assertEquals("only the title bar", "1400x784", AgvnGameFrame.holding(1288, 732, 1280, 720, "1280x720"));
        assertEquals("shown twice as large", "1832x1032", AgvnGameFrame.holding(1288, 732, 1280, 720, "640x480"));
        // a window left whole by Wine: its own size, as before
        assertEquals("1288x746", AgvnGameFrame.holding(1288, 746, 1280, 720, null));
        assertEquals("1280x960", AgvnGameFrame.holding(1280, 960, 1280, 720, "1280x960"));
    }

    @Test
    public void onlyAFrameClearlyLargerChangesTheScreenByItself() {
        assertTrue(AgvnGameFrame.clearly(1288, 732, 1280, 720, "1280x960"));
        assertTrue(AgvnGameFrame.clearly(972, 556, 960, 544, "1280x720"));
        assertTrue("a borderless window", AgvnGameFrame.clearly(1920, 1080, 1280, 720, null));
        assertTrue(AgvnGameFrame.clearly(1280, 960, 1280, 720, ""));
        assertArrayEquals(new int[]{1280, 960}, AgvnGameFrame.cutPicture(1288, 732, 1280, 720, "1280x960"));
        // a title bar too many stays a question
        assertFalse(AgvnGameFrame.clearly(1288, 746, 1280, 720, null));
        assertFalse(AgvnGameFrame.clearly(1288, 769, 1280, 720, null));
        assertFalse(AgvnGameFrame.clearly(1288, 732, 1280, 720, "1280x720"));
        assertFalse("its size not read", AgvnGameFrame.clearly(1288, 732, 1280, 720, ""));
        assertFalse("WOLF RPG 3 made itself smaller", AgvnGameFrame.clearly(1287, 732, 1280, 720, "1728x972"));
        assertFalse("maximized", AgvnGameFrame.clearly(1292, 732, 1280, 720, null));
        // a backdrop over the desktop is no game's frame
        assertFalse(AgvnGameFrame.clearly(4000, 3000, 1280, 720, null));
        assertFalse(AgvnGameFrame.clearly(2000, 100, 1280, 720, null));
        assertFalse(AgvnGameFrame.clearly(1000, 1000, 1280, 720, null));
    }

    /** A Game.dat with {@code count} numbers after its texts, the 17th and 18th the picture's size. */
    private static byte[] gameDat(int texts, int tile, int count, int width, int height) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int b : new int[]{0, 'W', 0, 0, 'O', 'L', 0, 'F', 'M', texts}) out.write(b);
        int32(out, 3);
        for (int b : new int[]{tile, 8, 1}) out.write(b);
        int32(out, 2);
        for (String text : new String[]{"Game\0", "0000-0000\0"}) {
            int32(out, text.length());
            for (char c : text.toCharArray()) out.write(c);
        }
        int32(out, out.size() + 12 + count * 2 + 8 - 1); // the file's length less one: the two counts and the end follow
        int32(out, 0);
        int32(out, count);
        for (int i = 0; i < count; i++) {
            int n = i == 16 ? width : i == 17 ? height : i;
            out.write(n);
            out.write(n >> 8);
        }
        int32(out, 0);
        int32(out, 0);
        return out.toByteArray();
    }

    private static void int32(ByteArrayOutputStream out, int n) {
        for (int shift = 0; shift < 32; shift += 8) out.write(n >> shift);
    }
}
