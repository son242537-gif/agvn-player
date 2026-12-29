/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.agvn.sdl.SDLActivity;

import java.util.function.Consumer;

/**
 * What the "Chạy nhẹ" toolkit ({@link AgvnLightTools}) asks of EasyRPG Player: keys through SDL, its cancel key for
 * the game's menu, its own "fast forward" keys for "Tua nhanh", its own pause, SDL's quit event to close.
 */
final class AgvnEasyRpgHost implements AgvnLightTools.Host {
    /** RPG Maker 2000 and 2003 draw 60 frames a second. */
    static final int FPS = 60;
    private final AgvnEasyRpgActivity activity;
    private final Handler main = new Handler(Looper.getMainLooper());
    /** The "fast forward" key EasyRPG Player has held now; 0: none. */
    private int fastKey;

    AgvnEasyRpgHost(AgvnEasyRpgActivity activity) {
        this.activity = activity;
    }

    @Override
    public void binding(String binding, boolean down) {
        int key = AgvnLightActions.of(binding);
        if (key <= 0) return;
        if (down) SDLActivity.onNativeKeyDown(key);
        else SDLActivity.onNativeKeyUp(key);
    }

    @Override
    public void openGameMenu() {
        SDLActivity.onNativeKeyDown(KeyEvent.KEYCODE_X); // the cancel key: opens the menu on the map, or goes back
        main.postDelayed(() -> SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_X), 100); // held for a few frames
    }

    @Override
    public int settingsLabel() {
        return R.string.agvn_nc_easyrpg_settings;
    }

    /** EasyRPG Player's own screen (sound, picture, font, text size...), in English; it forgets what is not saved there. */
    @Override
    public void openSettings() {
        SDLActivity.onNativeKeyDown(KeyEvent.KEYCODE_F1);
        main.postDelayed(() -> SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_F1), 100);
        Toast.makeText(activity, R.string.agvn_nc_easyrpg_settings_hint, Toast.LENGTH_LONG).show();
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

    /** RPG Maker's 4:3. */
    @Override
    public void askPicture(Consumer<Float> told) {
        told.accept(4 / 3f);
    }

    @Override
    public boolean canFastForward() {
        return true;
    }

    /** EasyRPG Player's own two keys, which work while held: F for 3 times as fast, G for 10. It has no others. */
    @Override
    public int[] fastSpeeds() {
        return new int[]{3, 10};
    }

    @Override
    public void fastForward(int speed) {
        if (fastKey != 0) SDLActivity.onNativeKeyUp(fastKey);
        fastKey = speed <= 1 ? 0 : speed == 10 ? KeyEvent.KEYCODE_G : KeyEvent.KEYCODE_F;
        if (fastKey != 0) SDLActivity.onNativeKeyDown(fastKey);
    }

    @Override
    public boolean canPause() {
        return true;
    }

    /**
     * EasyRPG Player's own pause, the one a dialog over the game gives it: its window has lost the focus. It stands
     * still, its music too, until the focus is back. It has then forgotten the keys, so a locked "Tua nhanh" is
     * pressed again.
     */
    @Override
    public void pause(boolean on) {
        SDLActivity.nativeFocusChanged(!on);
        if (on || fastKey == 0) return;
        SDLActivity.onNativeKeyUp(fastKey);
        SDLActivity.onNativeKeyDown(fastKey);
    }

    @Override
    public Runnable windows() {
        return AgvnHtmlGame.hasWindowsExe(activity) ? activity::switchToWindows : null;
    }

    @Override
    public int fps() {
        return AgvnEasyRpgActivity.fps();
    }

    @Override
    public String runner() {
        return AgvnHtmlGame.RUNNER_EASYRPG;
    }

    @Override
    public int targetFps() {
        return FPS;
    }

    @Override
    public long gameMb() {
        return AgvnMemoryProbe.processMb();
    }
}
