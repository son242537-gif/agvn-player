/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * Between the library and a game of Godot 4.8: asks for that engine when it is not on the phone, then starts the game. In
 * the app's own process: the game's looks for the engine as it starts ({@link AgvnGodotEngine}).
 */
public final class AgvnGodotGate extends Activity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base)); // AGVN: the app's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AgvnGodotEngine.ENGINE.unpacked(this)) {
            AgvnGodotEngine.ENGINE.bring(this); // comes back here once it is there
            return;
        }
        startActivity(new Intent(this, AgvnGodot48Activity.class).putExtras(getIntent()));
        finish();
    }
}
