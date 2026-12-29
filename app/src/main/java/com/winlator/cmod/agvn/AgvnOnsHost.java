/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;

import com.winlator.cmod.agvn.sdl.SDLActivity;

import java.util.function.Consumer;

/**
 * What the "Chạy nhẹ" toolkit ({@link AgvnLightTools}) asks of OnscripterYuri. On Android it hears fingers and keys but no
 * mouse, so each mouse key of the layout is the key that does the same in NScripter ({@link #key}).
 */
final class AgvnOnsHost implements AgvnLightTools.Host {
    private final AgvnOnsActivity activity;
    private final Handler main = new Handler(Looper.getMainLooper());

    AgvnOnsHost(AgvnOnsActivity activity) {
        this.activity = activity;
    }

    /** The Android key for {@code binding}, 0 for one the engine has no use for. */
    static int key(String binding) {
        int action = AgvnLightActions.of(binding);
        if (action > 0 || action == AgvnLightActions.NONE) return Math.max(action, 0);
        if (action == AgvnLightActions.RIGHT_CLICK) return KeyEvent.KEYCODE_ESCAPE; // the game's menu
        if (action == AgvnLightActions.SCROLL_UP) return KeyEvent.KEYCODE_DPAD_LEFT; // the text before
        if (action == AgvnLightActions.SCROLL_DOWN) return KeyEvent.KEYCODE_DPAD_RIGHT;
        return action == AgvnLightActions.MIDDLE_CLICK ? 0 : KeyEvent.KEYCODE_ENTER;
    }

    @Override
    public void binding(String binding, boolean down) {
        int key = key(binding);
        if (key == 0) return;
        if (down) SDLActivity.onNativeKeyDown(key);
        else SDLActivity.onNativeKeyUp(key);
    }

    @Override
    public void openGameMenu() {
        SDLActivity.onNativeKeyDown(KeyEvent.KEYCODE_ESCAPE);
        main.postDelayed(() -> SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_ESCAPE), 100);
    }

    @Override
    public void showKeyboard() {
        SDLActivity.showTextInput(0, 0, 1, 1);
    }

    @Override
    public void quit() {
        SDLActivity.nativeSendQuit(); // as when a PC window is closed
    }

    @Override
    public boolean canTurn() {
        return true;
    }

    /** NScripter's 4:3. */
    @Override
    public void askPicture(Consumer<Float> told) {
        told.accept(4 / 3f);
    }

    @Override
    public Runnable windows() {
        return AgvnHtmlGame.hasWindowsExe(activity) ? activity::switchToWindows : null;
    }

    @Override
    public int fps() {
        return -1; // the engine does not say
    }

    @Override
    public String runner() {
        return AgvnHtmlGame.RUNNER_ONS;
    }

    @Override
    public int targetFps() {
        return -1; // it draws only when something on screen moves
    }

    @Override
    public long gameMb() {
        return AgvnMemoryProbe.processMb();
    }
}
