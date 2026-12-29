/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Intent;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

import com.winlator.cmod.R;
import com.winlator.cmod.agvn.sdl.SDLActivity;
import com.winlator.cmod.agvn.sdl.SDLSurface;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.function.Consumer;

/**
 * Plays an RPG Maker XP/VX/VX Ace game on "Chạy nhẹ" ({@link AgvnRgssGame}) with mkxp-z (libmkxp-z.so, built by
 * scripts/agvn/mkxp-z), in its own process (":rgss"): SDL cannot start twice in one process, and a crash there never
 * takes the app down. The "Chạy nhẹ" toolkit ({@link AgvnLightTools}) gives the RPG keys of the Windows layout, the
 * ⌨ ✎ 👁 ☰ bar, the menu on Back and the HUD. A game that stops on an error says why and offers "Chạy bằng Windows".
 */
public class AgvnRgssActivity extends SDLActivity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.winlator.cmod.agvn.AgvnLanguage.wrap(base)); // AGVN: the app's language
    }

    private static final String TAG = "AGVN";
    public static final String EXTRA_GAME_DIR = "agvn_rgss_game_dir";
    public static final String EXTRA_DRIVE_C = "agvn_rgss_drive_c";
    /** True when the game's own settings ask mkxp-z to skip frames it is behind on (AgvnRgssFiles.EXTRA_FRAME_SKIP). */
    public static final String EXTRA_FRAME_SKIP = "agvn_rgss_frameskip";
    /** True when the game runs on the Ruby its engine had, not mkxp-z's 3.1 ({@link AgvnRgssRuby}). */
    public static final String EXTRA_OLD_RUBY = "agvn_rgss_old_ruby";

    private AgvnRgssConfig config;
    private boolean oldRuby;
    private long startedAt;
    private File errorFile;
    /** "<frames per second> <the game's frame rate>", written by agvn_fps.rb every 2 s. */
    private File fpsFile;
    /** There while "Tua nhanh" is on, as many bytes long as the speed: agvn_fast.rb looks at it. */
    private File fastFile;
    /** The way to enlarge the picture that was picked since the game started: agvn_scaling.rb looks at it. */
    private File scalingFile;
    private AgvnLightTools tools;
    private boolean failed;

    /** libmkxp-z.so; for a game on the old Ruby, the library built with it. Called by SDL once config is read. */
    @Override
    protected String[] getLibraries() {
        return new String[]{oldRuby && config != null ? AgvnRgssRuby.library(config.rgss) : "mkxp-z"};
    }

    /** The game's picture, where a finger is the mouse. */
    @Override
    protected SDLSurface createSDLSurface(android.content.Context context) {
        return new AgvnRgssSurface(context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        String dir = getIntent().getStringExtra(EXTRA_GAME_DIR);
        String driveC = getIntent().getStringExtra(EXTRA_DRIVE_C);
        File runDir = new File(getFilesDir(), AgvnRgssFiles.RUN_DIR);
        errorFile = new File(runDir, "error.txt");
        errorFile.delete();
        fpsFile = new File(runDir, "fps.txt");
        fpsFile.delete();
        fastFile = new File(runDir, "fast");
        fastFile.delete();
        scalingFile = new File(runDir, "scaling");
        scalingFile.delete();
        oldRuby = getIntent().getBooleanExtra(EXTRA_OLD_RUBY, false);
        if (dir != null) config = AgvnRgssFiles.prepare(this, new File(dir), driveC != null ? new File(driveC) : null, runDir,
                getIntent().getBooleanExtra(EXTRA_FRAME_SKIP, false),
                getIntent().getBooleanExtra(AgvnFullscreen.INTENT, false), oldRuby);
        startedAt = SystemClock.elapsedRealtime();
        super.onCreate(savedInstanceState);
        if (mBrokenLibraries) return; // SDL shows its own error
        if (config == null) {
            end();
            return;
        }
        nativeSetenv("SRCDIR", runDir.getPath()); // mkxp-z reads mkxp.json there, then switches into the game folder
        nativeSetenv("AGVN_MKXPZ_ERROR_FILE", errorFile.getPath());
        nativeSetenv("AGVN_RGSS_FPS_FILE", fpsFile.getPath());
        nativeSetenv("AGVN_RGSS_FAST_FILE", fastFile.getPath()); // agvn_fast.rb
        nativeSetenv(AgvnRgssScaling.ENV, scalingFile.getPath()); // agvn_scaling.rb
        nativeSetenv("AGVN_RGSS_FILES_LOG", config.filesLog.getPath()); // agvn_files.rb
        if (driveC != null) nativeSetenv("AGVN_RGSS_DRIVE_C", driveC); // agvn_env.rb
        AgvnLightSession.begin(this, AgvnHtmlGame.RUNNER_RGSS, config.gameDir); // "Tự sửa lỗi" reads how it ends
        tools = AgvnLightTools.attach(this, AgvnLayouts.RPG, getIntent().getStringExtra("shortcut_name"), config.gameDir, new Host());
        AgvnLightSession.started(this);
        AgvnKeepAlive.startRgss(this, getIntent().getStringExtra("shortcut_name")); // keeps running in the background
        if (oldRuby && AgvnRgssRuby.TRY.equals(AgvnRgssRuby.state(this))) {
            // on trial: kept once it has run the game further than Ruby 3.1 got before its error
            long left = AgvnRgssRuby.base(this) + AgvnRgssRuby.FURTHER - AgvnRgssRuby.ran(this);
            mLayout.postDelayed(() -> AgvnRgssRuby.set(this, AgvnRgssRuby.OLD), Math.max(0, left) * 1000);
        }
    }

    private long ranSeconds() {
        return (SystemClock.elapsedRealtime() - startedAt) / 1000;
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

    /** mkxp-z's own box, in English and with only an OK: an error it has written down is told by {@link #finish}. */
    @Override
    public int messageboxShowMessageBox(int flags, String title, String message, int[] buttonFlags, int[] buttonIds,
            String[] buttonTexts, int[] colors) {
        if (errorFile != null && errorFile.isFile()) return -1;
        return super.messageboxShowMessageBox(flags, title, message, buttonFlags, buttonIds, buttonTexts, colors);
    }

    /** What the toolkit asks of mkxp-z: keys through SDL, RGSS's B button for the menu, SDL's keyboard. */
    private final class Host implements AgvnLightTools.Host {
        @Override
        public void binding(String binding, boolean down) {
            int key = AgvnLightActions.of(binding); // OK is Enter already (AgvnLightActions.defaultBinding)
            if (key <= 0) return;
            if (down) onNativeKeyDown(key);
            else onNativeKeyUp(key);
        }

        @Override
        public void openGameMenu() {
            onNativeKeyDown(KeyEvent.KEYCODE_X); // RGSS's B button: opens the menu, or cancels
            mLayout.postDelayed(() -> onNativeKeyUp(KeyEvent.KEYCODE_X), 100); // held for a few frames, so RGSS sees it
        }

        @Override
        public int settingsLabel() {
            return R.string.agvn_nc_scaling_title;
        }

        @Override
        public void openSettings() {
            AgvnRgssScaling.choose(AgvnRgssActivity.this, tools.prefs, tools.game, scalingFile);
        }

        @Override
        public void showKeyboard() {
            showTextInput(0, 0, 1, 1); // typed letters reach the game as keys, and as text for scripts that ask for it
        }

        @Override
        public void quit() {
            nativeSendQuit(); // as when a PC window is closed
        }

        @Override
        public boolean canTurn() {
            return true;
        }

        /** RPG Maker's 4:3; a game's own wider picture has all of the width in it too. */
        @Override
        public void askPicture(Consumer<Float> told) {
            told.accept(4 / 3f);
        }

        @Override
        public boolean canFastForward() {
            return true;
        }

        @Override
        public void fastForward(int speed) {
            if (speed <= 1) fastFile.delete();
            else if (!FileUtils.write(fastFile, new byte[speed])) Log.w("AGVN", "no flag file for Tua nhanh");
        }

        @Override
        public Runnable windows() {
            return AgvnHtmlGame.hasWindowsExe(AgvnRgssActivity.this) ? AgvnRgssActivity.this::switchToWindows : null;
        }

        @Override
        public int fps() {
            return Math.round(fpsReading(0));
        }

        @Override
        public String runner() {
            return AgvnHtmlGame.RUNNER_RGSS;
        }

        @Override
        public int targetFps() {
            return Math.round(fpsReading(1)); // XP 40, VX and VX Ace 60, or what the game set
        }

        @Override
        public long gameMb() {
            return AgvnMemoryProbe.processMb();
        }
    }

    /** "Chạy bằng Windows": the shortcut remembers Wine and the game starts there; this process ends. */
    private void switchToWindows() {
        Intent intent = AgvnHtmlGame.toWindows(this, EXTRA_GAME_DIR);
        if (intent != null) startActivity(intent);
        end();
    }

    /** "Thử Ruby đời cũ", after {@code ran} seconds on Ruby 3.1: the game starts again, on trial with its own Ruby. */
    private void tryOldRuby(long ran) {
        Intent intent = AgvnRgssRuby.take(this, ran, EXTRA_GAME_DIR, EXTRA_DRIVE_C, EXTRA_FRAME_SKIP, EXTRA_OLD_RUBY);
        if (intent != null) startActivity(intent);
        end();
    }

    /**
     * mkxp-z ended: a normal quit closes; a game that stopped on an error (mkxp-z wrote error.txt) says why first. A
     * script error on Ruby 3.1 offers the old Ruby once; an error on the old Ruby keeps it only if it got the game
     * further ({@link AgvnRgssRuby#onError}).
     */
    @Override
    public void finish() {
        String error = errorFile != null && errorFile.isFile() ? FileUtils.readString(errorFile) : null;
        if (failed || error == null || error.isEmpty()) {
            super.finish();
            return;
        }
        failed = true;
        Log.w(TAG, "mkxp-z stopped on an error: " + error);
        AgvnLightSession.shown(this, error); // this dialog offers the fixes; the library does not ask again
        AgvnRgssFailure.saveLog(getIntent().getStringExtra("shortcut_name"), error, config);
        boolean windows = AgvnHtmlGame.hasWindowsExe(this);
        long ran = ranSeconds();
        AgvnRgssRuby.OnError ruby = AgvnRgssRuby.onError(AgvnRgssRuby.state(this), oldRuby,
                AgvnRgssFailure.scriptError(error, config), config != null && AgvnRgssRuby.available(this, config.rgss),
                oldRuby ? AgvnRgssRuby.ran(this) + ran : ran, AgvnRgssRuby.base(this));
        if (ruby == AgvnRgssRuby.OnError.KEEP) AgvnRgssRuby.set(this, AgvnRgssRuby.OLD);
        if (ruby == AgvnRgssRuby.OnError.GIVE_UP) AgvnRgssRuby.set(this, AgvnRgssRuby.NO);
        Runnable tryOld = ruby == AgvnRgssRuby.OnError.OFFER ? () -> tryOldRuby(ran) : null;
        File gameDir = config != null ? config.gameDir : null;
        runOnUiThread(() -> AgvnRgssFailure.ask(this, error, config, gameDir, windows, this::switchToWindows, this::end,
                tryOld, ruby == AgvnRgssRuby.OnError.GIVE_UP));
    }

    /** Field {@code index} of agvn_fps.rb's file ("57.9 60"), -1 when there is none yet. */
    private float fpsReading(int index) {
        String text = fpsFile != null && fpsFile.isFile() ? FileUtils.readString(fpsFile) : null;
        String[] parts = text != null ? text.trim().split("\\s+") : new String[0];
        try {
            return parts.length > index ? Float.parseFloat(parts[index]) : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Ends this process: SDL cannot start twice in one process, and the app's screens live elsewhere. */
    private void end() {
        if (oldRuby) AgvnRgssRuby.addRan(this, ranSeconds()); // counts for a trial; a crash never gets here
        AgvnLightSession.ended(this); // a choice of the player or the game, never a crash
        Process.killProcess(Process.myPid());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isFinishing()) end();
    }
}
