/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;

/**
 * Asks whether another app may open games of the library, once for each app, and opens the game on a yes
 * ({@link AgvnOutsideStart} brings it here, with the start of the game). A no is not kept: a tap by mistake would close
 * the player's front end out for good.
 */
public final class AgvnAskStartActivity extends AppCompatActivity {
    /** The package that wants to open the game; none when Android does not name it. */
    static final String EXTRA_FROM = "agvn_outside_from";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base)); // the app's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent start = getIntent();
        String from = start.getStringExtra(EXTRA_FROM), game = start.getStringExtra("shortcut_name");
        new AlertDialog.Builder(this)
                .setTitle(R.string.agvn_nc_outside_title)
                .setMessage(getString(R.string.agvn_nc_outside_question, AgvnOutsideStart.label(this, from), game))
                .setPositiveButton(R.string.agvn_nc_outside_allow, (d, w) -> {
                    AgvnOutsideStart.allow(this, from);
                    startActivity(new Intent(this, XServerDisplayActivity.class).putExtras(start));
                })
                .setNegativeButton(R.string.no, null)
                .setOnDismissListener(d -> finish())
                .show();
    }
}
