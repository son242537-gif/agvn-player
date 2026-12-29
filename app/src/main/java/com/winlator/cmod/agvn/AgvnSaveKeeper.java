/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;

import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.GameSaveManager;

import java.io.File;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * "Tự động sao lưu": a copy of a game's saves after each time it was played, however it runs, when no copy has them yet. It
 * was made as a Windows game closed, if the player had asked for it before, and the one before was overwritten: a light game
 * had none, nor one that Android ended. Now a game's start leaves a mark, and the library, back on the screen, copies the
 * saves of the marked games as they are on the phone and takes the marks away. A game started again before that has them
 * copied beside its start. All on a thread of little priority, and never on the way into a game or while one is played.
 */
public final class AgvnSaveKeeper {
    private static final String TAG = "AGVN", OFF = "off";
    /** What the copies made here are called ({@link AgvnSaveBackups}). */
    static final String KIND = "tu-dong";
    /** Saves larger than this are not copied by themselves; as a game starts, none larger than that. */
    static final long LARGEST = 100L << 20;
    private static final long LARGEST_AT_START = 20L << 20;
    /** The phone keeps this much free. */
    static final long FREE = 500L << 20;
    private static final long AFTER_MS = 3_000;

    private static final AtomicBoolean BUSY = new AtomicBoolean();
    private static final Object MARKS = new Object();

    private AgvnSaveKeeper() {}

    /** True when the saves of {@code s} are to be copied by themselves. */
    static boolean on(Context ctx, Shortcut s) {
        SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(ctx);
        return on(s.getExtra(GameSaveManager.EXTRA_AUTO_BACKUP), p.contains(GameSaveManager.PREF_ALL_SHORTCUTS)
                ? p.getBoolean(GameSaveManager.PREF_ALL_SHORTCUTS, true) : null);
    }

    /**
     * {@code own}: the game's switch, "" while the player has not touched it; {@code all}: the one for every game in "Cài
     * đặt", null likewise. "0" is of an app before 12/2026, where a game could not be off while that one was on.
     */
    static boolean on(String own, Boolean all) {
        if (own.equals("1") || own.equals(OFF)) return own.equals("1");
        return all != null ? all : own.isEmpty();
    }

    public static void set(Shortcut s, boolean on) {
        s.putExtra(GameSaveManager.EXTRA_AUTO_BACKUP, on ? "1" : OFF);
        s.saveData();
    }

    /** The game {@code id} starts, or has just been handed to its runner. Not on the screen's thread. */
    static void starts(Context app, String id, File card) {
        File mark = new File(marks(app), id.replaceAll("[^0-9A-Za-z-]", "_") + ".properties");
        if (mark.isFile()) background(() -> copy(app, id, card, LARGEST_AT_START, 0)); // of the time before
        Properties p = new Properties();
        p.setProperty("id", id);
        p.setProperty("card", card.getPath());
        p.setProperty("start", String.valueOf(System.currentTimeMillis()));
        p.setProperty("since", AgvnPropsFile.load(mark).getProperty("since", p.getProperty("start"))); // not looked at since
        mark.getParentFile().mkdirs();
        synchronized (MARKS) {
            AgvnPropsFile.store(p, mark, "AGVN Player: a game played since its saves were looked at");
        }
    }

    /** The library, or Big Picture, is back on the screen. */
    public static void onResume(Context ctx) {
        Context app = ctx.getApplicationContext();
        if (!BUSY.getAndSet(true)) background(() -> {
            try {
                SystemClock.sleep(AFTER_MS); // first the library, and the end of a light game's process
                all(app);
            } finally {
                BUSY.set(false);
            }
        });
    }

    private static void background(Runnable job) {
        new Thread(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
            job.run();
        }, "AgvnSaveKeeper").start();
    }

    private static void all(Context app) {
        File[] marks = marks(app).listFiles((dir, name) -> name.endsWith(".properties"));
        if (marks != null) for (File mark : marks) {
            if (playing(app)) return;
            Properties p = AgvnPropsFile.load(mark);
            long start = Long.parseLong(p.getProperty("since", "0"));
            if (!copy(app, p.getProperty("id", ""), new File(p.getProperty("card", "")), LARGEST, start)) continue;
            synchronized (MARKS) {
                if (p.equals(AgvnPropsFile.load(mark))) mark.delete(); // else it was started again meanwhile
            }
        }
    }

    /** True while a game runs: a Windows or web one here, another light one or a headset's in a process of its own. */
    static boolean playing(Context app) {
        if (AgvnPlayClock.runs() || AgvnLightDoctor.playing(app)) return true;
        List<ActivityManager.RunningAppProcessInfo> running = app.getSystemService(ActivityManager.class).getRunningAppProcesses();
        if (running != null) for (ActivityManager.RunningAppProcessInfo info : running)
            if (info.processName.endsWith(":vr_process")) return true;
        return false;
    }

    /**
     * Copies the saves of the game {@code id}, whose card was {@code card}, if need be; false: another time. {@code start}:
     * when it was played, to look where it saves if that is not known ({@link AgvnSaveFind}); 0: do not.
     */
    private static synchronized boolean copy(Context app, String id, File card, long most, long start) {
        try {
            Shortcut s = game(app, id, card);
            if (s == null || AgvnSaveDialogs.inBrowser(s)) return true;
            GameSaveManager.rediscoverSaveRoots(s); // the game may have made another folder since
            AgvnSaveSet saves = AgvnSaveSet.ofPlaces(s);
            AgvnSaveFind.look(app, s, saves, start);
            return !on(app, s) || saves.size() > most || keep(saves, AgvnSaveFolder.of(s).zips(), free(),
                    () -> AgvnSaveDialogs.newZip(s, KIND), () -> AgvnSaveSet.ofPlaces(s));
        } catch (Exception e) { // a folder that cannot be read, a phone that is full after all
            Log.w(TAG, "saves not copied: " + card, e);
            return false;
        }
    }

    /** The game in the library, also under another name or in another environment by now; null when it is gone. */
    private static Shortcut game(Context app, String id, File card) {
        File found = id.equals(AgvnHtmlGame.readExtras(card).get("uuid")) ? card : null;
        if (found == null) for (File desktop : AgvnDuplicate.desktops(app)) for (String name : AgvnCardFiles.names(desktop)) {
            File other = new File(desktop, name + ".desktop");
            if (id.equals(AgvnHtmlGame.readExtras(other).get("uuid"))) found = other;
        }
        return found != null ? AgvnRelaunch.find(app, AgvnHtmlGame.containerIdIn(found), found.getPath()) : null;
    }

    /**
     * Copies {@code saves} to a new {@code zip}, unless there are none or one of {@code copies} has them, and lets the oldest
     * copies made here go. {@code now} reads the saves again: a copy they have changed under is none. False: another time.
     */
    static boolean keep(AgvnSaveSet saves, List<File> copies, long free, Supplier<File> zip, Callable<AgvnSaveSet> now) throws Exception {
        if (saves.isEmpty()) return true;
        for (File copy : copies) if (saves.in(copy, false)) return true;
        int why = hindrance(saves, free);
        if (why != 0) return why != R.string.agvn_nc_luu_auto_full; // there may be room another time
        File to = zip.get();
        boolean whole = false;
        try {
            saves.write(to);
            whole = now.call().in(to, true);
        } finally {
            if (!whole) to.delete();
        }
        if (whole) AgvnSaveBackups.prune(to.getParentFile());
        return whole;
    }

    /** Why {@code saves} are not copied by themselves, with {@code free} bytes on the phone, as the screen says it; 0: they are. */
    static int hindrance(AgvnSaveSet saves, long free) {
        if (!saves.placed) return R.string.agvn_nc_luu_auto_unknown;
        if (saves.size() > LARGEST) return R.string.agvn_nc_luu_auto_large;
        return free < saves.size() + FREE ? R.string.agvn_nc_luu_auto_full : 0;
    }

    /** The bytes left where the copies go. */
    static long free() {
        return new File(SettingsFragment.DEFAULT_WINLATOR_PATH).getUsableSpace();
    }

    private static File marks(Context app) {
        return new File(app.getFilesDir(), "agvn/saves");
    }
}
