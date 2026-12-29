/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.webkit.WebView;

import com.winlator.cmod.R;

import java.io.File;
import java.util.function.Consumer;

/**
 * What the "Chạy nhẹ" toolkit asks of an HTML game ({@link AgvnHtmlActivity}): keys and mouse actions as page events
 * ({@link AgvnHtmlKeys}), Esc for the game menu (RPG Maker's menu and cancel key), the keyboard through
 * {@link AgvnHtmlTyping}, and the page's frame rate for the HUD.
 */
final class AgvnHtmlHost implements AgvnLightTools.Host {
    private final AgvnHtmlActivity activity;
    private final WebView web;
    private final AgvnHtmlTyping typing;
    private final AgvnHtmlCool cool;
    private final File root;
    private volatile int fps = -1;

    AgvnHtmlHost(AgvnHtmlActivity activity, WebView web, File root) {
        this.activity = activity;
        this.web = web;
        this.root = root;
        typing = new AgvnHtmlTyping(activity, web);
        cool = new AgvnHtmlCool(activity, web);
    }

    @Override
    public void binding(String binding, boolean down) {
        int action = AgvnLightActions.of(binding);
        if (action > 0) {
            String[] dom = AgvnLightActions.dom(action);
            if (dom != null) web.evaluateJavascript(AgvnHtmlKeys.press(dom, down), null);
        } else if (action == AgvnLightActions.RIGHT_CLICK) {
            boolean menu = AgvnHtmlRightButton.menu(activity.tools.layout);
            web.evaluateJavascript(AgvnHtmlKeys.rightButton(down, menu), null); // held as long as its key is
        } else if (down && action != AgvnLightActions.NONE) {
            web.evaluateJavascript(AgvnHtmlKeys.mouse(action), null);
        }
    }

    @Override
    public boolean canWheel() {
        return !rpgMaker(root);
    }

    /** The wheel as a real mouse's: one a script makes scrolls no list of the page itself (Tyrano's log, a Twine page). */
    @Override
    public void mouse(int action, float x, float y) {
        if (action != AgvnLightActions.RIGHT_CLICK) {
            wheel(action == AgvnLightActions.SCROLL_UP ? 1 : -1, x, y);
            return;
        }
        web.evaluateJavascript(AgvnHtmlKeys.point(x / web.getWidth(), y / web.getHeight()), null);
        web.evaluateJavascript(AgvnHtmlKeys.rightButton(true, false), null);
        web.postDelayed(() -> web.evaluateJavascript(AgvnHtmlKeys.rightButton(false, false), null), AgvnTouchMouse.HOLD);
    }

    private void wheel(int notch, float x, float y) {
        MotionEvent.PointerProperties mouse = new MotionEvent.PointerProperties();
        mouse.toolType = MotionEvent.TOOL_TYPE_MOUSE;
        MotionEvent.PointerCoords at = new MotionEvent.PointerCoords();
        at.x = x;
        at.y = y;
        at.setAxisValue(MotionEvent.AXIS_VSCROLL, notch);
        long now = SystemClock.uptimeMillis();
        MotionEvent event = MotionEvent.obtain(now, now, MotionEvent.ACTION_SCROLL, 1, new MotionEvent.PointerProperties[] {mouse},
                new MotionEvent.PointerCoords[] {at}, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_MOUSE, 0);
        web.dispatchGenericMotionEvent(event);
        event.recycle();
    }

    /** An RPG Maker page: html-fast.js steps its scene several times a frame. */
    @Override
    public boolean canFastForward() {
        return rpgMaker(root);
    }

    static boolean rpgMaker(File root) {
        return AgvnHtmlFiles.resolve(root, "/js/rpg_core.js") != null
                || AgvnHtmlFiles.resolve(root, "/js/rmmz_core.js") != null;
    }

    @Override
    public boolean eightWay() {
        return !rpgMaker(root);
    }

    @Override
    public boolean canTurn() {
        return true;
    }

    @Override
    public boolean canFloat() {
        return true;
    }

    @Override
    public boolean canTv() {
        return true;
    }

    @Override
    public void askPicture(Consumer<Float> told) {
        web.evaluateJavascript(AgvnHtmlKeys.PICTURE, shape -> told.accept(AgvnHtmlKeys.number(shape)));
    }

    @Override
    public void fastForward(int speed) {
        web.evaluateJavascript("window.__agvnFast&&window.__agvnFast(" + speed + ")", null);
    }

    /** RPG Maker MV/MZ goes by the clock (html-cool.js finds the MV games that do not); other pages have loops of their own. */
    @Override
    public boolean canCool() {
        return canFastForward();
    }

    @Override
    public void cool(boolean on, java.util.function.Consumer<Boolean> can) {
        cool.set(on, can);
    }

    /** An RPG Maker page: html-reading.js opens its save and load screens, and lets its messages go on. */
    @Override
    public boolean canRead() {
        return rpgMaker(root);
    }

    @Override
    public void read(String key) {
        web.evaluateJavascript("window.__agvnRead&&window.__agvnRead('" + key + "')",
                answer -> activity.tools.reading.said(key, String.valueOf(answer).replace("\"", "")));
    }

    /** In a place of the app's own, not the game's save screen ({@link AgvnHtmlQuick}). */
    @Override
    public Runnable quick(boolean load) {
        AgvnHtmlQuick quick = activity.quick;
        return quick == null ? null : load ? quick::load : quick::save;
    }

    @Override
    public boolean canPause() {
        return true;
    }

    /** As when the app is left: no frame, no timer, and RPG Maker's music fades out. */
    @Override
    public void pause(boolean on) {
        activity.pause(on);
    }

    /** A game whose plugins give the right mouse button a key gets a key for it ({@link AgvnHtmlRightButton}). */
    @Override
    public void addKeys(AgvnLightLayout layout) {
        if (AgvnHtmlRightButton.wanted(root) && AgvnHtmlRightButton.add(layout, activity.getString(R.string.agvn_light_right_button)))
            android.util.Log.i("AGVN", "HTML game uses the right mouse button (mouse2): a key for it added");
    }

    @Override
    public void openGameMenu() {
        String[] esc = AgvnLightActions.dom(KeyEvent.KEYCODE_ESCAPE);
        web.evaluateJavascript(AgvnHtmlKeys.press(esc, true), null);
        web.postDelayed(() -> web.evaluateJavascript(AgvnHtmlKeys.press(esc, false), null), 120);
    }

    /** "Trang game" ({@link AgvnHtmlChoicesDialog}). */
    @Override
    public int settingsLabel() {
        return AgvnHtmlChoicesDialog.label(activity.choices);
    }

    @Override
    public void openSettings() {
        AgvnHtmlChoicesDialog.open(activity.choices);
    }

    @Override
    public void showKeyboard() {
        typing.show();
    }

    @Override
    public void quit() {
        activity.quit();
    }

    @Override
    public void leave() {
        activity.leave();
    }

    @Override
    public Runnable windows() {
        return AgvnHtmlGame.hasWindowsExe(activity) ? activity::switchToWindows : null;
    }

    @Override
    public Runnable reload() {
        return activity.loading::again;
    }

    /** The last reading; asks the page for the next one (the HUD calls this off the UI thread). */
    @Override
    public int fps() {
        activity.runOnUiThread(() -> {
            if (!activity.isFinishing()) web.evaluateJavascript(AgvnHtmlKeys.FPS, v -> fps = parse(v));
        });
        return fps;
    }

    @Override
    public long gameMb() {
        return -1; // the page runs in WebView's own process, which the app cannot measure
    }

    @Override
    public String runner() {
        return AgvnHtmlGame.RUNNER_HTML;
    }

    @Override
    public int targetFps() {
        AgvnLightTools tools = activity.tools;
        if (tools != null && tools.cool != null && tools.cool.on()) return AgvnLightCool.FPS; // no slow game
        return 60; // RPG Maker MV/MZ and Tyrano move 60 times a second
    }

    private static int parse(String value) {
        try {
            return value != null ? Integer.parseInt(value.trim()) : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
