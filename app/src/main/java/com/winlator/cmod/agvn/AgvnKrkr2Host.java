/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;

import com.winlator.cmod.R;

import org.cocos2dx.lib.Cocos2dxRenderer;
import org.cocos2dx.lib.GameControllerAdapter;
import org.tvp.kirikiri2.KR2Activity;

/**
 * What the "Chạy nhẹ" toolkit ({@link AgvnLightTools}) asks of the KiriKiri engine: a key of the layout goes the way the
 * engine hears it ({@link AgvnKrkr2Keys}), the wheel as the wheel, the right button as two fingers, which is a right click
 * in this engine.
 */
final class AgvnKrkr2Host implements AgvnLightTools.Host {
    /** The name the engine is told for the "gamepad" the keys are. */
    private static final String PAD = "AGVN";
    private static final int TAP_MS = 100;
    private final AgvnKrkr2Activity activity;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AgvnFrameRate rate = new AgvnFrameRate();

    AgvnKrkr2Host(AgvnKrkr2Activity activity) {
        this.activity = activity;
        Cocos2dxRenderer.sFrameDrawn = () -> rate.drew(SystemClock.uptimeMillis());
    }

    @Override
    public void binding(String binding, boolean down) {
        int action = AgvnLightActions.of(binding);
        if (action > 0) key(action, down);
        else if (action == AgvnLightActions.LEFT_CLICK) key(KeyEvent.KEYCODE_ENTER, down); // the same in a novel
        else if (!down) return;
        else if (action == AgvnLightActions.RIGHT_CLICK) activity.rightClick();
        else if (action == AgvnLightActions.SCROLL_UP) activity.wheel(1);
        else if (action == AgvnLightActions.SCROLL_DOWN) activity.wheel(-1);
    }

    /** Android's {@code key} to the game; false when the engine has no way to hear it. */
    static boolean key(int key, boolean down) {
        int button = AgvnKrkr2Keys.button(key), own = AgvnKrkr2Keys.own(key);
        if (button != 0) GameControllerAdapter.onButtonEvent(PAD, 1, button, down, down ? 1 : 0, false);
        else if (own != 0) KR2Activity.nativeKeyAction(own, down);
        return button != 0 || own != 0;
    }

    private void tap(int engineKey) {
        KR2Activity.nativeKeyAction(engineKey, true);
        main.postDelayed(() -> KR2Activity.nativeKeyAction(engineKey, false), TAP_MS);
    }

    /** Esc, which opens what a right click does in a game made with KAG. */
    @Override
    public void openGameMenu() {
        tap(KeyEvent.KEYCODE_BACK);
    }

    /** The menu bar the game's window has on a PC, which the engine shows at the side with its mouse and its own exit. */
    @Override
    public int settingsLabel() {
        return R.string.agvn_nc_krkr2_menu_bar;
    }

    @Override
    public void openSettings() {
        tap(KeyEvent.KEYCODE_MENU);
    }

    @Override
    public void showKeyboard() {
        KR2Activity.showTextInput(0, 0, 1, 1);
    }

    @Override
    public void quit() {
        activity.end();
    }

    @Override
    public Runnable windows() {
        return AgvnHtmlGame.hasWindowsExe(activity) ? activity::switchToWindows : null;
    }

    @Override
    public int fps() {
        return rate.now(SystemClock.uptimeMillis());
    }

    @Override
    public String runner() {
        return AgvnHtmlGame.RUNNER_KRKR2;
    }

    @Override
    public int targetFps() {
        return -1; // the engine draws as often as the screen does, whatever the game needs
    }

    @Override
    public long gameMb() {
        return AgvnMemoryProbe.processMb();
    }
}
