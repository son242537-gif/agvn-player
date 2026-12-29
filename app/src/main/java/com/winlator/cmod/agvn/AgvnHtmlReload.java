/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import androidx.lifecycle.Lifecycle;

import com.winlator.cmod.R;

import java.io.File;
import java.util.function.Function;

/**
 * The page of a web game is gone: Android took its process, most often for want of RAM, or it crashed. The player was
 * thrown out to the library, where the first advice was the heavier way, Windows. Now the game is loaded again where it
 * was, once: from its title, with its saves, and pictures over {@link #CAP} px made smaller for the GPU (html-compat.js,
 * 12), as after a lost WebGL context (html-recover.js). What was not saved is lost, as before.
 *
 * <p>Once for a tap on "Chơi", as every start the app makes by itself ({@link AgvnAutoStart}), and not when the player
 * turned those off for the game: a page that is lost again would be lost for ever, and the library then says to close
 * other apps first. A page lost behind another app, where Android mostly takes it, is loaded when the player is back:
 * loaded there at once, it would only be taken again.
 */
final class AgvnHtmlReload {
    static final int CAP = 2048;
    /** The launch intent's mark of a game loaded again; it stays while the screen is made anew, and a new tap has none. */
    static final String AGAIN = "agvn_html_again";

    private final AgvnHtmlActivity activity;
    /** To be loaded as soon as the player is back. */
    private boolean waiting;

    AgvnHtmlReload(AgvnHtmlActivity activity) {
        this.activity = activity;
    }

    /** This is the game loaded again: the player is told. {@code page}: the list the session's log shows. */
    static boolean begins(AgvnHtmlActivity a, java.util.function.Consumer<String> page) {
        if (!a.getIntent().getBooleanExtra(AGAIN, false)) return false;
        page.accept("Trang game bị tắt giữa chừng: app đã tự nạp lại game một lần, ảnh lớn nhất " + CAP + " px");
        Toast.makeText(a, R.string.agvn_nc_html_again, Toast.LENGTH_LONG).show();
        return true;
    }

    /** The page is gone, its WebView removed. UI thread; {@code leave} closes the game, for the library to explain. */
    void gone(boolean crashed, Runnable leave) {
        Intent intent = activity.getIntent();
        boolean before = intent.getBooleanExtra(AGAIN, false);
        String card = intent.getStringExtra("shortcut_path");
        Log.w("AGVN", "HTML game: page gone (" + (crashed ? "crashed" : "taken by Android") + ")" + (before ? ", again" : ""));
        AgvnPlayTime.DISK.execute(() -> { // the game's file
            boolean load = loads(before, card == null ? key -> "" : AgvnHtmlGame.readExtras(new File(card))::get);
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (!load) {
                    leave.run();
                    return;
                }
                intent.putExtra(AGAIN, true);
                waiting = true;
                if (activity.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) resumed();
            });
        });
    }

    /** The player is here: a page that waits is loaded, in a screen made anew. */
    void resumed() {
        if (!waiting) return;
        waiting = false;
        activity.recreate();
    }

    /** Pure Java: the app loads the game again unless it has {@code before}, or the player wants none of it. */
    static boolean loads(boolean before, Function<String, String> extra) {
        return !before && AgvnAutoStart.on(extra);
    }
}
