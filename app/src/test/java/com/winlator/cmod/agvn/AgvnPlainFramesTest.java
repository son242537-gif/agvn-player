/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The frames of a Windows game that draws without Vulkan and OpenGL. */
public class AgvnPlainFramesTest {
    private final AgvnPlainFrames frames = new AgvnPlainFrames();

    /** {@code pieces} changes 1 ms apart, {@code times} times {@code every} ms: how many frames were counted. */
    private int play(int window, long from, int times, int every, int pieces) {
        int counted = 0;
        for (int i = 0; i < times; i++)
            for (int p = 0; p < pieces; p++) if (frames.drew(window, from + (long) i * every + p)) counted++;
        return counted;
    }

    @Test
    public void eachPictureCountsOnceAlsoInPieces() {
        assertEquals(60, play(1, 10_000, 60, 16, 1));
        assertEquals(60, play(1, 20_000, 60, 16, 3));
    }

    @Test
    public void aGameWithoutAnyLimitIsNotTakenForOnePicture() {
        assertTrue(play(1, 10_000, 1000, 1, 1) > 300);
    }

    @Test
    public void anotherWindowDoesNotAddToTheGames() {
        assertTrue(frames.drew(1, 10_000));
        assertFalse(frames.drew(2, 10_010));
        assertTrue(frames.drew(1, 10_016));
    }

    @Test
    public void theDesktopThatDrewFirstGivesWayToTheGame() {
        assertTrue(frames.drew(1, 10_000));
        assertTrue(frames.drew(2, 10_000 + AgvnPlainFrames.QUIET));
        assertFalse(frames.drew(1, 10_020 + AgvnPlainFrames.QUIET));
    }
}
