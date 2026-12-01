/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.winlator.cmod.R;

/**
 * "Tải game bằng AGVN Player" in the phone's share sheet: the player opens a game's Pixeldrain link in the browser
 * (agvn.io lists it), shares the page, and picks the app. This screen shows nothing of its own: it finds the link in
 * the shared text and hands it to the library, which asks before anything is downloaded
 * ({@link AgvnGameDownload#onResume}). It says why when it cannot: the text holds no link the app can download, or a
 * game is open. Uses no network itself.
 */
public final class AgvnGameLinkActivity extends AppCompatActivity {
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base)); // the app's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) { // its dialog is gone with the old screen
            finish();
            return;
        }
        String text = shared(getIntent());
        AgvnGameLink link = AgvnGameLink.find(text);
        if (link == null) {
            say(getString(AgvnGameLinkDialog.none(text)));
        } else if (AgvnOpenArchiveActivity.busy(this)) {
            say(getString(R.string.agvn_link_busy));
        } else {
            AgvnGameDownload.hand(link);
            AgvnOpenArchiveActivity.openApp(this);
            finish();
        }
    }

    /** The text of "share": the address, often after the page's title. */
    private static String shared(Intent intent) {
        try {
            CharSequence text = intent != null ? intent.getCharSequenceExtra(Intent.EXTRA_TEXT) : null;
            return text != null ? text.toString() : "";
        } catch (RuntimeException e) { // what another app put in the intent cannot be read
            Log.w("AGVN", "shared text not read", e);
            return "";
        }
    }

    private void say(String message) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.agvn_link_action)
                .setMessage(message)
                .setPositiveButton(R.string.agvn_close, null)
                .setOnDismissListener(d -> finish())
                .show();
    }
}
