/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Intent;
import android.os.Bundle;
import android.os.Process;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

import org.godotengine.godot.Godot;
import org.godotengine.godot.GodotActivity;
import org.godotengine.godot.plugin.GodotPlugin;

import java.io.File;
import java.util.Collections;
import java.util.Set;

/**
 * Plays a Godot 4 game on "Chạy nhẹ" ({@link AgvnGodotLight}) with Godot for Android, in its own process (":godot"):
 * Godot cannot start twice in one process, and a crash there never takes the app down. The game's pack, log and FPS cap
 * come in the command line; user:// and the exe's path, which AGVN's engine reads (scripts/agvn/godot/patches), in the
 * environment. The "Chạy nhẹ" toolkit ({@link AgvnLightTools}) gives the keys, the ⌨ ✎ 👁 ☰ bar, the menu on Back and the
 * HUD. A game that ends before its first frame says so and offers "Chạy bằng Windows".
 */
public class AgvnGodotActivity extends GodotActivity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.winlator.cmod.agvn.AgvnLanguage.wrap(base)); // AGVN: the app's language
    }

    private static final String TAG = "AGVN";
    public static final String EXTRA_GAME_DIR = "agvn_godot_game_dir", EXTRA_EXE = "agvn_godot_exe",
            EXTRA_APPDATA = "agvn_godot_appdata", EXTRA_LOG = "agvn_godot_log";
    /** GodotActivity.EXTRA_COMMAND_LINE_PARAMS: read from the intent of an activity that is not exported. */
    public static final String EXTRA_COMMAND_LINE = "command_line_params";

    private AgvnLightTools tools;
    private File gameDir;
    private volatile boolean drawing;
    private boolean ending;
    final AgvnFrameRate frames = new AgvnFrameRate();
    /** Where the player last touched the game, for the mouse buttons of on-screen keys. */
    float touchX = -1, touchY = -1;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        Intent intent = getIntent();
        String dir = intent.getStringExtra(EXTRA_GAME_DIR);
        gameDir = dir != null ? new File(dir) : null;
        AgvnGodotLight.setenv("AGVN_GODOT_APPDATA", intent.getStringExtra(EXTRA_APPDATA)); // read by the engine at its start
        AgvnGodotLight.setenv("AGVN_GODOT_EXECUTABLE", intent.getStringExtra(EXTRA_EXE));
        // "Toàn màn hình cho mọi game" (AgvnFullscreen, engine patch 0005); set either way, the process may be reused
        AgvnGodotLight.setenv("AGVN_GODOT_STRETCH", intent.getBooleanExtra(AgvnFullscreen.INTENT, false) ? "1" : "0");
        String log = intent.getStringExtra(EXTRA_LOG);
        if (log != null) {
            File file = new File(log);
            if (file.getParentFile() != null) file.getParentFile().mkdirs();
            file.delete(); // the log tells of this run only
        }
        super.onCreate(savedInstanceState);
        AgvnLightSession.begin(this, AgvnHtmlGame.RUNNER_GODOT, gameDir); // "Tự sửa lỗi" reads how it ends
        String name = intent.getStringExtra("shortcut_name");
        tools = AgvnLightTools.attach(this, AgvnGodotLight.layoutKind(intent), name, gameDir, new AgvnGodotHost(this));
        AgvnKeepAlive.startGodot(this, name, this instanceof AgvnGodot48Activity); // keeps running in the background
    }

    @Override
    public Set<GodotPlugin> getHostPlugins(Godot engine) {
        return Collections.singleton(new AgvnGodotFrames(engine, frames));
    }

    @Override
    public void onGodotMainLoopStarted() {
        drawing = true;
        AgvnLightSession.started(this);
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
        return true; // Godot would quit on Back (application/config/quit_on_go_back)
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        return tools != null ? tools.dispatchTouch(event, this::gameTouch) : gameTouch(event);
    }

    /** A touch the game gets, not one on an on-screen key: where it is, for the keys' mouse buttons. */
    private boolean gameTouch(MotionEvent event) {
        touchX = event.getX(event.getActionIndex());
        touchY = event.getY(event.getActionIndex());
        if (tools != null) {
            touchX = tools.zoom.x(touchX);
            touchY = tools.zoom.y(touchY);
            if (tools.upright != null) touchY -= tools.upright.top();
        }
        return super.dispatchTouchEvent(event);
    }

    /** Godot asks for the orientation of the game's project as it starts: "Xoay dọc" ({@link AgvnUpright}) goes before it. */
    @Override
    public void setRequestedOrientation(int wanted) {
        boolean upright = tools != null && tools.upright != null && tools.upright.on();
        super.setRequestedOrientation(upright ? AgvnUpright.ORIENTATION : wanted);
    }

    /** "Chạy bằng Windows": the shortcut remembers Wine and the game starts there; this process ends. */
    void switchToWindows() {
        Intent intent = AgvnHtmlGame.toWindows(this, EXTRA_COMMAND_LINE);
        if (intent != null) startActivity(intent);
        end();
    }

    /** The game quit (get_tree().quit()), or the engine stopped: before its first frame, the player is told why. */
    @Override
    public void onGodotForceQuit(Godot instance) {
        runOnUiThread(() -> {
            if (drawing || ending || isFinishing()) {
                end();
                return;
            }
            ending = true;
            AgvnGodotFailure.ask(this, gameDir, getIntent().getStringExtra(EXTRA_LOG),
                    AgvnHtmlGame.hasWindowsExe(this) ? this::switchToWindows : null, this::end);
        });
    }

    /** A game asking Godot to restart ends instead: the player starts it again from the library. */
    @Override
    public void onGodotRestartRequested(Godot instance) {
        runOnUiThread(this::end);
    }

    @Override
    public int onNewGodotInstanceRequested(String[] args) {
        Log.w(TAG, "Godot: a second instance is not started");
        return -1;
    }

    /** Godot's quit removes the whole task, the library's screens with it: this screen alone goes. */
    @Override
    public void finishAndRemoveTask() {
        finish();
    }

    /** No web page leaves the game (OS.shell_open): AGVN Player opens no links but agvn.io. */
    @Override
    public void startActivity(Intent intent, Bundle options) {
        if (AgvnGodotInput.isWebLink(intent)) {
            Log.i(TAG, "Godot: web page not opened: " + intent.getData());
            return;
        }
        super.startActivity(intent, options);
    }

    /** Ends this process: Godot cannot start twice in one process, and the app's screens live elsewhere. */
    private void end() {
        AgvnGodotLog.publish(this, gameDir);
        AgvnLightSession.ended(this); // a choice of the player or the game, never a crash
        Process.killProcess(Process.myPid());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (isFinishing()) end();
    }
}
