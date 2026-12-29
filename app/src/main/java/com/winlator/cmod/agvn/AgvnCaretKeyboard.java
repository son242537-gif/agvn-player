/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowInsets;

import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;

import java.util.HashSet;
import java.util.Set;

/**
 * The Android keyboard for a text field of a Windows game: up when the field takes typing, down when it no longer
 * does, if it came up so. A field of Windows (a name box, a launcher's) shows a text caret; a field the game draws
 * itself (Ren'Py's and SDL's, Unity's, Unreal's, Godot's) has none, but the game turns its text input on for it: an
 * input context for its window, after it had none (agvn-winhandler.exe 5). Both are told by
 * {@link AgvnMouseLook#TEXT} and {@link AgvnMouseLook#TYPING}. A player who put the keyboard down keeps it down until
 * the next field. A game's own field that comes before the game has shown a picture waits for it. A game whose own
 * fields got the keyboard {@link #UNUSED} times in a row and nothing was typed gets no more of it, the next times it is
 * played too: it turns its text input on for something else. [⌨] opens the keyboard at any time, and a player who then
 * types into such a field gets it by itself again. Either way the keyboard is {@link AgvnWinTyping}'s. UI thread.
 */
public final class AgvnCaretKeyboard {
    /** The times in a row the keyboard came up for the game's own fields unused, after which it does no more. */
    static final int UNUSED = 2;
    /** Kept with the game: how many such times so far. */
    static final String EXTRA_UNUSED = "agvnKeyboardUnused";
    /** How soon a field that waits for the game's first picture looks for it again. */
    private static final long LOOK_MS = 500;
    private static AgvnCaretKeyboard current;

    /** The game's screen, as this class needs it. */
    interface Screen {
        boolean keyboardUp();

        /** Whether the game has shown no picture yet. */
        boolean blank();

        void show();

        void hide();

        void later(Runnable look);

        /** The game keeps {@code unused} for the next times it is played. */
        void keep(int unused);
    }

    private final Screen screen;
    private final Set<String> told = new HashSet<>();
    /** The game's fields now (TEXT, TYPING or 0), and whether the keyboard came up for one, so it goes down with it. */
    private int state;
    private boolean raised, waiting;
    private int unused;

    AgvnCaretKeyboard(Screen screen, int unused) {
        this.screen = screen;
        this.unused = unused;
    }

    /** Listens to the game's text fields (after the X server exists). */
    public static void attach(XServerDisplayActivity activity) {
        Shortcut game = activity.agvnShortcut();
        AgvnCaretKeyboard keyboard = new AgvnCaretKeyboard(screen(activity), count(game != null ? game.getExtra(EXTRA_UNUSED) : ""));
        current = keyboard;
        activity.getXServer().agvnMouseLook.setOnText(text -> activity.runOnUiThread(() -> {
            if (!activity.isFinishing() && !activity.isDestroyed()) keyboard.changed(text);
        }));
    }

    /** The player typed with the Android keyboard: a game's own field that is on now is a real one. */
    static void typed() {
        if (current != null) current.used();
    }

    /** Whether a field ({@code state}: RC_AGVN_STATE's TEXT and TYPING) brings the keyboard up. Pure Java. */
    static boolean raises(int state, boolean up, int unused) {
        if (state == 0 || up) return false;
        return (state & AgvnMouseLook.TEXT) != 0 || unused < UNUSED;
    }

    /** The number kept with a game; 0 for none, or for one that is no number. */
    static int count(String kept) {
        try {
            return Integer.parseInt(kept);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** The game's fields changed: {@code now} is TEXT, TYPING or both, 0 when none takes typing. */
    void changed(int now) {
        state = now;
        if (now != 0) look();
        else if (raised) {
            raised = false;
            screen.hide();
        }
    }

    private void look() {
        boolean up = screen.keyboardUp(), own = (state & AgvnMouseLook.TEXT) == 0;
        if (!raises(state, up, unused)) {
            if (state != 0 && !up) tell("Game bật nhập chữ cho ô nó tự vẽ: không tự mở bàn phím, vì mở " + UNUSED
                    + " lần trước không ai gõ gì ([⌨] vẫn mở được; gõ vào ô đó thì lần sau lại tự mở)");
            return;
        }
        if (own && screen.blank()) {
            tell("Game bật nhập chữ khi chưa có hình: có hình mới mở bàn phím");
            if (!waiting) screen.later(() -> {
                waiting = false;
                look();
            });
            waiting = true;
            return;
        }
        raised = true;
        if (own) screen.keep(++unused);
        screen.show();
        tell(own ? "Game bật nhập chữ cho ô nó tự vẽ (Ren'Py, SDL, Unity, Godot): mở bàn phím"
                : "Game có ô nhập chữ (con trỏ nhập chữ của Windows): mở bàn phím");
    }

    void used() {
        if ((state & AgvnMouseLook.TYPING) == 0 || unused == 0) return;
        unused = 0;
        screen.keep(0);
    }

    private void tell(String event) {
        if (told.add(event)) AgvnSessionLog.event(event);
    }

    private static Screen screen(XServerDisplayActivity activity) {
        Handler handler = new Handler(Looper.getMainLooper());
        return new Screen() {
            @Override
            public boolean keyboardUp() {
                return imeShown(activity.getWindow().getDecorView());
            }

            @Override
            public boolean blank() {
                return AgvnBlackScreen.blank();
            }

            @Override
            public void show() {
                AgvnWinTyping.of(activity).show();
            }

            @Override
            public void hide() {
                AgvnWinTyping.of(activity).hide();
            }

            @Override
            public void later(Runnable look) {
                handler.postDelayed(() -> {
                    if (!activity.isFinishing() && !activity.isDestroyed()) look.run();
                }, LOOK_MS);
            }

            @Override
            public void keep(int unused) {
                Shortcut game = activity.agvnShortcut();
                if (game == null) return;
                game.putExtra(EXTRA_UNUSED, unused > 0 ? String.valueOf(unused) : null);
                game.saveData();
            }
        };
    }

    /** Whether the keyboard is up; false when Android cannot say (before 11). */
    static boolean imeShown(View decor) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false;
        WindowInsets insets = decor.getRootWindowInsets();
        return insets != null && insets.isVisible(WindowInsets.Type.ime());
    }
}
