/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.MotionEvent;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** "Đưa hình ra TV": a 2400 x 1080 phone as the touchpad of a game on a 1920 x 1080 TV. */
public class AgvnTvPointerTest {
    private static final int DOWN = MotionEvent.ACTION_DOWN, MORE = MotionEvent.ACTION_POINTER_DOWN,
            MOVE = MotionEvent.ACTION_MOVE, LESS = MotionEvent.ACTION_POINTER_UP, UP = MotionEvent.ACTION_UP;

    private final List<String> game = new ArrayList<>();
    private final AgvnTvPointer pointer = new AgvnTvPointer(24, new AgvnTvPointer.Game() {
        @Override
        public void moved(float x, float y, boolean pressed) {
            game.add((pressed ? "drag " : "move ") + Math.round(x) + " " + Math.round(y));
        }

        @Override
        public void finger(boolean down, float x, float y) {
            game.add((down ? "down " : "up ") + Math.round(x) + " " + Math.round(y));
        }

        @Override
        public void tap(float x, float y) {
            game.add("tap " + Math.round(x) + " " + Math.round(y));
        }

        @Override
        public void mouse(int action, float x, float y) {
            game.add(action == AgvnLightActions.RIGHT_CLICK ? "right" : action == AgvnLightActions.SCROLL_UP ? "wheel up" : "wheel down");
        }
    });

    public AgvnTvPointerTest() {
        pointer.size(1920, 1080, 2400);
    }

    private void got(String... expected) {
        assertEquals(Arrays.asList(expected), game);
        game.clear();
    }

    @Test
    public void aTapIsWhereThePointerIsAndNotWhereTheFingerIs() {
        pointer.touch(DOWN, 1, 100, 900);
        pointer.touch(MOVE, 1, 110, 905);
        pointer.touch(UP, 1, 110, 905);
        got("tap 960 540");
        pointer.touch(DOWN, 1, 100, 900);
        pointer.touch(MOVE, 1, 130, 900); // this tells it from a tap
        pointer.touch(MOVE, 1, 230, 800);
        pointer.touch(UP, 1, 230, 800);
        got("move 1040 460"); // and does not click where it stops
        pointer.touch(DOWN, 1, 2000, 100);
        pointer.touch(UP, 1, 2000, 100);
        got("tap 1040 460");
    }

    @Test
    public void thePointerStaysOnTheTv() {
        pointer.touch(DOWN, 1, 2300, 100);
        pointer.touch(MOVE, 1, 2200, 100);
        pointer.touch(MOVE, 1, 0, 1000);
        got("move 0 1080");
        pointer.size(1280, 720, 2400); // another screen
        pointer.touch(MOVE, 1, 0, 1000);
        got("move 0 720");
    }

    @Test
    public void aFingerThatStaysThenSlidesDrags() {
        pointer.touch(DOWN, 1, 500, 500);
        pointer.stayed();
        got("down 960 540");
        pointer.touch(MOVE, 1, 530, 500);
        pointer.touch(MOVE, 1, 630, 500);
        pointer.touch(MORE, 2, 900, 500); // another finger neither moves it nor lets go
        pointer.touch(LESS, 1, 630, 500);
        pointer.touch(MOVE, 1, 730, 500);
        pointer.touch(UP, 1, 730, 500);
        got("drag 1040 540", "drag 1120 540", "up 1120 540");
        pointer.touch(DOWN, 1, 500, 500);
        pointer.touch(MOVE, 1, 600, 500);
        pointer.stayed(); // it slides already
        pointer.touch(UP, 1, 600, 500);
        got();
    }

    @Test
    public void twoFingersAreAMouses() {
        pointer.touch(DOWN, 1, 500, 500);
        pointer.touch(MORE, 2, 600, 500);
        pointer.stayed();
        pointer.touch(LESS, 1, 700, 500);
        pointer.touch(UP, 1, 700, 500);
        got("right");
        pointer.touch(DOWN, 1, 500, 500);
        pointer.touch(MORE, 2, 600, 500);
        pointer.touch(MOVE, 2, 600, 530);
        pointer.touch(MOVE, 2, 600, 930); // 400 of the pad are 320 of the TV: two notches of 150
        pointer.touch(MOVE, 2, 600, 700);
        pointer.touch(LESS, 1, 700, 700);
        pointer.touch(UP, 1, 700, 700);
        got("wheel up", "wheel up", "wheel down");
        pointer.touch(DOWN, 1, 500, 500);
        pointer.touch(MORE, 2, 600, 500);
        pointer.touch(MORE, 3, 700, 500);
        pointer.touch(UP, 1, 700, 500);
        got(); // three are nobody's
    }

    /** The phone keeps the keys and the keyboard, and the game's page leaves the TV before it ends. */
    @Test
    public void theTvsWindowTakesNoFocusAndIsGoneBeforeThePage() throws Exception {
        assertTrue(read("AgvnTvScreen").contains("FLAG_NOT_FOCUSABLE"));
        String activity = read("AgvnHtmlActivity");
        int closed = activity.indexOf("tools.tv.close()");
        assertTrue(closed > 0 && closed < activity.indexOf("webView.destroy()", activity.indexOf("void onDestroy()")));
        assertTrue(read("AgvnLightMenu").contains("tools.tv.there() ? View.VISIBLE : View.GONE"));
    }

    private static String read(String name) throws Exception {
        File file = new File("src/main/java/com/winlator/cmod/agvn/" + name + ".java");
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
}
