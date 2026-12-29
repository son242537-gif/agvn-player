/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class AgvnDragEdgeTest {
    /** A game at 25 frames a second that turns by where the cursor is while the button is down, as it sees them each frame. */
    private static final class Game implements AgvnDragEdge.Game {
        static final int FRAME_MS = 40, WIDTH = 1280;
        final List<String> did = new ArrayList<>();
        final List<Object[]> timers = new ArrayList<>();
        boolean down = true, sawDown, releasing, holds, back;
        int x, seenX, turned;
        long ms, frames;

        Game(int x) {
            this.x = seenX = x;
        }

        @Override
        public void by(int dx, int dy) {
            did.add("by " + dx + "," + dy);
            x = Math.max(0, Math.min(WIDTH - 1, x + dx));
        }

        @Override
        public void place(int x, int y) {
            did.add("at " + x + "," + y);
            this.x = x;
        }

        @Override
        public void button(boolean down) {
            did.add(down ? "down" : "up");
            this.down = down;
        }

        @Override
        public boolean releasing() {
            return releasing;
        }

        @Override
        public boolean holds() {
            return holds;
        }

        @Override
        public long[] now() {
            return new long[] {ms, frames, ms - ms % FRAME_MS};
        }

        @Override
        public void later(Runnable action, long after) {
            timers.add(new Object[] {ms + after, action});
        }

        void pass(int time) {
            for (long end = ms + time; ms < end; ) {
                ms++;
                for (Object[] t : new ArrayList<>(timers)) {
                    if ((long) t[0] <= ms && timers.remove(t)) ((Runnable) t[1]).run();
                }
                if (ms % FRAME_MS == 0) {
                    frames++;
                    int by = down && sawDown ? x - seenX : 0;
                    turned += by;
                    back |= by < 0;
                    sawDown = down;
                    seenX = x;
                }
            }
        }
    }

    private static AgvnDragEdge dragging(Game game) {
        AgvnDragEdge edge = new AgvnDragEdge(game);
        edge.start(game.x, 360, Game.WIDTH, 720);
        game.pass(80);
        return edge;
    }

    @Test
    public void aLongDragTurnsTheWholeWay() {
        Game game = new Game(1000);
        AgvnDragEdge edge = dragging(game);
        for (int i = 0; i < 100; i++) { // 2000 pixels in 1.6 s: more than the screen is wide
            assertTrue(edge.turn(20, 0));
            game.pass(16);
        }
        game.pass(400);
        assertFalse("never back", game.back);
        // without this it stops at 280; what came in the frame of a release, twice here, is not seen
        assertTrue("" + game.turned, game.turned <= 2000 && game.turned >= 2000 - 2 * 60);
    }

    @Test
    public void theCursorGoesBackWithTheButtonUp() {
        Game game = new Game(1200);
        AgvnDragEdge edge = dragging(game);
        edge.turn(100, 10);
        assertEquals("[by 71,7, up]", game.did.toString());
        edge.turn(5, 0); // the finger goes on
        game.pass(50);
        assertEquals("the game has not drawn since", 2, game.did.size());
        game.pass(400);
        assertEquals("[by 71,7, up, at 640,360, down, by 34,3]", game.did.toString());
        edge.turn(-7, 0);
        assertEquals("by -7,0", game.did.get(5));
    }

    @Test
    public void aFingerAtTheEdgeTurnsAwayFromItAtOnce() {
        Game game = new Game(2);
        AgvnDragEdge edge = dragging(game);
        edge.turn(30, 0);
        assertEquals("[by 30,0]", game.did.toString());
    }

    @Test
    public void aReleaseThatWaitsIsWaitedFor() {
        Game game = new Game(1270);
        AgvnDragEdge edge = dragging(game);
        game.releasing = true;
        edge.turn(40, 0);
        game.pass(300);
        assertFalse(game.did.toString(), game.did.contains("at 640,360"));
        game.releasing = false;
        game.pass(200);
        assertTrue(game.did.contains("at 640,360"));
    }

    @Test
    public void theFingerLiftsOrTheGameTakesTheCursor() {
        Game game = new Game(1270);
        AgvnDragEdge edge = dragging(game);
        edge.turn(40, 0);
        edge.stop();
        game.pass(500);
        assertEquals("the button stays up", "[by 1,0, up]", game.did.toString());
        assertFalse("no drag: the caller sends it", edge.turn(5, 0));

        edge.start(1271, 360, Game.WIDTH, 720);
        edge.turn(40, 0);
        game.holds = true;
        game.pass(500);
        assertEquals("[by 1,0, up, up]", game.did.toString());
        assertFalse(edge.turn(5, 0));
    }

    @Test
    public void itIsAChoiceOfTheGames() {
        assertFalse(AgvnCameraSettings.parse("drag=2").edge);
        AgvnCameraSettings s = AgvnCameraSettings.parse("drag=2;edge=1");
        assertTrue(s.edge);
        assertEquals("drag=2;edge=1", s.format());
        assertTrue(s.describe().contains("xoay tiếp ở mép"));
    }
}
