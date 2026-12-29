/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.xserver.Window;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The running game's own window: the largest mapped application window, the programs that start it left out (Wine's
 * explorer.exe, its desktop and shell; winhandler.exe, or AGVN's, and start.exe, which open the game's exe and show
 * Wine's "File not found." box when it is gone: "Vừa màn hình" took a 144x106 one for a game's small frame). In Wine's
 * virtual desktop ("explorer /desktop=shell,WxH") the game's windows are children of the desktop's window, not of the
 * root, so every level is searched.
 *
 * <p>A game may have no such window: the forms of a Delphi program belong to a hidden one of its own, which makes them no
 * application windows, and a game's own exe may be called Start.exe. Then its largest window of any kind counts, from
 * {@link #MIN_WIDTH} x {@link #MIN_HEIGHT} on: the boxes of Wine's start.exe are smaller. Call with the X server's window
 * manager locked.
 */
final class AgvnGameWindow {
    private static final String[] STARTERS = {"explorer.exe", "winhandler.exe", AgvnRawMouse.EXE, "start.exe"};
    private static final int MIN_WIDTH = 320, MIN_HEIGHT = 240;

    private AgvnGameWindow() {}

    /** True for a window of a program that starts games ({@link #STARTERS}), never the game's ("GameStart.exe" is). */
    static boolean starter(String className) {
        for (String part : className.toLowerCase(Locale.ROOT).split("[^a-z0-9._-]+"))
            for (String name : STARTERS) if (part.equals(name)) return true;
        return false;
    }

    static Window find(Window root) {
        Window best = null;
        long bestArea = 0;
        for (Window w : windows(root)) {
            long area = (long) w.getWidth() * w.getHeight();
            if (area > bestArea && (own(w) || large(w))) {
                best = w;
                bestArea = area;
            }
        }
        return best;
    }

    /** How many game windows {@link #find} weighs: one more after a close request means a "quit?" box. */
    static int count(Window root) {
        return windows(root).size();
    }

    /** The game's application windows, or without one, its other windows. */
    private static List<Window> windows(Window root) {
        List<Window> own = new ArrayList<>(), other = new ArrayList<>();
        ArrayDeque<Window> todo = new ArrayDeque<>(root.getChildren());
        while (!todo.isEmpty()) {
            Window w = todo.pop();
            if (!w.attributes.isMapped()) continue;
            if (own(w)) {
                own.add(w);
            } else {
                if (other(w)) other.add(w);
                todo.addAll(w.getChildren()); // the desktop's windows, Wine's own
            }
        }
        return own.isEmpty() ? other : own;
    }

    private static boolean own(Window w) {
        return w.isApplicationWindow() && !starter(w.getClassName());
    }

    /** A window another one of the game owns, or one of a game called Start.exe. The windows inside one have no class. */
    private static boolean other(Window w) {
        String name = w.getClassName();
        return !name.isEmpty() && AgvnOwnWindow.game(name) && w.getWidth() > 1 && w.getHeight() > 1;
    }

    private static boolean large(Window w) {
        return w.getWidth() >= MIN_WIDTH && w.getHeight() >= MIN_HEIGHT;
    }

    /** The game window {@code w} is part of (itself or an ancestor, as {@link #find} counts them), or null. */
    static Window topLevel(Window w) {
        for (Window p = w; p != null; p = p.getParent()) if (own(p)) return p;
        for (Window p = w; p != null; p = p.getParent()) if (other(p) && large(p)) return p;
        return null;
    }
}
