package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

public class AgvnCoverPickTest {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private static int[] kept(int width, int height) {
        int sample = AgvnCoverPick.sample(width, height), w = width / sample, h = height / sample;
        float scale = AgvnCoverPick.scale(w, h);
        return new int[]{Math.round(w * scale), Math.round(h * scale)};
    }

    @Test
    public void aPhotoIsKeptAtTheSizeOfACover() {
        assertArrayEquals(new int[]{1280, 960}, kept(4000, 3000)); // 12 MP: 5 MB of memory instead of 48
        assertArrayEquals(new int[]{960, 1280}, kept(3000, 4000));
        assertArrayEquals("a very long one", new int[]{1280, 14}, kept(60000, 700));
        assertEquals("not more than twice the size is read", 2, AgvnCoverPick.sample(4000, 3000));
    }

    @Test
    public void aSmallPictureStaysAsItIs() {
        assertArrayEquals(new int[]{600, 900}, kept(600, 900));
        assertArrayEquals(new int[]{1280, 720}, kept(1280, 720));
    }

    @Test
    public void onlyThePlayersPictureIsRemoved() throws IOException {
        File mine = folder.newFile("Game.user.png"), found = folder.newFile("Game.png");
        assertTrue(AgvnCoverPick.remove(mine));
        assertFalse(mine.exists());
        assertFalse(AgvnCoverPick.remove(found));
        assertTrue(found.exists());
    }
}
