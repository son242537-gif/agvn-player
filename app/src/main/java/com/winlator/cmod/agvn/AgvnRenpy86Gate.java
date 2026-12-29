/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;

/**
 * Between the library and a game made with a later Ren'Py than the APK's ({@link AgvnRenpy86}): it finds which Ren'Py
 * the game runs on, asks for the part of 8.6 when it is not on the phone, unpacks it, and starts the game. When the
 * player says later, or the part does not come, the game starts as in an app without it: on 8.5.3 when that can read
 * it, else on Windows; its entry in the library remembers that, or the "later". In the app's own process, before any
 * Ren'Py is up: a screen of SDL's could not wait. Declared only in a build with the part
 * (app/src/renpy86/AndroidManifest.xml).
 */
public final class AgvnRenpy86Gate extends Activity {
    /** The screen of Ren'Py 8.6, by name: a build without the part does not have it. */
    static final String SCREEN = "com.winlator.cmod.agvn.AgvnRenpy86Activity";
    private TextView text;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base)); // AGVN: the app's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        text = new TextView(this);
        text.setTextColor(Color.parseColor("#E6E6EA"));
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        text.setGravity(Gravity.CENTER);
        text.setBackgroundColor(Color.BLACK);
        say(R.string.agvn_renpy_starting);
        setContentView(text);
        String dir = getIntent().getStringExtra(AgvnRenpyActivity.EXTRA_GAME_DIR);
        new Thread(() -> open(new File(dir != null ? dir : "")), "agvn-renpy86").start();
    }

    /** As the screens of the engines say it: the game's name, then what goes on. */
    private void say(int what) {
        String name = getIntent().getStringExtra("shortcut_name");
        text.setText((name != null ? name + "\n\n" : "") + getString(what));
    }

    private void open(File gameDir) {
        Intent next = next(gameDir);
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return; // the player went back meanwhile
            if (next != null) startActivity(next);
            finish();
        });
    }

    /** Off the main thread: what the game starts on; null for back to the library. */
    private Intent next(File gameDir) {
        File publicDir = AgvnRenpyGame.publicDir(new File(SettingsFragment.DEFAULT_WINLATOR_PATH), gameDir);
        boolean wanted = AgvnRenpy86.wanted(gameDir, publicDir), graphics = wanted && AgvnRenpy86.hasGraphics(this);
        if (graphics && ready(gameDir)) return new Intent().setClassName(this, SCREEN).putExtras(getIntent());
        if (isFinishing() || isDestroyed()) return null; // the player went back: nothing is changed
        if (!AgvnRenpyNewer.needsWindows(gameDir, AgvnRenpyNewer.NEWEST)) { // its box says why, when it cannot read it
            return new Intent(this, AgvnRenpyActivity.class).putExtras(getIntent());
        }
        toast(graphics ? R.string.agvn_nc_renpy_part_later : R.string.agvn_nc_renpy_newer);
        AgvnLightSession.clear(this); // of the light game before: toWindows would take its error for this game's
        return AgvnHtmlGame.toWindows(this, AgvnRenpyActivity.EXTRA_GAME_DIR);
    }

    private boolean ready(File gameDir) {
        if (!AgvnRenpy86.unpacked(this)) {
            String answer = AgvnRenpy86.answer(gameDir, AgvnUpdater.installedCode(this));
            Shortcut s = answer != null ? AgvnRenpyVolume.shortcutOf(this, getIntent()) : null;
            if (s != null && answer.equals(s.getExtra(AgvnRenpy86.EXTRA_LATER))) return false; // "Để sau" before
            Runnable later = () -> later(answer);
            if (!AgvnPartDialog.await(this, AgvnParts.RENPY86, AgvnRenpy86.UNPACKED_BYTES, later)) return false;
            runOnUiThread(() -> say(R.string.agvn_renpy_first_start));
        }
        try {
            AgvnRenpy86.prepare(this);
            return true;
        } catch (IOException e) {
            Log.e("AGVN", "Ren'Py 8.6 could not be unpacked", e);
            toast(R.string.agvn_renpy_unpack_failed);
            return false;
        }
    }

    /** "Để sau" of a game that runs on 8.5.3 too: its entry keeps the {@code answer}, null for another game. */
    private void later(String answer) {
        Shortcut s = answer != null ? AgvnRenpyVolume.shortcutOf(this, getIntent()) : null;
        if (s == null) return;
        s.putExtra(AgvnRenpy86.EXTRA_LATER, answer);
        s.saveData();
    }

    private void toast(int what) {
        runOnUiThread(() -> Toast.makeText(this, what, Toast.LENGTH_LONG).show());
    }
}
