/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Intent;
import android.os.Bundle;
import android.os.Process;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

import com.winlator.cmod.agvn.sdl.SDLActivity;

import java.io.File;
import java.io.IOException;

/**
 * Plays an NScripter game on "Chạy nhẹ" ({@link AgvnOnsGame}) with OnscripterYuri, in its own process (":onscripter"), as
 * {@link AgvnEasyRpgActivity} does with EasyRPG Player. Its library is not in the APK but in the part, unpacked by
 * {@link AgvnOnsGate}. The engine ends its process by itself when it cannot start a game: the library says so
 * ({@link AgvnLightDoctor}).
 */
public final class AgvnOnsActivity extends SDLActivity {
    static final String EXTRA_GAME_DIR = "agvn_ons_game_dir";
    private static final String FONT = "agvn/krkr2/DroidSansFallback.ttf";
    private String[] args = new String[0];
    private AgvnLightTools tools;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base)); // AGVN: the app's language
    }

    private String library() {
        return new File(AgvnOnsGame.ENGINE.dir(this), AgvnOnsGame.LIBRARY).getPath();
    }

    /** SDL's own takes a library of the APK, by its name. */
    @Override
    public void loadLibraries() {
        System.load(library());
    }

    /** Where SDL finds the function it starts the game with. */
    @Override
    protected String getMainSharedObject() {
        return library();
    }

    @Override
    protected String[] getArguments() {
        return args;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        String dir = getIntent().getStringExtra(EXTRA_GAME_DIR);
        File gameDir = new File(dir != null ? dir : ""), saves = new File(gameDir, AgvnOnsGame.SAVES);
        boolean ready = AgvnOnsGame.canRun(gameDir) && (saves.isDirectory() || saves.mkdirs());
        if (ready) try { // the engine makes no folder, and a Japanese game brings no font
            File font = AgvnRgssFiles.copyAsset(this, FONT, new File(getFilesDir(), "onscripter-font.ttf"), true);
            args = AgvnOnsGame.args(gameDir, font).toArray(new String[0]);
        } catch (IOException e) {
            Log.e("AGVN", "OnscripterYuri's font could not be written", e);
            ready = false;
        }
        super.onCreate(savedInstanceState);
        if (mBrokenLibraries) return; // SDL shows its own error
        if (!ready) {
            end();
            return;
        }
        new ONScripter().nativeInitJavaCallbacks();
        AgvnLightSession.begin(this, AgvnHtmlGame.RUNNER_ONS, gameDir); // "Tự sửa lỗi" reads how it ends
        String name = getIntent().getStringExtra("shortcut_name");
        tools = AgvnLightTools.attach(this, AgvnLayouts.VN, name, gameDir, new AgvnOnsHost(this));
        AgvnLightSession.started(this);
        AgvnKeepAlive.start(this, AgvnKeepAlive.Ons.class, name); // keeps running in the background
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

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (tools != null && tools.dispatchKey(event)) return true; // a gamepad's
        boolean mouse = (event.getSource() & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE;
        if (event.getKeyCode() != KeyEvent.KEYCODE_BACK || mouse) return super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled() && tools != null) tools.onBack();
        return true;
    }

    /** Keeps the orientation the manifest sets, or "Xoay dọc", as {@link AgvnEasyRpgActivity} does. */
    @Override
    public void setOrientationBis(int w, int h, boolean resizable, String hint) {
    }

    /** "Chạy bằng Windows": the shortcut remembers Wine and the game starts there; this process ends. */
    void switchToWindows() {
        Intent intent = AgvnHtmlGame.toWindows(this, EXTRA_GAME_DIR);
        if (intent != null) startActivity(intent);
        end();
    }

    /** Ends this process: SDL cannot start twice in one process, and the app's screens live elsewhere. */
    private void end() {
        AgvnLightSession.ended(this); // a choice of the player or the game, never a crash
        Process.killProcess(Process.myPid());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isFinishing()) end();
    }
}
