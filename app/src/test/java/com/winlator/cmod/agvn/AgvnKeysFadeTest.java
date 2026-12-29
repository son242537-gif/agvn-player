/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.MotionEvent;

import org.junit.Test;

/** "Tự ẩn phím ảo khi không chạm": the wait runs only while no finger is on the screen. */
public class AgvnKeysFadeTest {
    @Test
    public void aFingerDownStopsTheWait() {
        assertEquals(-1, AgvnKeysFade.idle(MotionEvent.ACTION_DOWN));
    }

    @Test
    public void aHeldKeyStaysWhileOtherFingersComeAndGo() {
        assertEquals(0, AgvnKeysFade.idle(MotionEvent.ACTION_MOVE));
        assertEquals(0, AgvnKeysFade.idle(MotionEvent.ACTION_POINTER_DOWN));
        assertEquals(0, AgvnKeysFade.idle(MotionEvent.ACTION_POINTER_UP));
    }

    @Test
    public void theLastFingerUpStartsIt() {
        assertEquals(AgvnKeysFade.IDLE_MS, AgvnKeysFade.idle(MotionEvent.ACTION_UP));
        assertEquals("the phone took the touch away", AgvnKeysFade.IDLE_MS, AgvnKeysFade.idle(MotionEvent.ACTION_CANCEL));
    }

    private final AgvnKeysFade.Waking waking = new AgvnKeysFade.Waking();

    /** A finger lands, on a button or not, and lifts: whether the touch was for the keys' coming back only. */
    private boolean tap(boolean gone, boolean button) {
        waking.keys(gone);
        waking.down(true);
        waking.keys(false); // they are shown for it
        boolean only = waking.only(MotionEvent.ACTION_DOWN, button);
        assertEquals("till the last finger is up", only, waking.only(MotionEvent.ACTION_MOVE, false));
        assertEquals(only, waking.only(MotionEvent.ACTION_UP, false));
        return only;
    }

    @Test
    public void aFingerOnAButtonNobodySawPressesNothing() {
        assertTrue(tap(true, true));
        assertFalse("the button is there to be seen now", tap(false, true));
    }

    @Test
    public void aTapOnTheGameIsTheGames() {
        assertFalse("the next line of the story", tap(true, false));
    }

    @Test
    public void aMouseBringsNoKeysBack() {
        waking.keys(true);
        waking.down(false);
        assertFalse(waking.only(MotionEvent.ACTION_DOWN, true));
    }
}
