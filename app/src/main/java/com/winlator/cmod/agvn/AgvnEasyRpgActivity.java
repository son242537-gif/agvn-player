/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Intent;
import android.os.Bundle;
import android.os.Process;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.agvn.sdl.SDLActivity;
import com.winlator.cmod.core.FileUtils;

import java.io.File;

/**
 * Plays an RPG Maker 2000/2003 game on "Chạy nhẹ" ({@link AgvnEasyRpgGame}) with EasyRPG Player (libeasyrpg.so, built
 * by scripts/agvn/easyrpg), in its own process (":easyrpg"): SDL cannot start twice in one process, and a crash there
 * never takes the app down. The "Chạy nhẹ" toolkit ({@link AgvnLightTools}) gives the RPG keys of the Windows layout,
 * the ⌨ ✎ 👁 ☰ bar, the menu on Back and the HUD. A game that stops on an error says why and offers "Chạy bằng
 * Windows".
 */
public class AgvnEasyRpgActivity extends SDLActivity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.winlator.cmod.agvn.AgvnLanguage.wrap(base)); // AGVN: the app's language
    }

    private static final String TAG = "AGVN";
    public static final String EXTRA_GAME_DIR = "agvn_easyrpg_game_dir";
    /** {@link AgvnEasyRpgGame#battlesAsBefore}. */
    static final String EXTRA_OLD_BATTLES = "agvn_easyrpg_old_battles";
    private File gameDir, errorFile;
    private String[] args;
    private AgvnLightTools tools;
    private boolean failed;

    /** The frames EasyRPG Player drew in the last second (platform/android/agvn.cpp). */
    private static native int nativeFps();

    /** {@link #nativeFps}, or -1 when the library has none. */
    static int fps() {
        try {
            return nativeFps();
        } catch (UnsatisfiedLinkError e) {
            return -1;
        }
    }

    @Override
    protected String[] getLibraries() {
        return new String[]{"easyrpg"};
    }

    @Override
    protected String[] getArguments() {
        return args != null ? args : new String[0];
    }

    /**
     * Called by EasyRPG Player (filefinder_rtp.cpp), which looks for the RTP in this folder's "2000" or "2003":
     * AGVN-Player/RTP, where the RTPs of the other RPG Makers are too.
     */
    @SuppressWarnings("unused")
    public String getRtpPath() {
        return new File(SettingsFragment.DEFAULT_WINLATOR_PATH, AgvnRgssConfig.RTP_FOLDER).getPath();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        String dir = getIntent().getStringExtra(EXTRA_GAME_DIR);
        File runDir = new File(getFilesDir(), AgvnEasyRpgFiles.RUN_DIR);
        errorFile = new File(runDir, "error.txt");
        errorFile.delete();
        if (dir != null && AgvnEasyRpgGame.canRun(new File(dir))) {
            gameDir = new File(dir);
            boolean stretch = getIntent().getBooleanExtra(AgvnFullscreen.INTENT, false);
            args = AgvnEasyRpgFiles.prepare(this, gameDir, runDir, stretch);
        }
        super.onCreate(savedInstanceState);
        if (mBrokenLibraries) return; // SDL shows its own error
        if (args == null) {
            end();
            return;
        }
        nativeSetenv("AGVN_EASYRPG_ERROR_FILE", errorFile.getPath()); // a fatal error comes back through finish()
        if (getIntent().getBooleanExtra(EXTRA_OLD_BATTLES, false)) nativeSetenv("AGVN_EASYRPG_ATB_ACTIVE", "1");
        AgvnLightSession.begin(this, AgvnHtmlGame.RUNNER_EASYRPG, gameDir); // "Tự sửa lỗi" reads how it ends
        String name = getIntent().getStringExtra("shortcut_name");
        tools = AgvnLightTools.attach(this, AgvnLayouts.RPG, name, gameDir, new AgvnEasyRpgHost(this));
        AgvnLightSession.started(this);
        AgvnKeepAlive.startEasyRpg(this, name); // keeps running in the background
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

    /**
     * Keeps the orientation the manifest sets, or "Xoay dọc" ({@link AgvnUpright}), as Ren'Py's screen does. SDL asks for
     * any as the game's window opens: held upright the phone turned the game, with the wide screen's keys tiny over it.
     */
    @Override
    public void setOrientationBis(int w, int h, boolean resizable, String hint) {
    }

    /** "Chạy bằng Windows": the shortcut remembers Wine and the game starts there; this process ends. */
    void switchToWindows() {
        Intent intent = AgvnHtmlGame.toWindows(this, EXTRA_GAME_DIR);
        if (intent != null) startActivity(intent);
        end();
    }

    /** EasyRPG Player ended: a normal quit closes; a game that stopped on an error (error.txt) says why first. */
    @Override
    public void finish() {
        String error = errorFile != null && errorFile.isFile() ? FileUtils.readString(errorFile) : null;
        if (failed || error == null || error.isEmpty()) {
            super.finish();
            return;
        }
        failed = true;
        Log.w(TAG, "EasyRPG Player stopped on an error: " + error);
        AgvnLightSession.shown(this, error); // this dialog offers the fixes; the library does not ask again
        AgvnEasyRpgFiles.saveLog(getIntent().getStringExtra("shortcut_name"), error, gameDir);
        boolean windows = AgvnHtmlGame.hasWindowsExe(this);
        runOnUiThread(() -> AgvnRgssFailure.ask(this, error, null, gameDir, windows, this::switchToWindows, this::end));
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
