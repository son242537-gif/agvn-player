/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.MotionEvent;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;

import javax.xml.parsers.DocumentBuilderFactory;

/** "Khóa chạm": what counts as holding the line that unlocks, and where the player finds it. */
public class AgvnTouchLockTest {
    private final AgvnTouchLock.Holding holding = new AgvnTouchLock.Holding();

    @Test
    public void aFingerThatStaysOnTheLineHoldsIt() {
        holding.touch(MotionEvent.ACTION_DOWN, true);
        holding.touch(MotionEvent.ACTION_MOVE, true);
        assertTrue(holding.on());
        holding.touch(MotionEvent.ACTION_UP, true);
        assertFalse(holding.on());
    }

    @Test
    public void aFingerThatSlidesOnOrOffTheLineDoesNot() {
        holding.touch(MotionEvent.ACTION_DOWN, false);
        holding.touch(MotionEvent.ACTION_MOVE, true);
        assertFalse(holding.on());
        holding.touch(MotionEvent.ACTION_DOWN, true);
        holding.touch(MotionEvent.ACTION_MOVE, false);
        holding.touch(MotionEvent.ACTION_MOVE, true);
        assertFalse(holding.on());
    }

    @Test
    public void aPalmDoesNot() {
        holding.touch(MotionEvent.ACTION_DOWN, true);
        holding.touch(MotionEvent.ACTION_POINTER_DOWN, true);
        assertFalse(holding.on());
        holding.touch(MotionEvent.ACTION_POINTER_UP, true);
        holding.touch(MotionEvent.ACTION_MOVE, true);
        assertFalse(holding.on());
        holding.touch(MotionEvent.ACTION_DOWN, true);
        holding.touch(MotionEvent.ACTION_CANCEL, true);
        assertFalse(holding.on());
    }

    /** The sidebar of a Windows game has both rows, once each, with the ids {@link AgvnClock#attach} looks for. */
    @Test
    public void theSidebarHasTheTimeAndTheLock() throws Exception {
        Document layout = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File("src/main/res/layout/left_sidebar_original.xml"));
        assertEquals(1, withId(layout, "SWClock", "Switch"));
        assertEquals(1, withId(layout, "BTItemTouchLock", "TextView"));
    }

    private static int withId(Document layout, String id, String tag) {
        NodeList views = layout.getElementsByTagName(tag);
        int found = 0;
        for (int i = 0; i < views.getLength(); i++)
            if (("@+id/" + id).equals(((Element) views.item(i)).getAttribute("android:id"))) found++;
        return found;
    }
}
