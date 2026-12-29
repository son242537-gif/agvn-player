/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.winlator.cmod.xserver.Window;

import org.junit.Test;

public class AgvnGameWindowTest {
    private final Window root = window(1, 0, null, 1280, 720), desktop = window(2, 2, "explorer.exe", 1280, 720);

    /** {@code group}: the window group Wine gives it, its own id for an application window, its owner's else. */
    private static Window window(int id, int group, String exe, int width, int height) {
        Window w = new Window(id, null, 0, 0, width, height, null) { // Android's SparseArray, which holds these, is a stub here
            @Override
            public String getClassName() {
                return exe != null ? exe : "";
            }

            @Override
            public int getWMHintsValue(WMHints hint) {
                return group;
            }
        };
        w.attributes.setMapped(true);
        return w;
    }

    private Window add(Window w) {
        desktop.addChild(w);
        return w;
    }

    public AgvnGameWindowTest() {
        root.addChild(desktop);
    }

    @Test
    public void theFormsOfADelphiProgramAreItsWindow() {
        add(window(10, 10, "Game.exe", 1, 1)); // the hidden window that owns them
        assertNull(AgvnGameWindow.find(root));
        Window form = add(window(11, 10, "Game.exe", 640, 480)), drawn = window(12, 0, null, 640, 480);
        form.addChild(drawn);
        assertSame(form, AgvnGameWindow.find(root));
        assertSame("its Direct3D frames are the game's", form, AgvnGameWindow.topLevel(drawn));
        assertEquals(1, AgvnGameWindow.count(root));
        add(window(13, 10, "Game.exe", 300, 120));
        assertEquals("it asks whether to quit", 2, AgvnGameWindow.count(root));
        assertSame(form, AgvnGameWindow.find(root));
        form.attributes.setMapped(false);
        assertNull("a box alone is not fitted to the screen", AgvnGameWindow.find(root));
    }

    @Test
    public void aGameCalledStartExeIsNotTheProgramThatStartsGames() {
        Window box = add(window(20, 20, "start.exe", 144, 106)); // "File not found."
        assertNull(AgvnGameWindow.find(root));
        assertNull(AgvnGameWindow.topLevel(box));
        Window game = add(window(21, 21, "Start.exe", 800, 600));
        assertSame(game, AgvnGameWindow.find(root));
        assertSame(game, AgvnGameWindow.topLevel(game));
    }

    @Test
    public void anApplicationWindowGoesFirstAsBefore() {
        add(window(30, 30, "Start.exe", 1024, 768)); // a launcher
        Window game = add(window(31, 31, "Game.exe", 640, 480)), owned = add(window(32, 31, "Game.exe", 800, 600));
        assertSame(game, AgvnGameWindow.find(root));
        assertEquals("what it owns is not counted", 1, AgvnGameWindow.count(root));
        assertSame(owned, AgvnGameWindow.topLevel(owned)); // it draws there
        assertNull("Wine's desktop", AgvnGameWindow.topLevel(desktop));
    }
}
