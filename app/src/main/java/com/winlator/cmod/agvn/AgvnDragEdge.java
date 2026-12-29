/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * "Kéo để xoay" ({@link AgvnOrbitDrag}) at the edge of the screen, when the player asked for it
 * ({@link AgvnCameraSettings#edge}): a game that reads where the cursor is stops turning there until the finger lifts.
 * The button comes up, the cursor goes to the middle, the button goes down again and the turn goes on, with what the
 * finger did meanwhile. Each step waits until the game has seen the one before ({@link AgvnInputHold#waitMs}): a cursor
 * that jumps to the middle while the game takes the button for down would turn the camera all the way back. Pure Java:
 * {@link Game} does it.
 */
final class AgvnDragEdge {
    /** This near to the screen's edge, in the X screen's pixels, is at it. */
    static final int EDGE = 8;

    interface Game {
        void by(int dx, int dy);

        void place(int x, int y);

        void button(boolean down);

        /** The button's release waits for the game to have seen its press. */
        boolean releasing();

        /** The game holds the cursor by itself now. */
        boolean holds();

        /** The time in ms, the frames the game has shown, and when the last one was. */
        long[] now();

        void later(Runnable action, long ms);
    }

    private enum Step { NONE, TURNS, UP, MIDDLE, DOWN }

    private final Game game;
    private Step step = Step.NONE;
    private int x, y, width, height, waitX, waitY, timer;
    private long[] since;

    AgvnDragEdge(Game game) {
        this.game = game;
    }

    /** The drag's button went down with the cursor at (x, y) of a screen {@code width} × {@code height}. */
    synchronized void start(int x, int y, int width, int height) {
        stop();
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        step = Step.TURNS;
    }

    /** The finger lifted: what still waits is dropped. The caller lets the button go. */
    synchronized void stop() {
        step = Step.NONE;
        waitX = waitY = 0;
        timer++;
    }

    /** The camera turns by (dx, dy): false when no drag is under way, and the caller sends it. */
    synchronized boolean turn(int dx, int dy) {
        if (step == Step.NONE) return false;
        waitX += dx;
        waitY += dy;
        if (step == Step.TURNS) go();
        return true;
    }

    private void go() {
        float share = Math.min(room(x, waitX, width), room(y, waitY, height));
        int dx = (int) (waitX * share), dy = (int) (waitY * share);
        if (dx != 0 || dy != 0) game.by(dx, dy);
        x += dx;
        y += dy;
        waitX -= dx;
        waitY -= dy;
        if (share == 1) return;
        game.button(false);
        next(Step.UP);
    }

    /** The share, 0 to 1, of a move {@code by} pixels that ends before the edge. */
    private static float room(int at, int by, int size) {
        if (by == 0) return 1;
        return Math.max(0, Math.min(1, ((by > 0 ? size - 1 - EDGE : EDGE) - at) / (float) by));
    }

    private void next(Step step) {
        this.step = step;
        since = game.now();
        later(AgvnInputHold.MIN_HOLD_MS);
    }

    private void later(long ms) {
        int mine = ++timer;
        game.later(() -> look(mine), ms);
    }

    private synchronized void look(int mine) {
        if (mine != timer) return;
        if (game.holds()) { // it turns by movement now, wherever the cursor is
            stop();
            return;
        }
        long[] now = game.now();
        if (step == Step.UP && game.releasing()) since = now;
        long wait = AgvnInputHold.waitMs(since[0], since[1], now[0], now[1], now[2]);
        if (wait > 0) {
            later(wait);
        } else if (step == Step.UP) {
            game.place(x = width / 2, y = height / 2);
            next(Step.MIDDLE);
        } else if (step == Step.MIDDLE) {
            game.button(true);
            next(Step.DOWN);
        } else {
            step = Step.TURNS;
            go();
        }
    }
}
