/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import com.winlator.cmod.R;

import org.libsdl.app.SDLActivity;

import java.util.function.Consumer;

/**
 * What the "Chạy nhẹ" toolkit asks of Ren'Py ({@link AgvnRenpyActivity}): keys through SDL; the Windows layout's mouse
 * keys as a mouse at the screen's centre (right click: the game menu, wheel up: rollback, as on a PC); Esc for the
 * game menu; SDL's keyboard.
 */
final class AgvnRenpyHost implements AgvnLightTools.Host {
    private final AgvnRenpyActivity activity;

    AgvnRenpyHost(AgvnRenpyActivity activity) {
        this.activity = activity;
    }

    @Override
    public void binding(String binding, boolean down) {
        int action = AgvnLightActions.of(binding);
        if (action > 0) {
            if (down) SDLActivity.onNativeKeyDown(action);
            else SDLActivity.onNativeKeyUp(action);
        } else if (down && action != AgvnLightActions.NONE) {
            mouse(action);
        }
    }

    private void mouse(int action) {
        View screen = AgvnShot.game(activity.getWindow().getDecorView()); // upright it is not the whole screen
        if (screen != null) press(screen, action, screen.getWidth() / 2f, screen.getHeight() / 2f);
    }

    @Override
    public boolean canWheel() {
        return true;
    }

    /** The wheel turns what the mouse is on (the history, a list of saves), else it is rollback: the mouse goes there first. */
    @Override
    public void mouse(int action, float x, float y) {
        SDLActivity.onNativeMouse(0, MotionEvent.ACTION_HOVER_MOVE, x, y, false);
        press(activity.getWindow().getDecorView(), action, x, y);
    }

    private static void press(View screen, int action, float x, float y) {
        if (action == AgvnLightActions.SCROLL_UP || action == AgvnLightActions.SCROLL_DOWN) {
            SDLActivity.onNativeMouse(0, MotionEvent.ACTION_SCROLL, 0, action == AgvnLightActions.SCROLL_UP ? 1 : -1, false);
            return;
        }
        int button = action == AgvnLightActions.RIGHT_CLICK ? MotionEvent.BUTTON_SECONDARY
                : action == AgvnLightActions.MIDDLE_CLICK ? MotionEvent.BUTTON_TERTIARY : MotionEvent.BUTTON_PRIMARY;
        SDLActivity.onNativeMouse(button, MotionEvent.ACTION_DOWN, x, y, false);
        screen.postDelayed(() -> SDLActivity.onNativeMouse(0, MotionEvent.ACTION_UP, x, y, false), 60);
    }

    @Override
    public boolean canTurn() {
        return true;
    }

    @Override
    public boolean canFloat() {
        return true;
    }

    /** 4:3, the highest a game has: a wider one has all of the width in it too. One stretched over it gets a PC's 16:9. */
    @Override
    public void askPicture(Consumer<Float> told) {
        if (!activity.getIntent().getBooleanExtra(AgvnFullscreen.INTENT, false)) told.accept(4 / 3f);
    }

    @Override
    public boolean canRead() {
        return true;
    }

    @Override
    public void read(String key) {
        AgvnRenpyKeys.press(activity.readingFile(), key);
    }

    /** Ren'Py's own quick save and load, for a player whose keys have none. */
    @Override
    public Runnable quick(boolean load) {
        return () -> read(load ? AgvnReadingKeys.LOAD : AgvnReadingKeys.SAVE);
    }

    @Override
    public void openGameMenu() {
        SDLActivity.onNativeKeyDown(KeyEvent.KEYCODE_ESCAPE); // Ren'Py's game menu key
        SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_ESCAPE);
    }

    @Override
    public int settingsLabel() {
        return R.string.agvn_nc_reading_title;
    }

    @Override
    public void openSettings() {
        activity.openReading();
    }

    @Override
    public void showKeyboard() {
        SDLActivity.showTextInput(0, 0, 1, 1);
    }

    @Override
    public void quit() {
        activity.askRenpyToQuit();
    }

    @Override
    public boolean asksToQuit() {
        return true;
    }

    @Override
    public Runnable windows() {
        return AgvnHtmlGame.hasWindowsExe(activity) ? activity::switchToWindows : null;
    }

    @Override
    public int fps() {
        return AgvnRenpyFps.now();
    }

    @Override
    public String runner() {
        return AgvnHtmlGame.RUNNER_RENPY;
    }

    @Override
    public int targetFps() {
        return -1; // Ren'Py draws only when something on screen moves
    }

    @Override
    public long gameMb() {
        return AgvnMemoryProbe.processMb();
    }
}
