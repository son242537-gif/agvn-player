/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnZoom.To.GAME;
import static com.winlator.cmod.agvn.AgvnZoom.To.PICTURE;
import static com.winlator.cmod.agvn.AgvnZoom.To.TAP;
import static com.winlator.cmod.agvn.AgvnZoom.To.WAIT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.MotionEvent;

import org.junit.Test;

/** "Phóng to bằng hai ngón" on a 2400 x 1080 phone: a tap lands on what shows there, and which fingers the game hears of. */
public class AgvnZoomTest {
    private static final int DOWN = MotionEvent.ACTION_DOWN, MORE = MotionEvent.ACTION_POINTER_DOWN,
            MOVE = MotionEvent.ACTION_MOVE, LESS = MotionEvent.ACTION_POINTER_UP, UP = MotionEvent.ACTION_UP;
    private static final float NEAR = 0.01f;

    private final AgvnZoom zoom = new AgvnZoom(24);

    public AgvnZoomTest() {
        zoom.size(2400, 1080);
    }

    /** An event about finger number {@code index} of those at {id, x, y, id, x, y...}. */
    private AgvnZoom.To touch(int action, int index, float... fingers) {
        int n = fingers.length / 3;
        int[] ids = new int[n];
        float[] x = new float[n], y = new float[n];
        for (int i = 0; i < n; i++) {
            ids[i] = (int) fingers[3 * i];
            x[i] = fingers[3 * i + 1];
            y[i] = fingers[3 * i + 2];
        }
        return zoom.touch(action, index, ids, x, y);
    }

    /** Two fingers, 200 apart around (x, y), slide until they are 200 * {@code times} apart, and lift. */
    private void pinch(float x, float y, float times) {
        assertEquals("the first of two may be one that plays", WAIT, touch(DOWN, 0, 0, x - 100, y));
        assertEquals(WAIT, touch(MORE, 1, 0, x - 100, y, 1, x + 100, y));
        // their first slide past a tap's reach says what they are there for, the picture goes with them from there on
        assertEquals(PICTURE, touch(MOVE, 0, 0, x - 130, y, 1, x + 130, y));
        assertEquals(PICTURE, touch(MOVE, 0, 0, x - 130 * times, y, 1, x + 130 * times, y));
        assertEquals(PICTURE, touch(LESS, 1, 0, x - 130 * times, y, 1, x + 130 * times, y));
        assertEquals(PICTURE, touch(UP, 0, 0, x - 130 * times, y));
    }

    @Test
    public void aTapLandsOnWhatShowsThere() {
        assertEquals("nothing is enlarged yet", 700, zoom.x(700), NEAR);
        pinch(600, 300, 2);
        assertEquals(2, zoom.scale(), NEAR);
        assertEquals("what the fingers were on is still between them", 600, zoom.x(600), NEAR);
        assertEquals(300, zoom.y(300), NEAR);
        assertEquals("a letter 10 points right of it shows 20 right of it", 610, zoom.x(620), NEAR);
        assertEquals(290, zoom.y(280), NEAR);
        for (float at : new float[]{0, 333, 2400}) { // as Android draws the view: scaled from its corner, then moved
            assertEquals(at, zoom.left() + zoom.x(at) * zoom.scale(), NEAR);
            assertEquals(at, zoom.top() + zoom.y(at) * zoom.scale(), NEAR);
        }
        assertEquals(WAIT, touch(DOWN, 0, 0, 620, 280));
        assertEquals(TAP, touch(UP, 0, 0, 622, 281));
        assertEquals("a tap moves nothing", 610, zoom.x(620), NEAR);
    }

    @Test
    public void twoFingersThatSlideTurnTheWheel() {
        zoom.wheel = true;
        assertEquals(WAIT, touch(DOWN, 0, 0, 1100, 300));
        assertEquals(WAIT, touch(MORE, 1, 0, 1100, 300, 1, 1300, 320));
        assertEquals(PICTURE, touch(MOVE, 0, 0, 1100, 330, 1, 1300, 350));
        assertEquals("a slide has begun", 0, zoom.notches());
        assertEquals(PICTURE, touch(MOVE, 0, 0, 1100, 490, 1, 1300, 510));
        assertEquals("150 of 1080 points down is one notch up", 1, zoom.notches());
        assertEquals(PICTURE, touch(MOVE, 0, 0, 1100, 40, 1, 1300, 60));
        assertEquals("and the 10 points over count", -2, zoom.notches());
        assertEquals("where they landed", 1200, zoom.midX(), NEAR);
        assertEquals(310, zoom.midY(), NEAR);
        assertEquals("nothing is enlarged", 1, zoom.scale(), 0);
        assertEquals(PICTURE, touch(LESS, 1, 0, 1100, 40, 1, 1300, 60));
        assertEquals(PICTURE, touch(MOVE, 0, 0, 1100, 900));
        assertEquals("one that stays behind turns nothing", 0, zoom.notches());
        assertEquals(PICTURE, touch(UP, 0, 0, 1100, 900));
    }

    @Test
    public void withTheWheelATapOfTwoIsKnownFromATapOfOne() {
        zoom.wheel = true;
        assertEquals(WAIT, touch(DOWN, 0, 0, 1100, 300));
        assertEquals(TAP, touch(UP, 0, 0, 1100, 300));
        assertEquals(1, zoom.landed());
        assertEquals(WAIT, touch(DOWN, 0, 0, 1100, 300));
        assertEquals(WAIT, touch(MORE, 1, 0, 1100, 300, 1, 1300, 300));
        assertEquals(WAIT, touch(LESS, 0, 0, 1100, 300, 1, 1300, 300));
        assertEquals(TAP, touch(UP, 0, 1, 1300, 300));
        assertEquals(2, zoom.landed());
        assertEquals("one finger that slides is the game's", WAIT, touch(DOWN, 0, 0, 1100, 300));
        assertEquals(GAME, touch(MOVE, 0, 0, 1100, 340));
    }

    @Test
    public void oneFingerMovesAnEnlargedPictureUpToItsEdges() {
        pinch(1200, 540, 2);
        assertEquals(WAIT, touch(DOWN, 0, 0, 1000, 500));
        assertEquals(PICTURE, touch(MOVE, 0, 0, 1030, 500));
        float before = zoom.x(1030);
        assertEquals(PICTURE, touch(MOVE, 0, 0, 1130, 540));
        assertEquals("what was under it went along", before, zoom.x(1130), NEAR);
        touch(MOVE, 0, 0, 9000, 9000);
        assertEquals("the left edge, no black beside it", 0, zoom.x(0), NEAR);
        assertEquals(0, zoom.y(0), NEAR);
        float edge = zoom.x(500);
        touch(MOVE, 0, 0, 8950, 9000);
        assertEquals("and it follows at once when the finger turns round", edge + 25, zoom.x(500), NEAR);
        touch(MOVE, 0, 0, -9000, -9000);
        assertEquals(2400, zoom.x(2400), NEAR);
        assertEquals(1080, zoom.y(1080), NEAR);
        assertEquals(PICTURE, touch(UP, 0, 0, -9000, -9000));
    }

    @Test
    public void withNothingEnlargedOneFingerPlaysAsEver() {
        assertEquals(WAIT, touch(DOWN, 0, 0, 1000, 500));
        assertEquals(WAIT, touch(MOVE, 0, 0, 1010, 500));
        assertEquals("a slide is the game's: scrolling, turning the camera", GAME, touch(MOVE, 0, 0, 1040, 500));
        assertEquals("and a second finger beside it", GAME, touch(MORE, 1, 0, 1040, 500, 1, 1300, 500));
        assertEquals(GAME, touch(MOVE, 0, 0, 900, 500, 1, 1500, 500));
        assertEquals(1, zoom.scale(), 0);
        assertEquals(GAME, touch(LESS, 0, 0, 900, 500, 1, 1500, 500));
        assertEquals(GAME, touch(UP, 0, 1, 1500, 500));
        assertEquals("the next one waits again", WAIT, touch(DOWN, 0, 0, 1000, 500));
    }

    @Test
    public void aFingerThatStaysPlaysAndCanDragInAnEnlargedGame() {
        assertEquals("only a second finger could still come", AgvnZoom.JOIN, zoom.patience());
        pinch(1200, 540, 3);
        assertEquals("it may also be there to move the picture", AgvnZoom.HOLD, zoom.patience());
        touch(DOWN, 0, 0, 1000, 500);
        assertTrue(zoom.stayed());
        float before = zoom.x(1000);
        assertEquals(GAME, touch(MOVE, 0, 0, 1200, 500));
        assertEquals(before, zoom.x(1000), NEAR);
        assertEquals(GAME, touch(UP, 0, 0, 1200, 500));
        assertFalse("nobody is there", zoom.stayed());
        touch(DOWN, 0, 0, 1000, 500);
        touch(MORE, 1, 0, 1000, 500, 1, 1200, 500);
        assertFalse("two may still pinch, however long they lie there", zoom.stayed());
    }

    @Test
    public void twoFingersThatTapAndThreeAreTheGames() {
        assertEquals(WAIT, touch(DOWN, 0, 0, 1000, 500));
        assertEquals(WAIT, touch(MORE, 1, 0, 1000, 500, 1, 1200, 500));
        assertEquals(WAIT, touch(LESS, 0, 0, 1000, 500, 1, 1200, 500));
        assertEquals("a right click", TAP, touch(UP, 0, 1, 1200, 500));
        touch(DOWN, 0, 0, 1000, 500);
        touch(MORE, 1, 0, 1000, 500, 1, 1200, 500);
        assertEquals("four open the menu", GAME, touch(MORE, 2, 0, 1000, 500, 1, 1200, 500, 2, 1400, 500));
        assertEquals(GAME, touch(MOVE, 0, 0, 900, 500, 1, 1200, 500, 2, 1600, 500));
    }

    @Test
    public void aFingerLiftedOrAddedMovesNothingByItself() {
        touch(DOWN, 0, 0, 1000, 500);
        touch(MORE, 1, 0, 1000, 500, 1, 1200, 500);
        touch(MOVE, 0, 0, 960, 500, 1, 1240, 500);
        touch(MOVE, 0, 0, 800, 500, 1, 1400, 500);
        float scale = zoom.scale(), left = zoom.left();
        assertTrue(scale > 2);
        touch(LESS, 0, 0, 800, 500, 1, 1400, 500);
        assertEquals("the one left goes on moving it", PICTURE, touch(MOVE, 0, 1, 1400, 500));
        assertEquals(left, zoom.left(), NEAR);
        touch(MOVE, 0, 1, 1390, 500);
        assertEquals(left - 10, zoom.left(), NEAR);
        assertEquals(PICTURE, touch(MORE, 0, 0, 700, 500, 1, 1390, 500));
        touch(MOVE, 0, 0, 700, 500, 1, 1390, 500);
        assertEquals(left - 10, zoom.left(), NEAR);
        assertEquals(scale, zoom.scale(), NEAR);
    }

    @Test
    public void itIsNeverSmallerThanItsPlaceNorTooLarge() {
        pinch(600, 300, 0.2f);
        assertEquals(1, zoom.scale(), 0);
        assertEquals(700, zoom.x(700), NEAR);
        pinch(600, 300, 30);
        assertEquals(AgvnZoom.MAX, zoom.scale(), NEAR);
        assertTrue(zoom.x(2400) <= 2400 && zoom.x(0) >= 0);
        zoom.size(1080, 607); // the phone turned: another place, the picture still covers it
        assertTrue(zoom.x(1080) <= 1080 + NEAR && zoom.y(607) <= 607 + NEAR);
        zoom.reset();
        assertEquals(1, zoom.scale(), 0);
        assertEquals(500, zoom.x(500), 0);
    }

    @Test
    public void theGameHearsOfATouchTakenAwayOnlyIfItHadIt() {
        touch(DOWN, 0, 0, 1000, 500);
        assertEquals(PICTURE, touch(MotionEvent.ACTION_CANCEL, 0, 0, 1000, 500));
        touch(DOWN, 0, 0, 1000, 500);
        assertTrue(zoom.stayed());
        assertEquals(GAME, touch(MotionEvent.ACTION_CANCEL, 0, 0, 1000, 500));
        assertEquals(0, zoom.fingers());
    }

    @Test
    public void fingersOnTheKeysDoNotCount() {
        // a Windows game's keys pass whole events on: finger 0 holds ▲, only the ones that land beside the keys come here
        assertEquals(WAIT, touch(MORE, 1, 0, 200, 900, 1, 1000, 500));
        assertEquals("▲ slides, nothing else does", WAIT, touch(MOVE, 0, 0, 300, 900, 1, 1000, 500));
        assertEquals(WAIT, touch(MORE, 2, 0, 300, 900, 1, 1000, 500, 2, 1200, 500));
        assertEquals("two, not three", PICTURE, touch(MOVE, 0, 0, 300, 900, 1, 960, 500, 2, 1240, 500));
        // both ends went to the keys: they are forgotten, the next finger is the first again
        assertEquals(WAIT, touch(MORE, 1, 0, 300, 900, 3, 1000, 500));
        assertEquals(1, zoom.fingers());
        assertEquals(TAP, touch(LESS, 1, 0, 300, 900, 3, 1000, 500));
    }
}
