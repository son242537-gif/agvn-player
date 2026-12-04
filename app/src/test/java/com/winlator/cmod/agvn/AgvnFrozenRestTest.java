/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** The last polls of Fuck Everything's runs (vivo V2453A, 0.1.112, 30/11/2026), as su-kien.txt printed them. */
public class AgvnFrozenRestTest {
    /** Polls from "FPS a b c" and "luồng bận nhất (% một nhân) x y z" ("?" unknown). */
    private static List<AgvnSlowWatch.Sample> polls(String fps, String cpu) {
        String[] f = fps.trim().split(" "), c = cpu.trim().split(" ");
        List<AgvnSlowWatch.Sample> window = new ArrayList<>();
        for (int i = 0; i < f.length; i++) {
            window.add(new AgvnSlowWatch.Sample(Float.parseFloat(f[i]), -1,
                    c[i].equals("?") ? -1 : Integer.parseInt(c[i]) / 100.0));
        }
        return window;
    }

    @Test
    public void theFrozenPollsAfterTheOneItFrozeIn() {
        // 21:39: logo frames, then none; the poll it froze in still loaded (39%)
        assertEquals(0.17, AgvnFrozenRest.of(polls("6 0 0 0 9 3 0 0 0", "? 22 44 23 58 85 39 17 16")), 1e-9);
        // 23:10 and 23:14: back from a pause, one poll, all frozen
        assertEquals(0.01, AgvnFrozenRest.of(polls("0", "1")), 1e-9);
        assertEquals(0.02, AgvnFrozenRest.of(polls("0", "2")), 1e-9);
    }

    @Test
    public void aGameStillLoadingIsNotAtRest() {
        // 23:31: Mono still loading its assemblies at 41-67% when the black-screen bar asked
        assertEquals(0.67, AgvnFrozenRest.of(polls("2 0 0 0 0 0 0 0 0", "? 17 41 67 12 12 12 12 12")), 1e-9);
    }

    @Test
    public void unknownWhenItDrewAtTheEndOrACoreWasNotRead() {
        assertEquals(-1, AgvnFrozenRest.of(polls("30 28 31", "40 45 42")), 0);
        assertEquals("only the poll it froze in", -1, AgvnFrozenRest.of(polls("30 0", "40 5")), 0);
        assertEquals(-1, AgvnFrozenRest.of(polls("0 0", "? ?")), 0);
        assertEquals(-1, AgvnFrozenRest.of(new ArrayList<>()), 0);
    }
}
