/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * "Khóa app": the phone's own fingerprint, face, PIN or pattern before the app shows anything, off until the player
 * turns it on. It covers every way in: the app's icon, a game's icon on the home screen, whose game does not even start
 * before that ({@link #stop}), an archive opened with the app, and a game left running that is opened again.
 *
 * <p>Games run in processes of their own, so what says that the app is open is a file with the time it was last in
 * front, written as long as a screen of it is. Away for less than {@link #GRACE_MS} (a message answered, a game that
 * ended and the library coming back in a new process) asks nothing. A phone without a screen lock has nothing to ask
 * with, so the app opens there: nobody is locked out of their games.
 */
public final class AgvnAppLock {
    static final long GRACE_MS = 60_000;
    private static final long BEAT_MS = 20_000;
    private static final String PREF = "agvn_app_lock";

    private static final ExecutorService DISK = Executors.newSingleThreadExecutor();
    private static final Handler UI = new Handler(Looper.getMainLooper());
    /** A screen of this process is in front; and the lock was not asked for since it last was. UI thread. */
    private static boolean front, passed;
    /** When this process last kept the time. */
    private static volatile long last;

    private AgvnAppLock() {}

    public static boolean on(Context ctx) {
        return AgvnPrivacy.is(ctx, PREF);
    }

    /** Whether the phone has a screen lock to ask with. */
    public static boolean possible(Context ctx) {
        return ctx.getSystemService(KeyguardManager.class).isDeviceSecure();
    }

    public static void turn(Activity a, boolean on) {
        AgvnPrivacy.set(a, PREF, on);
        if (on) inFront(a);
    }

    /** The app was in front a moment ago. {@code since}: the time kept, of a clock that starts anew with the phone. */
    static boolean open(long now, long since) {
        return since > 0 && now >= since && now - since < GRACE_MS;
    }

    static boolean open(Context ctx) {
        if (!on(ctx) || !possible(ctx)) return true;
        String since = FileUtils.readString(file(ctx)).trim();
        long kept = since.matches("\\d{1,18}") ? Long.parseLong(since) : 0;
        return open(SystemClock.elapsedRealtime(), Math.max(kept, last));
    }

    /**
     * For a screen that would start a game: true when the app is locked. The game starts once it is unlocked; the
     * caller finishes.
     */
    public static boolean stop(Activity a) {
        if (open(a)) return false;
        passed = false;
        a.startActivity(new Intent(a, AgvnLockActivity.class)
                .putExtra(AgvnLockActivity.EXTRA_THEN, new Intent(a.getIntent()).setFlags(0)));
        return true;
    }

    static void started(Activity a) {
        if (exempt(a) || !on(a) || a.isFinishing() || open(a)) return;
        passed = false;
        a.startActivity(new Intent(a, AgvnLockActivity.class).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION));
    }

    static void resumed(Activity a) {
        if (!exempt(a) && on(a) && (passed || open(a))) inFront(a);
    }

    static void paused(Activity a) {
        if (exempt(a) || !front) return;
        front = false;
        UI.removeCallbacksAndMessages(null);
        if (on(a)) keep(a);
    }

    /** The start screen shows nothing and opens the library by itself; the lock is no screen to be locked. */
    private static boolean exempt(Activity a) {
        return a instanceof AgvnLockActivity || a instanceof SplashActivity;
    }

    private static void inFront(Activity a) {
        front = passed = true;
        beat(a.getApplicationContext());
    }

    /** Now and again, not at the end alone: a game's process that ends with its game does not say goodbye. */
    private static void beat(Context app) {
        UI.removeCallbacksAndMessages(null);
        if (!on(app)) return;
        keep(app);
        UI.postDelayed(() -> beat(app), BEAT_MS);
    }

    /** The app is open now. */
    private static void keep(Context ctx) {
        keep(ctx, () -> {});
    }

    /** The same, and {@code then} once every process of the app can know it; off the UI thread. */
    static void keep(Context ctx, Runnable then) {
        File file = file(ctx), fresh = new File(file.getPath() + "." + android.os.Process.myPid());
        long now = last = SystemClock.elapsedRealtime();
        DISK.execute(() -> { // in one step: another process may be reading it
            file.getParentFile().mkdirs();
            if (!FileUtils.writeString(fresh, String.valueOf(now)) || !fresh.renameTo(file)) Log.w("AGVN", "lock: time not kept");
            then.run();
        });
    }

    private static File file(Context ctx) {
        return new File(ctx.getFilesDir(), "agvn/unlocked");
    }
}
