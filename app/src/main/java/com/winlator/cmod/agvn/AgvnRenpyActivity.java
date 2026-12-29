/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Looper;
import android.os.Process;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;

import org.renpy.android.PythonSDLActivity;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;

/**
 * Plays a Ren'Py 8 game, or a Ren'Py 6/7 one on trial ({@link AgvnRenpyPy2}), on "Chạy nhẹ" ({@link AgvnRenpyGame})
 * with Ren'Py 8.5.3 for Android, in its own process
 * (":renpy"): Ren'Py ends that process when the game quits, and a crash there never takes the app down. Once its first
 * screen is up, the "Chạy nhẹ" toolkit ({@link AgvnLightTools}) gives the visual novel keys of the Windows layout, the
 * ⌨ ✎ 👁 ☰ bar, the menu on Back (the game's menu, quit, "Chạy bằng Windows"...) and the HUD.
 */
public class AgvnRenpyActivity extends PythonSDLActivity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.winlator.cmod.agvn.AgvnLanguage.wrap(base)); // AGVN: the app's language
    }

    private static final String TAG = "AGVN";
    public static final String EXTRA_GAME_DIR = "agvn_renpy_game_dir";

    private File gameDir;
    /** Ren'Py's log.txt and traceback.txt (ANDROID_PUBLIC); also its saves when game/saves cannot be written. */
    private File publicDir;
    private File quitFile;
    private TextView splash;
    AgvnLightTools tools;
    /** "Chữ và giọng đọc", once opened from the menu. */
    private AgvnReadingPanel reading;
    /** True once Ren'Py shows its first screen; before that Back just leaves (a dialog then would stop Ren'Py). */
    private volatile boolean started;
    private volatile boolean failed;
    /** When this run began: a traceback.txt older than this is a run before's. */
    private long startMs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        startMs = System.currentTimeMillis();
        String dir = getIntent().getStringExtra(EXTRA_GAME_DIR);
        gameDir = dir != null ? new File(dir) : null;
        publicDir = AgvnRenpyGame.publicDir(new File(SettingsFragment.DEFAULT_WINLATOR_PATH), gameDir);
        quitFile = new File(getCacheDir(), "agvn-renpy-quit");
        super.onCreate(savedInstanceState);
        if (mBrokenLibraries) return; // SDL shows its own error, then finish() offers Windows
        if (gameDir == null) {
            end();
            return;
        }
        AgvnLightSession.begin(this, AgvnHtmlGame.RUNNER_RENPY, gameDir); // "Tự sửa lỗi" reads how it ends
        AgvnRefreshCap.apply(this); // 60 Hz: Ren'Py draws every refresh
        keepAlive(getIntent().getStringExtra("shortcut_name")); // the game keeps running in the background
        showSplash();
    }

    /** The Ren'Py this screen runs: 8 here, 7 in {@link AgvnRenpy7Activity}. */
    protected int engine() {
        return 8;
    }

    /** The foreground service of this screen's process. */
    protected void keepAlive(String game) {
        AgvnKeepAlive.startRenpy(this, game);
    }

    private void showSplash() {
        String name = getIntent().getStringExtra("shortcut_name");
        String text = name != null ? name + "\n\n" : "";
        boolean first = AgvnRenpyFiles.needsUnpack(this, engine());
        text += getString(first ? R.string.agvn_renpy_first_start : R.string.agvn_renpy_starting);
        splash = new TextView(this);
        splash.setText(text);
        splash.setTextColor(Color.parseColor("#E6E6EA"));
        splash.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        splash.setGravity(Gravity.CENTER);
        splash.setBackgroundColor(Color.BLACK);
        mLayout.addView(splash, new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** On the SDL thread, before Python: the engine files, the saves folder and the environment. */
    /** True for a Ren'Py 6 or 7 game: what it saves on "Chạy nhẹ" its Windows version cannot read. */
    boolean keepsOwnSaves() {
        return AgvnRenpyPy2.canTry(gameDir);
    }

    @Override
    protected void prepare() {
        File engine;
        try {
            engine = AgvnRenpyFiles.prepare(this, engine());
        } catch (IOException e) {
            Log.e(TAG, "Ren'Py engine could not be unpacked", e);
            runOnUiThread(() -> Toast.makeText(this, R.string.agvn_renpy_unpack_failed, Toast.LENGTH_LONG).show());
            try {
                Thread.sleep(3500);
            } catch (InterruptedException ignored) {
                // closing anyway
            }
            end(); // without the engine, Python cannot start
            return;
        }
        File game = new File(gameDir, "game");
        File saves = new File(game, "saves");
        // Ren'Py 7 on trial on Ren'Py 8: its own saves (AgvnRenpyPy2). On Ren'Py 7 itself too, in a folder of its own
        // (AgvnRenpy7.home): the game's Windows version cannot read what Ren'Py 7.8.7 saves
        boolean py2 = engine() == 8 && AgvnRenpyPy2.canTry(gameDir);
        File home7 = engine() == 7 ? AgvnRenpy7.home(publicDir) : null;
        boolean own = py2 || home7 != null;
        if (!own && game.isDirectory() && !saves.isDirectory() && !saves.mkdirs()) Log.w(TAG, "cannot create " + saves);
        if (!publicDir.isDirectory() && !publicDir.mkdirs()) Log.w(TAG, "cannot create " + publicDir);
        int copied = own ? AgvnRenpyPy2.prepareSaves(gameDir, home7 != null ? home7 : publicDir) : 0;
        if (home7 != null && copied < 0) home7 = null; // its folder could not be made: the game's own, as before
        quitFile.delete();
        Map<String, String> env = AgvnRenpyGame.environment(engine, gameDir, publicDir, getApplicationInfo().sourceDir,
                quitFile, py2, home7);
        if (home7 != null) Log.i(TAG, "Ren'Py 7 saves in " + home7 + " (" + copied + " copied from the game's)");
        if (py2) env.put("AGVN_RENPY_PY2_SAVES", String.valueOf(copied));
        for (Map.Entry<String, String> e : env.entrySet()) nativeSetEnv(e.getKey(), e.getValue());
        // "Toàn màn hình cho mọi game" (AgvnFullscreen): main.py stretches the game over the whole screen
        // "Đặt lại âm lượng của game" (AgvnRenpyVolume): main.py puts every sound level back to full, this start
        nativeSetEnv(AgvnRenpyVolume.ENV, getIntent().getBooleanExtra(AgvnRenpyVolume.INTENT, false) ? "1" : "0");
        nativeSetEnv("AGVN_RENPY_STRETCH", getIntent().getBooleanExtra(AgvnFullscreen.INTENT, false) ? "1" : "0");
        nativeSetEnv("AGVN_RENPY_LIVE2D_MISSING", screenText(R.string.agvn_ui_agvn2_renpy_live2d_missing)); // main.py
        // "Chữ và giọng đọc", and the language of a game that runs for the first time (agvn_reading.py)
        readingFile().delete(); // asked for the game before, which closed first
        AgvnRenpyKeys.forget(readingFile());
        nativeSetEnv("AGVN_RENPY_READING", readingFile().getPath());
        nativeSetEnv("AGVN_RENPY_LANGUAGE", AgvnLanguage.textLanguage(this));
        AgvnRenpyVoice.screen = this;
        Log.i(TAG, "Ren'Py game " + gameDir + ", logs in " + publicDir);
    }

    /** {@code res} for Ren'Py's error screen, whose font (DejaVu Sans) has no Thai or Chinese letters: English there. */
    private String screenText(int res) {
        String lang = AgvnLanguage.textLanguage(this);
        if (!lang.equals("th") && !lang.equals("zh")) return getString(res);
        Configuration english = new Configuration(getResources().getConfiguration());
        english.setLocale(Locale.ENGLISH);
        return createConfigurationContext(english).getString(res);
    }

    File readingFile() {
        return new File(getCacheDir(), "agvn-renpy-reading" + engine());
    }

    /** "Chữ và giọng đọc", from the menu ({@link AgvnRenpyHost}). */
    void openReading() {
        if (reading == null || reading.isClosed()) reading = new AgvnReadingPanel(this, readingFile());
    }

    @Override
    protected void onPresplashHidden() {
        started = true;
        AgvnLightSession.started(this);
        if (splash != null) {
            mLayout.removeView(splash);
            splash = null;
        }
        if (tools == null) {
            tools = AgvnLightTools.attach(this, AgvnLayouts.VN, getIntent().getStringExtra("shortcut_name"), gameDir, new AgvnRenpyHost(this));
        }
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

    /** SDL stops the game in onStop, not in onPause: in "Cửa sổ nổi" it plays on. */
    @Override
    public void onPictureInPictureModeChanged(boolean in, Configuration now) {
        super.onPictureInPictureModeChanged(in, now);
        AgvnSmallWindow.changed(this, in);
    }

    @Override
    protected void onWebPageRefused() {
        Toast.makeText(this, R.string.agvn_renpy_no_web, Toast.LENGTH_SHORT).show();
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
        if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) {
            if (reading != null && !reading.isClosed()) reading.close();
            else if (tools != null) tools.onBack();
            else end(); // before the first screen a menu would stop Ren'Py
        }
        return true;
    }

    /** As when a PC window is closed: the game asks, saves its persistent data, then quits (main.py watches the file). */
    void askRenpyToQuit() {
        try {
            if (!quitFile.createNewFile()) Log.i(TAG, "quit already asked");
        } catch (IOException e) {
            Log.w(TAG, "quit request failed", e);
            end();
        }
    }

    /** "Chạy bằng Windows": the shortcut remembers Wine and the game starts there; this process ends. */
    void switchToWindows() {
        Intent intent = AgvnHtmlGame.toWindows(this, EXTRA_GAME_DIR);
        if (intent != null) {
            AgvnLightSession.ended(this); // before it starts there: AgvnSmallWindow.busy
            startActivity(intent);
        }
        end();
    }

    /**
     * Ren'Py stopped before its first screen (an error in the game's scripts, or a game this Ren'Py cannot run): say so
     * and offer Windows, instead of a silent return to the library. A normal quit comes after the first screen.
     */
    @Override
    public void finish() {
        if (started || failed) {
            super.finish();
            return;
        }
        failed = true;
        String error = AgvnRenpyGame.errorSince(publicDir, startMs); // "ModuleNotFoundError: No module named 'saga'"
        // the dialog offers the fixes: nothing for the doctor to ask again
        AgvnLightSession.shown(this, error != null ? error : "Ren'Py stopped before its first screen");
        Runnable windows = AgvnHtmlGame.hasWindowsExe(this) ? this::switchToWindows : null;
        int[] own = engine() == AgvnRenpy86.ENGINE ? AgvnRenpy86.NEWEST : AgvnRenpyNewer.NEWEST; // the Ren'Py that stopped
        AgvnLightFailure.Reason why = AgvnRenpyNewer.tooNew(gameDir, own) ? AgvnLightFailure.Reason.NEWER // no Windows copy here
                : AgvnLightFailure.reason(error);
        runOnUiThread(() -> AgvnLightFailure.ask(this, why, error != null ? error : "", gameDir, windows, this::end));
    }

    /**
     * Ren'Py's last call, on its own thread, with System.exit(0) right after it (renpy/bootstrap.py). Before the first
     * screen, finish() has just put up its dialog, which the exit took away unseen: Summer Time Saga stopped on an
     * error in its scripts and went back to the library three times without a word, the doctor silent too as the
     * session said the dialog was shown (Xiaomi 23078PND5G, 0.1.109, 26/11/2026). That thread now waits here, and the
     * dialog's buttons end the process.
     */
    @Override
    public void finishAndRemoveTask() {
        super.finishAndRemoveTask();
        if (!failed || Looper.myLooper() == Looper.getMainLooper()) return;
        while (true) {
            try {
                Thread.sleep(60_000);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    /** Ends this process: SDL and Python cannot start twice in one process, and the app's screens live elsewhere. */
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
