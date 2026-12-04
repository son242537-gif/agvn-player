/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import org.tvp.kirikiri2.KR2Activity;

import java.io.File;
import java.util.Locale;
import java.util.Map;

/**
 * Plays a KiriKiri visual novel on "Chạy nhẹ" ({@link AgvnKrkr2Game}) with AGVN's build of the Kirikiroid2 engine
 * (libkrkr2yuri.so, scripts/agvn/kirikiri), in its own process (":krkr2"): the engine ends by ending its process, and
 * a crash there never takes the app down. The engine's Java side is {@link KR2Activity} (app/src/krkr2); this class
 * tells it which game to start, and tells the app how the run went ({@link AgvnLightSession}).
 * <p>First version (docs/agvn/kirikiri.md): the game is played by touch as the engine has it, with the engine's own
 * menu; the "Chạy nhẹ" bar and on-screen keys are not attached yet.
 */
public class AgvnKrkr2Activity extends KR2Activity {
    private static final String TAG = "AGVN";
    public static final String EXTRA_GAME_DIR = "agvn_krkr2_game_dir";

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
        File gameDir = dir != null && !dir.isEmpty() ? new File(dir) : null;
        File startup = AgvnKrkr2Game.startup(gameDir);
        // the engine asks for this as it starts; with none it shows its own file browser
        sStartupPath = startup != null ? startup.getPath() : "";
        // its own menus in the app's language, where the engine has the texts (assets/agvn/krkr2/locale)
        sLocaleName = AgvnKrkr2Game.localeName(AgvnLanguage.locale(AgvnLanguage.picked(this), Locale.getDefault()));
        Log.i(TAG, "KiriKiri engine starts " + (startup != null ? startup.getPath() : "with no game"));
        super.onCreate(savedInstanceState);
        AgvnLightSession.begin(this, AgvnHtmlGame.RUNNER_KRKR2, gameDir); // "Tự sửa lỗi" reads how it ends
        AgvnLightSession.started(this);
        AgvnKeepAlive.startKrkr2(this, getIntent().getStringExtra("shortcut_name")); // keeps running in the background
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
