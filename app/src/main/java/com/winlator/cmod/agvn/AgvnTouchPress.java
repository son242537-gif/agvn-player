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
 * Now each press has its own end, and comes up before the next one goes down.
 *
 * <p>The player may have a finger do something else ("Cách chạm", {@link AgvnTouchMode}). Then the pointer goes to it with
 * no button down, and what it does next decides ({@link #waits}): lifted soon it clicks, sliding it drags or only moves the
 * pointer, and one that stays where it landed holds the right button. Pure Java, on the UI thread.
 */
public final class AgvnTouchPress {
    /** AGVN's time for a second finger to land, 80 ms (was 50): a right click, and no left click with it. */
    public static final int DELAY = 80;
    /** A finger that stayed where it landed for so long is no tap: Android's own time for a long press. */
    public static final int HOLD = 500;

    /** What a press does in the game. */
    public interface Game {
        /** The pointer goes to (x, y), and {@code finger} presses there. */
        void press(Object finger, int x, int y);

        /** The pointer goes to (x, y), where {@code finger} landed, with no button down. */
        void point(Object finger, int x, int y);

        /** The right button goes down where the pointer is, or comes up. */
        void right(boolean down);

        /** The pointer goes to where {@code finger} is, or was as it lifted. */
        void follow(Object finger);

        /** The left button comes up, because the finger lifted ({@code lifted}) or because its touch counts no more. */
        void release(boolean lifted);

        /** Does {@code action} in {@code ms} milliseconds. */
        void later(Runnable action, long ms);
    }

    /** The button a touch has down once the pointer is with it. WAIT: none yet, the finger decides. */
    private enum Act { LEFT, RIGHT, NONE, WAIT }

    private static final class Press {
        final Object finger;
        final int x, y;
        final boolean drag;
        /** What it becomes if the finger slides. */
        final Act slide;
        Act act;
        boolean down, lifted, over;

        Press(Object finger, int x, int y, boolean drag, Act act, Act slide) {
            this.finger = finger;
            this.x = x;
            this.y = y;
            this.drag = drag;
            this.act = act;
            this.slide = slide;
        }
    }

    private final Game game;
    /** The press of the fingers on the screen, null when they made none; and the one the game got last, whose end may wait. */
    private Press now, last;

    public AgvnTouchPress(Game game) {
        this.game = game;
    }

    /** {@code finger} landed, the only one here: it presses at (x, y). */
    public void landed(Object finger, int x, int y) {
        press(finger, x, y, false, Act.LEFT, Act.LEFT);
    }

    /**
     * {@code finger} landed, the only one here, at (x, y), and shows first what it is there for. Lifted within {@link #HOLD}
     * it clicks there. Sliding it drags from there, with {@code points} it only takes the pointer along. Still there at
     * {@link #HOLD} it is no click; with {@code right} the right button goes down, until it lifts.
     */
    public void waits(Object finger, int x, int y, boolean points, boolean right) {
        Press p = press(finger, x, y, false, Act.WAIT, points ? Act.NONE : Act.LEFT);
        game.later(() -> {
            if (now != p || p.act != Act.WAIT) return;
            p.act = right ? Act.RIGHT : Act.NONE;
            if (right) game.right(true);
        }, HOLD);
    }

    /** {@code finger} went farther than a tap does. */
    public void slides(Object finger) {
        if (!holds(finger) || now.act != Act.WAIT) return;
        now.act = now.slide;
        if (now.down && now.act == Act.LEFT) game.press(finger, now.x, now.y);
    }

    /** Another finger landed beside the first. Together they are a right click or a scroll: the first does not press. */
    public void joined() {
        if (now == null) return;
        if (!now.down || now.act == Act.WAIT && now.slide == Act.LEFT) cancel();
        else if (now.act == Act.WAIT) now.act = Act.NONE;
    }

    /**
     * {@code finger}, which landed at (x, y), drags. The finger that pressed may be another one, a palm that lies on the
     * screen: its press ends where it is, and the drag starts at the finger, not at the palm. With {@code points} it takes
     * the pointer along and no button.
     */
    public void drags(Object finger, int x, int y, boolean points) {
        Act act = points ? Act.NONE : Act.LEFT;
        if (!holds(finger)) press(finger, x, y, true, act, act);
    }

    /** The last finger lifted. */
    public void lifted() {
        Press p = now;
        now = null;
        if (p == null) return;
        p.lifted = true;
        if (p.act == Act.WAIT) { // a tap
            p.act = Act.LEFT;
            if (p.down) game.press(p.finger, p.x, p.y);
        }
        // a quick drag beside a palm may be over before its press is made: the game sees where it began, then its end
        if (p.down || !p.drag) game.later(() -> end(p), DELAY);
    }

    /** The touch is over with no finger lifting: Android took it (a system gesture), or an up went elsewhere. */
    public void cancel() {
        Press p = now;
        now = null;
        if (p == null) return;
        p.over = true;
        release(p, false);
    }

    /** True for the finger that has the touch, or gets it within {@link #DELAY}. */
    public boolean holds(Object finger) {
        return now != null && now.finger == finger;
    }

    /** True for the finger the pointer goes with: another one, beside it, moves nothing until it {@link #drags}. */
    public boolean leads(Object finger) {
        return holds(finger) && now.down;
    }

    /** True for one that takes the pointer along with no left button down: with the right one, or none ("Rê chuột"). */
    public boolean moves(Object finger) {
        return leads(finger) && now.act != Act.LEFT;
    }

    private Press press(Object finger, int x, int y, boolean drag, Act act, Act slide) {
        cancel();
        Press p = new Press(finger, x, y, drag, act, slide);
        now = p;
        game.later(() -> {
            if (p.over) return;
            if (last != null) end(last);
            last = p;
            p.down = true;
            if (p.act == Act.LEFT) game.press(finger, x, y);
            else game.point(finger, x, y);
            if (p.drag && p.lifted) game.later(() -> end(p), DELAY);
        }, DELAY);
        return p;
    }

    private void end(Press p) {
        if (p.over) return;
        p.over = true;
        if (p.drag) game.follow(p.finger);
        release(p, true);
    }

    /** The button {@code p} has down comes up. */
    private void release(Press p, boolean lifted) {
        if (p.down && p.act == Act.LEFT) game.release(lifted);
        else if (p.act == Act.RIGHT) game.right(false);
    }
}
