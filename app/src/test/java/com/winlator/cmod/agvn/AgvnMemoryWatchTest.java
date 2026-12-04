/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class AgvnMemoryWatchTest {
    private static final AgvnMemoryRules.Reason NONE = AgvnMemoryRules.Reason.NONE;
    private static final long S = 1000, START = 1_000_000;

    @Test
    public void lowFreeRamWarnsAfterTwoSamplesThenWaits() {
        AgvnMemoryRules rules = new AgvnMemoryRules(11_000); // POCO F8 Pro: warns under 1.1 GB free
        long t = START + 10 * S;
        assertEquals(NONE, rules.feed(t, START, 1000, 3000, t));
        assertEquals(AgvnMemoryRules.Reason.LOW_FREE, rules.feed(t + 5 * S, START, 1000, 3000, t));
        assertEquals("cooldown", NONE, rules.feed(t + 10 * S, START, 1000, 3000, t));
        assertEquals("cooldown", NONE, rules.feed(t + 15 * S, START, 1000, 3000, t));
        assertEquals("under half the last warning's free RAM breaks the cooldown", AgvnMemoryRules.Reason.LOW_FREE,
                rules.feed(t + 20 * S, START, 450, 3000, t));
    }

    @Test
    public void ramThatStaysLowIsToldOnceAndLaterIsKept() {
        // 14/10/2026: free RAM stayed under half the bar's level, and the bar came back 10 s after every "Để sau"
        AgvnMemoryRules rules = new AgvnMemoryRules(11_000);
        long t = START + 10 * S;
        rules.feed(t, START, 450, 3000, t);
        assertEquals(AgvnMemoryRules.Reason.LOW_FREE, rules.feed(t += 5 * S, START, 450, 3000, t));
        for (int i = 0; i < 59; i++) assertEquals("still low, not lower: nothing new", NONE, rules.feed(t += 5 * S, START, 420, 3000, t));
        assertEquals("after the cooldown, told again", AgvnMemoryRules.Reason.LOW_FREE, rules.feed(t += 5 * S, START, 420, 3000, t));
        rules.later(); // "Để sau"
        for (int i = 0; i < 100; i++) assertEquals("for the rest of the game", NONE, rules.feed(t += 5 * S, START, 400, 3000, t));
        assertEquals("unless free RAM halves", AgvnMemoryRules.Reason.LOW_FREE, rules.feed(t += 5 * S, START, 200, 3000, t));
        assertEquals(NONE, rules.feed(t + 5 * S, START, 190, 3000, t));
    }

    @Test
    public void theThresholdFollowsThePhonesRam() {
        AgvnMemoryRules small = new AgvnMemoryRules(5_800); // a 6 GB phone running a big game normally
        assertEquals(600, small.lowFreeMb);
        long t = START + 10 * S;
        assertEquals(NONE, small.feed(t, START, 1000, 3000, t));
        assertEquals(NONE, small.feed(t + 5 * S, START, 1000, 3000, t));
        assertEquals(1200, new AgvnMemoryRules(0).lowFreeMb);
        assertEquals(1200, new AgvnMemoryRules(16_000).lowFreeMb);
    }

    @Test
    public void memoryClimbingWhileIdleIsALeak() {
        // the report: +288 MB every 16 s at a black screen, nobody touching anything
        AgvnMemoryRules rules = new AgvnMemoryRules(11_000);
        AgvnMemoryRules.Reason seen = NONE;
        long used = 500;
        for (long t = START; t <= START + 240 * S && seen == NONE; t += 5 * S) {
            used += 90;
            seen = rules.feed(t, START, 4000, used, START);
        }
        assertEquals(AgvnMemoryRules.Reason.GROWING, seen);
    }

    @Test
    public void loadingOrPlayingIsNotALeak() {
        AgvnMemoryRules loading = new AgvnMemoryRules(11_000);
        long used = 500;
        for (long t = START; t < START + 90 * S; t += 5 * S) {
            used += 200; // fast growth, but in the first 90 s
            assertEquals(NONE, loading.feed(t, START, 4000, used, START));
        }
        AgvnMemoryRules playing = new AgvnMemoryRules(11_000);
        for (long t = START + 100 * S; t < START + 300 * S; t += 5 * S) {
            used += 200; // fast growth while the player keeps touching the screen
            assertEquals(NONE, playing.feed(t, START, 4000, used, t - S));
        }
    }

    @Test
    public void aLevelLoadingWhileNobodyTouchesIsNotALeak() {
        // any game: 1.5 GB in 30 s at a loading screen, then flat
        AgvnMemoryRules rules = new AgvnMemoryRules(11_000);
        long used = 2000;
        for (long t = START + 200 * S; t < START + 500 * S; t += 5 * S) {
            if (t < START + 230 * S) used += 250;
            assertEquals(NONE, rules.feed(t, START, 4000, used, START));
        }
    }

    @Test
    public void readsProcFiles() {
        assertEquals(4_901_234, AgvnMemoryProbe.kb("MemTotal:       11000000 kB\nMemAvailable:    4901234 kB\n", "MemAvailable:"));
        assertEquals(-1, AgvnMemoryProbe.kb("MemTotal: 1 kB\n", "MemAvailable:"));
        assertArrayEquals(new long[]{302_125_056, 4711},
                AgvnMemoryProbe.dmabuf("pos:\t0\nflags:\t02000002\nmnt_id:\t13\nino:\t4711\nsize:\t302125056\ncount:\t2\nexp_name:\tqcom,system\n"));
        assertArrayEquals(new long[]{4096, -1}, AgvnMemoryProbe.dmabuf("size:\t4096\nexp_name:\tsystem\n"));
        assertNull(AgvnMemoryProbe.dmabuf("pos:\t0\nflags:\t02\n"));
        assertEquals("1,2 GB", AgvnMemoryWatch.gb(1229));
        String status = "Name:\tGame.exe\nVmRSS:\t 1672000 kB\nVmSwap:\t  412345 kB\n";
        assertEquals(1_672_000, AgvnMemoryProbe.kb(status, "VmRSS:"));
        assertEquals(412_345, AgvnMemoryProbe.kb(status, "VmSwap:"));
    }

    @Test
    public void theGpuDriversMemoryIsReadFromAProcessesMaps() {
        // Wizard School Exchange Student, 01/12/2026: the phone lost 5.2 GB of free RAM to a game whose RSS was
        // 1.7 GB and DMA-BUF 0.2 GB; its textures (2.3 GB) are the GPU driver's, in no process's resident memory
        assertEquals(64 * 1024,
                AgvnMemoryProbe.gpuKb("7c00000000-7c04000000 rw-s 00012000 00:13 1234            /dev/kgsl-3d0"));
        assertEquals(16, AgvnMemoryProbe.gpuKb("7f12a000-7f12e000 rw-s 00000000 00:05 77 /dev/mali0"));
        assertEquals("the game's own memory", 0,
                AgvnMemoryProbe.gpuKb("7f12a000-7f12e000 rw-p 00000000 00:00 0 [heap]"));
        assertEquals(0, AgvnMemoryProbe.gpuKb("7f12a000-7f12e000 r--p 00000000 fd:01 99 /system/lib64/libc.so"));
        assertEquals(0, AgvnMemoryProbe.gpuKb("not a line /dev/kgsl-3d0"));
        assertEquals(0, AgvnMemoryProbe.gpuKb(""));
        // counted, but never above what the phone is short of beyond RSS and DMA-BUF
        assertEquals(2300, AgvnMemoryRules.gpuMb(2300, 11_121, 1091, 1672, 167));
        assertEquals("mapped, not filled", 8191, AgvnMemoryRules.gpuMb(40_000, 11_121, 1091, 1672, 167));
        assertEquals(0, AgvnMemoryRules.gpuMb(500, 11_121, 10_900, 300, 100));
        assertEquals("none mapped", 0, AgvnMemoryRules.gpuMb(0, 11_121, 1091, 1672, 167));
        assertEquals("the phone's RAM not known: as read", 500, AgvnMemoryRules.gpuMb(500, 0, 1091, 1672, 167));
    }
}
