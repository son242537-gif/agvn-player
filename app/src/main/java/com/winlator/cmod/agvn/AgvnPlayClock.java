/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.io.File;

/**
 * Counts how long a game is played, the same way however it runs: the time its screen is in front. That goes to the
 * game's record ({@link AgvnPlayTime}) when the screen leaves the front, every minute in case the game dies, and at the
 * game's end, for the process of a light game is killed then. It was counted for games on Windows only, by a write to
 * the settings file every second.
 */
public final class AgvnPlayClock implements Application.ActivityLifecycleCallbacks {
    private static final long EVERY_MS = 60_000;
    private static volatile AgvnPlayClock now;

    private final Activity game;
    private final File card;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;
    private final AgvnPlayRecord.Meter meter = new AgvnPlayRecord.Meter();
    private String id;

    private AgvnPlayClock(Activity game, File card) {
        this.game = game;
        this.card = card;
    }

    /** Counts from now on, in the onCreate of the screen that shows the game. */
    static void follow(Activity a) {
        String card = a.getIntent().getStringExtra("shortcut_path");
        if (card == null || card.isEmpty()) return;
        now = new AgvnPlayClock(a, new File(card));
        a.getApplication().registerActivityLifecycleCallbacks(now);
    }

    /** The game {@code ctx} shows ends: what was counted is on the phone when this returns. */
    public static void stop(Context ctx) {
        AgvnPlayClock clock = now;
        if (clock == null || ctx instanceof Activity && ctx != clock.game) return; // the game before it closes late
        clock.end();
        clock.save();
    }

    /** True while this process shows a game. */
    static boolean runs() {
        return now != null;
    }

    private void end() {
        if (now == this) now = null;
        game.getApplication().unregisterActivityLifecycleCallbacks(this);
        handler.removeCallbacks(tick);
        meter.away(SystemClock.elapsedRealtime());
    }

    /** One at a time, off the screen's thread but at the game's end. */
    private void save() {
        synchronized (card) {
            if (id == null) id = AgvnHtmlGame.readExtras(card).get("uuid");
        }
        meter.save(SystemClock.elapsedRealtime(), AgvnPlayTime.dir(game), id);
    }

    private void tick() {
        AgvnPlayTime.DISK.execute(this::save);
        handler.postDelayed(tick, EVERY_MS);
    }

    @Override
    public void onActivityResumed(Activity a) {
        if (a != game) return;
        meter.front(SystemClock.elapsedRealtime());
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, EVERY_MS);
    }

    @Override
    public void onActivityPaused(Activity a) {
        if (a != game) return;
        meter.away(SystemClock.elapsedRealtime());
        handler.removeCallbacks(tick);
        AgvnPlayTime.DISK.execute(this::save);
    }

    @Override
    public void onActivityDestroyed(Activity a) {
        if (a == game) end();
    }

    @Override
    public void onActivityCreated(Activity a, Bundle state) {
    }

    @Override
    public void onActivityStarted(Activity a) {
    }

    @Override
    public void onActivityStopped(Activity a) {
    }

    @Override
    public void onActivitySaveInstanceState(Activity a, Bundle state) {
    }
}
