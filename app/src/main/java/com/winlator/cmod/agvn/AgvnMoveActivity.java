/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.XrActivity;
import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * Moves a game that is to run on another Wine ({@link AgvnGameMove}) before its screen opens, for a start that did not come
 * by the library: a home-screen icon, Big Picture. That screen made the move itself, on the main thread: with hundreds of
 * MB of saves it stayed black for so long that Android offered to close the app. The player sees here what is going on,
 * as in the library.
 */
public final class AgvnMoveActivity extends AppCompatActivity {
    /** In the start that follows: whatever became of the move, the game is not sent here again. */
    private static final String EXTRA_DONE = "agvn_move_done";

    /** Called by the game screen before it opens anything. True when the game moves first: the caller finishes. */
    public static boolean stop(Activity a) {
        Intent start = a.getIntent();
        String path = start.getStringExtra("shortcut_path");
        if (path == null || start.getBooleanExtra(EXTRA_DONE, false) || a instanceof XrActivity // on a headset: as it was
                || !AgvnGameMove.asked(new File(path))) return false;
        a.startActivity(new Intent(a, AgvnMoveActivity.class).putExtras(start));
        return true;
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base)); // the app's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent start = getIntent();
        Shortcut s = AgvnRelaunch.find(this, start.getIntExtra("container_id", 0), start.getStringExtra("shortcut_path"));
        if (s != null) AgvnGameMove.prepare(this, s, this::play);
        else play(null);
    }

    /** The start goes on, with the card where {@code moved} has it now; null: it stayed where it was. */
    private void play(Shortcut moved) {
        Intent game = new Intent(this, XServerDisplayActivity.class).putExtras(getIntent()).putExtra(EXTRA_DONE, true);
        if (moved != null) game.putExtra("container_id", moved.container.id).putExtra("shortcut_path", moved.file.getPath());
        startActivity(game);
        finish();
    }
}
