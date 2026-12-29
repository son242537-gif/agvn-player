/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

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
}
