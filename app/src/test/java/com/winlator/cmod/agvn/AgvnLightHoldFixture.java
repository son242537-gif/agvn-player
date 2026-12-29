/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A "Chạy nhẹ" game whose keys are held through {@link AgvnLightHold}, in a time of its own: what it gets, and when. */
public abstract class AgvnLightHoldFixture {
    static final String[] NONE = {}, Z = {"KEY_Z"}, UP = {"KEY_UP"}, RIGHT = {"KEY_RIGHT"};
    final List<String> game = new ArrayList<>();
    /** What is still to be done, and when. */
    private final List<Object[]> timers = new ArrayList<>();
    long now;
    final AgvnLightHold keys = new AgvnLightHold((key, down) -> game.add(now + (down ? " down " : " up ") + key.substring(4)),
            (action, ms) -> timers.add(new Object[]{now + ms, action}), () -> now);

    /** The time goes on to {@code time}. */
    void at(long time) {
        for (Object[] timer : new ArrayList<>(timers)) {
            if ((long) timer[0] > time) continue;
            timers.remove(timer);
            now = (long) timer[0];
            ((Runnable) timer[1]).run();
        }
        now = time;
    }

    void saw(String... expected) {
        assertEquals(Arrays.asList(expected), game);
    }
}
