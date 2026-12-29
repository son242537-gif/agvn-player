/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import android.view.View;

import org.junit.Test;

/** The card "Bấm gì ở game này" of a game's first play lay over the menu's rows for its 15 seconds. */
public class AgvnWarningBarTest {
    private static final class Bar extends View {
        int shows = View.VISIBLE;

        Bar() {
            super(null);
        }

        @Override
        public void setVisibility(int visibility) {
            shows = visibility;
        }
    }

    @Test
    public void aBarIsNeverOverTheMenu() {
        Bar bar = new Bar();
        AgvnWarningBar.Aside aside = new AgvnWarningBar.Aside(bar);
        aside.onDrawerSlide(bar, 0.01f);
        assertEquals("gone with the menu's first step in", View.INVISIBLE, bar.shows);
        aside.onDrawerSlide(bar, 1);
        aside.onDrawerSlide(bar, 0.4f);
        assertEquals("the menu's \"Thoát\" asks while it still slides out", View.INVISIBLE, bar.shows);
        aside.onDrawerSlide(bar, 0);
        assertEquals("the question, the card or the warning is there once it is gone", View.VISIBLE, bar.shows);
    }
}
