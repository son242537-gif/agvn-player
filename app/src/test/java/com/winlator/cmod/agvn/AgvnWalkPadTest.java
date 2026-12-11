/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** "Trái đi, phải xoay" (11/12/2026): which finger walks, what its tilt holds, and where it is hooked in. */
public class AgvnWalkPadTest {
    private static final int W = 2000;

    @Test
    public void aFingerOnTheLeftHalfWalksWhileTheGameHoldsTheCursor() {
        AgvnWalkPad pad = new AgvnWalkPad();
        assertTrue(pad.down(0, 300, 500, W, true, true, 0));
        assertTrue(pad.owns(0));
        assertFalse("one finger walks: a second on the left turns the camera", pad.down(1, 200, 400, W, true, true, 0));
        assertFalse(pad.owns(1));
    }

    @Test
    public void noStickGrowsOnTheRightHalfInAMenuOrWhenTurnedOff() {
        assertFalse(new AgvnWalkPad().down(0, 1000, 500, W, true, true, 0));
        assertFalse(new AgvnWalkPad().down(0, 1700, 500, W, true, true, 0));
        assertFalse("the game shows its cursor: the left half is touched as always",
                new AgvnWalkPad().down(0, 300, 500, W, true, false, 0));
        assertFalse(new AgvnWalkPad().down(0, 300, 500, W, false, true, 0));
    }

    @Test
    public void theFingerKeepsItsJobAcrossTheScreenAndTheNextOneTakesOver() {
        AgvnWalkPad pad = new AgvnWalkPad();
        pad.down(3, 300, 500, W, true, true, 0);
        pad.move(1800, 500);
        assertTrue("dragged onto the right half, it still walks", pad.owns(3));
        assertArrayEquals(new float[] {1f, 0f}, pad.tilt(100), 0.001f);
        assertFalse("a long drag is no tap", pad.up(5000, 25));
        assertFalse(pad.held());
        assertTrue(pad.down(4, 100, 100, W, true, true, 6000));
    }

    @Test
    public void aTapClicksAndADragDoesNot() {
        AgvnWalkPad pad = new AgvnWalkPad();
        pad.down(0, 300, 500, W, true, true, 1000);
        pad.move(303, 502);
        assertTrue(pad.up(1100, 25));
        pad.down(0, 300, 500, W, true, true, 2000);
        pad.move(400, 500);
        assertFalse(pad.up(2100, 25));
        pad.down(0, 300, 500, W, true, true, 3000);
        assertFalse("held still for long: no click", pad.up(3600, 25));
        pad.down(0, 300, 500, W, true, true, 4000);
        assertFalse("taken away, never a click", pad.up(0, -1));
    }

    @Test
    public void theTiltIsFromWhereTheFingerLanded() {
        assertArrayEquals(new float[] {0f, 0f}, AgvnWalkPad.tilt(10, 0, 100), 0f);
        assertArrayEquals(new float[] {0.5f, -0.5f}, AgvnWalkPad.tilt(50, -50, 100), 0.001f);
        float[] far = AgvnWalkPad.tilt(300, 400, 100);
        assertEquals(1f, (float) Math.hypot(far[0], far[1]), 0.001f);
        assertEquals(0.6f, far[0], 0.001f);
        assertEquals(120f, AgvnWalkPad.radius(1080, 1f), 0.01f);
        assertEquals(160f, AgvnWalkPad.radius(720, 2f), 0.01f);
        assertEquals(1f, AgvnWalkPad.sizeAt(AgvnWalkPad.stepOf(1f)), 0f);
        assertEquals(0.5f, AgvnWalkPad.sizeAt(0), 0.001f);
        assertEquals(2f, AgvnWalkPad.sizeAt(AgvnCameraSettings.STEPS), 0.001f);
    }

    @Test
    public void eightWaysOfKeys() { // up, right, down, left
        assertArrayEquals(new boolean[] {true, false, false, false}, AgvnWalkPad.keys(0f, -1f));
        assertArrayEquals(new boolean[] {false, true, false, false}, AgvnWalkPad.keys(1f, 0.2f));
        assertArrayEquals(new boolean[] {true, true, false, false}, AgvnWalkPad.keys(0.7f, -0.7f));
        assertArrayEquals(new boolean[] {false, false, true, true}, AgvnWalkPad.keys(-0.5f, 0.6f));
        assertArrayEquals(new boolean[] {false, false, false, false}, AgvnWalkPad.keys(0f, 0f));
    }

    @Test
    public void theSettingIsOnUnlessThePlayerTurnsItOff() {
        AgvnCameraSettings s = AgvnCameraSettings.parse(null);
        assertTrue(s.walk);
        assertEquals("", s.format());
        s.walk = false;
        s.walkSize = 1.5f;
        assertEquals("walk=0;walkSize=1.5", s.format());
        AgvnCameraSettings back = AgvnCameraSettings.parse(s.format());
        assertFalse(back.walk);
        assertEquals(1.5f, back.walkSize, 0f);
        assertEquals(2f, AgvnCameraSettings.parse("walkSize=9").walkSize, 0f);
    }

    /** The walking finger is taken before the touchpad, which turns the camera with every finger it is given. */
    @Test
    public void theControlsViewTakesTheWalkingFingerBeforeTheTouchpad() throws Exception {
        File f = new File("src/main/java/com/winlator/cmod/widget/InputControlsView.java");
        String view = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        int down = view.indexOf("if (!handled && agvnWalk.down(pointerId, x, y)) handled = true;");
        assertTrue(down > 0 && view.indexOf("if (!handled) touchpadView.onTouchEvent(event);", down) - down < 200);
        assertTrue("a control under the finger comes first",
                down > view.indexOf("element.handleTouchDown(pointerId, x, y)"));
        assertTrue(view.contains("handled = agvnWalk.move(pid, x, y);"));
        assertTrue(view.contains("else if (agvnWalk.up(pointerId)) handled = true;"));
        assertTrue("the sidebar, the editor, hidden controls: no key stays held",
                view.contains("agvnWalk.release(); // AGVN: the walking stick's keys too"));
        assertTrue(view.contains("if (actionMasked == MotionEvent.ACTION_CANCEL) agvnWalk.release();"));
    }
}
