/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayDeque;

/**
 * The graphics buffers of windows that closed or took another size, and of a game's frames it made again for the new
 * size: Android gets them back oldest first, once more than {@link #HOLD} of them wait here. Upstream kept every one
 * until the app closed. A game with one window never reaches the limit, and runs as it did; the wait is for a renderer
 * that still draws the last picture. What a session made and gave back goes to su-kien.txt. Thread-safe; pure Java.
 */
public final class AgvnClosedPictures {
    /** Four pictures of a full 1920x1080 screen. */
    static final long HOLD = 32L << 20;

    /** The X server's; a process runs one game. */
    public static final AgvnClosedPictures ALL = new AgvnClosedPictures();

    private static final class Held {
        final long bytes;
        final Runnable back;

        Held(long bytes, Runnable back) {
            this.bytes = bytes;
            this.back = back;
        }
    }

    private final ArrayDeque<Held> held = new ArrayDeque<>();
    private long heldBytes, madeBytes, backBytes;
    private int made, backCount;

    /** A picture of {@code width}x{@code height} no window has any more; {@code back} gives its buffer to Android. */
    public synchronized void add(int width, int height, Runnable back) {
        long bytes = 4L * width * height;
        held.add(new Held(bytes, back));
        heldBytes += bytes;
        madeBytes += bytes;
        made++;
        giveBack(HOLD);
    }

    /** Android has no buffer for a new picture: all that wait here go back now. False when there was none. */
    public synchronized boolean giveAllBack() {
        boolean any = !held.isEmpty();
        giveBack(0);
        return any;
    }

    private void giveBack(long keep) {
        while (heldBytes > keep) {
            Held oldest = held.poll();
            heldBytes -= oldest.bytes;
            backBytes += oldest.bytes;
            backCount++;
            oldest.back.run();
        }
    }

    /** The session's line, and the counts start again; null when no window closed or took another size. */
    public synchronized String takeNote() {
        if (made == 0) return null;
        String line = "Hình của cửa sổ đã đóng hoặc đổi cỡ: " + made + " cái, " + mb(madeBytes) + " MB; đã trả Android "
                + backCount + " cái, " + mb(backBytes) + " MB";
        made = backCount = 0;
        madeBytes = backBytes = 0;
        return line;
    }

    private static long mb(long bytes) {
        return (bytes + (1 << 19)) >> 20;
    }
}
