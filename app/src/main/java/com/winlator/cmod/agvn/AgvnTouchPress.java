/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * The left button of the simulated touchscreen (TouchpadView): which finger has it, where it goes down and when it comes
 * up. A finger that lands alone presses {@link #DELAY} ms later, so that two landing together are a right click or a
 * scroll and no left click, and the button comes up as long after it lifted.
 *
 * <p>One flag and one place for all fingers did this before. The next touch changed what the last one had still to do: a
 * tap followed by two fingers within 70 ms left the button down (1,408 of 3,200 tried), as did a touch that Android took
 * away, until the next touch; a finger that Android numbers 2 or 3, the first two being on the controls, pressed nothing.
 * Now each press has its own end, and comes up before the next one goes down. Pure Java, on the UI thread.
 */
public final class AgvnTouchPress {
    /** AGVN's time for a second finger to land, 80 ms (was 50): a right click, and no left click with it. */
    public static final int DELAY = 80;

    /** What a press does in the game. */
    public interface Game {
        /** The pointer goes to (x, y), and {@code finger} presses there. */
        void press(Object finger, int x, int y);

        /** The pointer goes to where {@code finger} is, or was as it lifted. */
        void follow(Object finger);

        /** The button comes up, because the finger lifted ({@code lifted}) or because its touch counts no more. */
        void release(boolean lifted);

        /** Does {@code action} in {@code ms} milliseconds. */
        void later(Runnable action, long ms);
    }

    private static final class Press {
        final Object finger;
        final boolean drag;
        boolean down, lifted, over;

        Press(Object finger, boolean drag) {
            this.finger = finger;
            this.drag = drag;
        }
    }

    private final Game game;
    /** The press of the fingers on the screen, null when they made none; and the one made last, whose end may wait yet. */
    private Press now, latest;

    public AgvnTouchPress(Game game) {
        this.game = game;
    }

    /** {@code finger} landed, the only one here: it presses at (x, y). */
    public void landed(Object finger, int x, int y) {
        press(finger, x, y, false);
    }

    /** Another finger landed beside the first. Together they are a right click or a scroll: the first does not press. */
    public void joined() {
        if (now != null && !now.down) cancel();
    }

    /**
     * {@code finger}, which landed at (x, y), drags. The finger that pressed may be another one, a palm that lies on the
     * screen: its press ends where it is, and the drag starts at the finger, not at the palm.
     */
    public void drags(Object finger, int x, int y) {
        if (!holds(finger)) press(finger, x, y, true);
    }

    /** The last finger lifted. */
    public void lifted() {
        Press p = now;
        now = null;
        if (p == null) return;
        p.lifted = true;
        // a quick drag beside a palm may be over before its press is made: the game sees where it began, then its end
        if (p.down || !p.drag) game.later(() -> end(p), DELAY);
    }

    /** The touch is over with no finger lifting: Android took it (a system gesture), or an up went elsewhere. */
    public void cancel() {
        Press p = now;
        now = null;
        if (p == null) return;
        p.over = true;
        if (p.down) game.release(false);
    }

    /** True for the finger that has the button, or gets it within {@link #DELAY}. */
    public boolean holds(Object finger) {
        return now != null && now.finger == finger;
    }

    /** True for the finger the pointer goes with: another one, beside it, moves nothing until it {@link #drags}. */
    public boolean leads(Object finger) {
        return holds(finger) && now.down;
    }

    private void press(Object finger, int x, int y, boolean drag) {
        cancel();
        Press p = new Press(finger, drag), before = latest;
        now = latest = p;
        game.later(() -> {
            if (p.over) return;
            if (before != null) end(before);
            p.down = true;
            game.press(finger, x, y);
            if (p.drag && p.lifted) game.later(() -> end(p), DELAY);
        }, DELAY);
    }

    private void end(Press p) {
        if (p.over) return;
        p.over = true;
        if (p.drag) game.follow(p.finger);
        game.release(true);
    }
}
