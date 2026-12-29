/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;

import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.XrActivity;
import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * The checks before a game starts ({@link PreLaunchCheck}), for a start that did not come by the library: a home-screen
 * icon, Big Picture, "Chạy bằng Windows". Those went straight to the game's screen: nobody was told of too little RAM or
 * of files copied only partly, and a move to Proton 10 or 11 that "Tự sửa lỗi" had promised was not made. The game's
 * screen itself asks for them, so an icon pinned long ago gets them too. Nothing shows while all is well, but for a
 * ring when it takes a while.
 */
public final class AgvnStartCheckActivity extends AppCompatActivity {
    /** In a start whose checks were made: once for each start is enough. */
    static final String EXTRA_DONE = "agvn_start_checked";
    private static final int RING_AFTER_MS = 500;
    private View ring;
    private final Runnable showRing = () -> ring.setVisibility(View.VISIBLE);

    /** Called by the game's screen before it opens anything. True when the checks come first: the caller finishes. */
    public static boolean stop(Activity a) {
        Intent start = a.getIntent();
        if (a instanceof XrActivity || start == null || !wanted(start.getStringExtra("shortcut_path"),
                start.getBooleanExtra(EXTRA_DONE, false))) return false; // on a headset: as the library starts it there
        Shortcut s = game(a, start);
        // a card that is gone or names no program is told of by the game's screen (AgvnStartCard)
        if (s == null || AgvnStartCard.of(true, AgvnLightRecheck.runner(s), s.path) != AgvnStartCard.State.READY) return false;
        a.startActivity(new Intent(a, AgvnStartCheckActivity.class).putExtras(start)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)); // the icon tapped again: one question, not two
        return true;
    }

    /** {@code path}: the game's card; none for the desktop of an environment, which has nothing to check. */
    static boolean wanted(String path, boolean done) {
        return !done && path != null && !path.isEmpty();
    }

    /** {@code start}, that of a game whose checks were made. */
    static Intent passed(Intent start) {
        return start.putExtra(EXTRA_DONE, true);
    }

    /** The player said no to a question before the start, or closed it: this screen has nothing left to wait for. */
    static void over(Activity a) {
        if (a instanceof AgvnStartCheckActivity) a.finish();
    }

    private static Shortcut game(Activity a, Intent start) {
        String path = start.getStringExtra("shortcut_path");
        int id = start.getIntExtra("container_id", 0);
        return AgvnRelaunch.find(a, id != 0 ? id : AgvnHtmlGame.containerIdIn(new File(path)), path);
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base)); // the app's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FrameLayout screen = new FrameLayout(this);
        ring = new ProgressBar(this);
        ring.setVisibility(View.GONE);
        screen.addView(ring, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        setContentView(screen);
        Shortcut s = game(this, getIntent());
        if (s != null) PreLaunchCheck.run(this, s, this::play);
        else play(); // gone since: the game's screen says so
    }

    /** With no question in front, the player sees that something is going on. */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        ring.removeCallbacks(showRing);
        ring.setVisibility(View.GONE);
        if (hasFocus) ring.postDelayed(showRing, RING_AFTER_MS);
    }

    private void play() {
        if (isFinishing()) return; // Back, meanwhile
        startActivity(passed(new Intent(this, XServerDisplayActivity.class).putExtras(getIntent())));
        finish();
    }
}
