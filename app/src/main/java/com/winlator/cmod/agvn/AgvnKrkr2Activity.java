/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import org.tvp.kirikiri2.KR2Activity;

import java.io.File;
import java.util.Locale;
import java.util.Map;

/**
 * Plays a KiriKiri visual novel on "Chạy nhẹ" ({@link AgvnKrkr2Game}) with AGVN's build of the Kirikiroid2 engine
 * (libkrkr2yuri.so, scripts/agvn/kirikiri), in its own process (":krkr2"): the engine ends by ending its process, and
 * a crash there never takes the app down. The engine's Java side is {@link KR2Activity} (app/src/krkr2); this class
 * tells it which game to start, and tells the app how the run went ({@link AgvnLightSession}).
 * <p>A finger is the mouse, as the engine has it; the bar, the on-screen keys and the menu are the ones of the other
 * "Chạy nhẹ" games ({@link AgvnKrkr2Host}). An error that ends the game shows with its ways on ({@link AgvnKrkr2Log}).
 */
public class AgvnKrkr2Activity extends KR2Activity {
    private static final String TAG = "AGVN";
    public static final String EXTRA_GAME_DIR = "agvn_krkr2_game_dir";
    /** Fingers the engine takes the right click for: none a hand on the screen has. */
    private static final int FINGER = 10;
    private AgvnLightTools tools;
    private File gameDir;
    private long startedMs;

    /**
     * Called by AgvnHtmlGame.redirect for a shortcut set to "Chạy nhẹ" KiriKiri. Returns false, so the game runs in
     * Wine, when its folder moved or is no longer a game the engine can read.
     */
    static boolean start(Activity activity, Intent from, Map<String, String> extras) {
        String dir = extras.get(AgvnGameImporter.EXTRA_GAME_DIR);
        File gameDir = dir != null && !dir.isEmpty() ? new File(dir) : null;
        if (!AgvnKrkr2Game.canRun(gameDir)) return false;
        Intent intent = new Intent(activity, AgvnKrkr2Activity.class);
        if (from.getExtras() != null) intent.putExtras(from.getExtras());
        intent.putExtra(EXTRA_GAME_DIR, gameDir.getPath());
        activity.startActivity(intent);
        return true;
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base)); // AGVN: the app's language
    }

    /** cocos2d-x reads the library's name from the app's manifest; this activity names its own. */
    @Override
    protected void onLoadNativeLibraries() {
        System.loadLibrary("krkr2yuri");
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        String dir = getIntent().getStringExtra(EXTRA_GAME_DIR);
        gameDir = dir != null && !dir.isEmpty() ? new File(dir) : null;
        startedMs = System.currentTimeMillis();
        File startup = AgvnKrkr2Game.startup(gameDir);
        if (startup != null) AgvnKrkr2Keys.prepare(gameDir); // the engine reads it as it starts
        // the engine asks for this as it starts; with none it shows its own file browser
        sStartupPath = startup != null ? startup.getPath() : "";
        // its own menus in the app's language, where the engine has the texts (assets/agvn/krkr2/locale)
        sLocaleName = AgvnKrkr2Game.localeName(AgvnLanguage.locale(AgvnLanguage.picked(this), Locale.getDefault()));
        Log.i(TAG, "KiriKiri engine starts " + (startup != null ? startup.getPath() : "with no game"));
        super.onCreate(savedInstanceState);
        AgvnLightSession.begin(this, AgvnHtmlGame.RUNNER_KRKR2, gameDir); // "Tự sửa lỗi" reads how it ends
        String name = getIntent().getStringExtra("shortcut_name");
        tools = AgvnLightTools.attach(this, AgvnLayouts.VN, name, gameDir, new AgvnKrkr2Host(this));
        AgvnLightSession.started(this);
        AgvnKeepAlive.startKrkr2(this, name); // keeps running in the background
    }

    @Override
    protected void onPause() {
        if (tools != null) tools.onPause(); // no key stays down while the game is in the background
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tools != null) tools.onResume();
    }

    /** Each finger to the on-screen keys or to the game, as it landed ({@link AgvnTouchSplit}). */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        return tools != null ? tools.dispatchTouch(event, super::dispatchTouchEvent) : super.dispatchTouchEvent(event);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        return tools != null ? tools.padInput.motion(event, super::dispatchGenericMotionEvent) : super.dispatchGenericMotionEvent(event);
    }

    /** Back opens the menu; a real keyboard's and a gamepad's keys, but for a text being typed, go as the on-screen ones. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (tools != null && tools.dispatchKey(event)) return true; // a gamepad's
        boolean mouse = (event.getSource() & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE;
        int key = event.getKeyCode();
        if (key == KeyEvent.KEYCODE_BACK && !mouse) {
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled() && tools != null) tools.onBack();
            return true;
        }
        boolean typing = mTextEdit != null && mTextEdit.getVisibility() == View.VISIBLE;
        if (tools == null || typing || tools.waiting() || !AgvnKrkr2Keys.reaches(key)) return super.dispatchKeyEvent(event);
        return event.getRepeatCount() > 0 || AgvnKrkr2Host.key(key, event.getAction() == KeyEvent.ACTION_DOWN);
    }

    /** Two fingers down and up in the middle of the picture: a right click there, as the engine has it. */
    void rightClick() {
        View game = getGLSurfaceView();
        long now = SystemClock.uptimeMillis();
        MotionEvent.PointerProperties[] fingers = {new MotionEvent.PointerProperties(), new MotionEvent.PointerProperties()};
        MotionEvent.PointerCoords[] places = {new MotionEvent.PointerCoords(), new MotionEvent.PointerCoords()};
        for (int i = 0; i < 2; i++) {
            fingers[i].id = FINGER + i;
            places[i].x = game.getWidth() / 2f;
            places[i].y = game.getHeight() / 2f;
        }
        int second = 1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT;
        int[][] steps = {{MotionEvent.ACTION_DOWN, 1}, {MotionEvent.ACTION_POINTER_DOWN | second, 2},
                {MotionEvent.ACTION_POINTER_UP | second, 2}, {MotionEvent.ACTION_UP, 1}};
        for (int[] step : steps) {
            MotionEvent e = MotionEvent.obtain(now, now, step[0], step[1], fingers, places, 0, 0, 1, 1, 0, 0,
                    InputDevice.SOURCE_TOUCHSCREEN, 0);
            game.onTouchEvent(e);
            e.recycle();
        }
    }

    /** The mouse wheel, up for the text before ({@code up} 1) or down (-1). */
    void wheel(int up) {
        scrollWheel(-up);
    }

    /** An error that ends the game: the engine waits for its OK, and quits then ({@link AgvnKrkr2Log#isError}). */
    @Override
    protected boolean onEngineMessage(String title, String text, String[] buttons) {
        if (!AgvnKrkr2Log.isError(title, buttons, GetVersion())) return false;
        Log.w(TAG, "KiriKiri game stopped on an error: " + text);
        AgvnLightSession.shown(this, text); // this dialog offers the ways on; the library does not ask again
        AgvnKrkr2Log.save(getIntent().getStringExtra("shortcut_name"), text, gameDir, startedMs);
        boolean windows = AgvnHtmlGame.hasWindowsExe(this);
        runOnUiThread(() -> {
            if (isFinishing()) answerMessage(0);
            else AgvnRgssFailure.ask(this, text, null, gameDir, windows, this::switchToWindows, () -> answerMessage(0));
        });
        return true;
    }

    /** "Chạy bằng Windows": the shortcut remembers Wine and the game starts there; this process ends. */
    void switchToWindows() {
        Intent intent = AgvnHtmlGame.toWindows(this, EXTRA_GAME_DIR);
        if (intent != null) startActivity(intent);
        end();
    }

    /** Ends this process: the engine cannot start twice in one, and the app's screens live elsewhere. */
    void end() {
        AgvnLightSession.ended(this); // a choice of the player, never a crash
        Process.killProcess(Process.myPid());
    }

    /** The engine quits (its menu's exit, or the game's own): a choice of the player or the game, never a crash. */
    @Override
    protected void onEngineExit() {
        AgvnLightSession.ended(this);
    }

    @Override
    public void onDestroy() {
        if (isFinishing()) AgvnLightSession.ended(this);
        super.onDestroy(); // ends the process
    }
}
