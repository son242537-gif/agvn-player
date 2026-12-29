/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayDeque;

/**
 * "Hoàn tác" of the key editors ({@link AgvnControlsEditor}, {@link AgvnLightEditor}): the key set as it was before each
 * change since [✎], as text ({"elements": [...]}). Pure Java.
 */
final class AgvnEditUndo {
    /** More steps back than a player goes by hand; "Mặc định" and leaving without a change are there for the rest. */
    static final int MOST = 60;

    private final ArrayDeque<String> before = new ArrayDeque<>();
    private String first, now;

    /** Editing begins with {@code keys}. */
    void start(String keys) {
        before.clear();
        first = now = keys;
    }

    /** The keys are {@code keys} now; the same ones again (a tap that only selected, a dialog left) are no step. */
    void changed(String keys) {
        if (keys == null || keys.equals(now)) return;
        if (now != null) before.push(now);
        if (before.size() > MOST) before.removeLast();
        now = keys;
    }

    /** The keys as they were before the last change, to show again; null when there is none left. */
    String back() {
        if (before.isEmpty()) return null;
        now = before.pop();
        return now;
    }

    /** True when the keys are those the editing began with. */
    boolean atStart() {
        return now != null && now.equals(first);
    }
}
