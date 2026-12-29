/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * Between the library and an NScripter game: asks for the engine when it is not on the phone, then starts the game. In
 * the app's own process: a screen of SDL's could not wait ({@link AgvnOnsActivity}).
 */
public final class AgvnOnsGate extends Activity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base)); // AGVN: the app's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AgvnOnsGame.ENGINE.unpacked(this)) {
            AgvnOnsGame.ENGINE.bring(this); // comes back here once it is there
            return;
        }
        startActivity(new Intent(this, AgvnOnsActivity.class).putExtras(getIntent()));
        finish();
    }
}
