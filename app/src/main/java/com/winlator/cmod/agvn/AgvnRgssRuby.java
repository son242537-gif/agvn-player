/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.Map;

/**
 * Which Ruby runs an RPG Maker game on "Chạy nhẹ". Every game starts on Ruby 3.1 (libmkxp-z.so). RPG Maker XP and VX
 * had Ruby 1.8, VX Ace Ruby 1.9, and some scripts only run there (a "when 1: ..." of Ruby 1.8 does not even load on
 * a newer one): mkxp-z is built with those Rubies too (libmkxp-z-18.so, libmkxp-z-19.so, scripts/agvn/mkxp-z/old-ruby).
 * <p>The old Ruby is a fix, offered when its problem shows: the game stopped on a script error. It stays when it took
 * the game further than Ruby 3.1 had, and is not offered again when it did not (maintainer's rule, 2026-10-05).
 */
final class AgvnRgssRuby {
    /** Shortcut extra: "" Ruby 3.1; {@link #TRY} the old Ruby on trial; {@link #OLD} kept; {@link #NO} did not help. */
    static final String EXTRA = "agvnRgssRuby";
    /** Shortcut extra: the seconds the game ran on Ruby 3.1 before the script error that led to the trial. */
    static final String EXTRA_BASE = "agvnRgssRubyBase";
    /** Shortcut extra: the starts of the trial so far. */
    static final String EXTRA_TRIES = "agvnRgssRubyTries";
    /** Shortcut extra: the seconds the old Ruby has run the game in the trial, over all its sessions that ended. */
    static final String EXTRA_RAN = "agvnRgssRubyRan";
    static final String TRY = "try", OLD = "old", NO = "no";
    /** How many seconds further than Ruby 3.1 the old Ruby must take the game to be kept. */
    static final int FURTHER = 15;
    /** A trial started this many times that never reached its end (the process died each time) is over. */
    static final int TRIES = 2;

    /** What a game that stopped on an error does about its Ruby. */
    enum OnError {
        /** Nothing: not a script error, or the old Ruby did not help before, or this APK has no old Ruby. */
        NONE,
        /** On Ruby 3.1, a script error: the dialog offers the old Ruby. */
        OFFER,
        /** On the old Ruby, further than Ruby 3.1 got: it stays. */
        KEEP,
        /** On the old Ruby, no further: back to Ruby 3.1, and no offer again. */
        GIVE_UP
    }

    private AgvnRgssRuby() {}

    /** The library with the Ruby an engine of version {@code rgss} had: 1.8 for XP (1) and VX (2), 1.9 for VX Ace. */
    static String library(int rgss) {
        return rgss >= 3 ? "mkxp-z-19" : "mkxp-z-18";
    }

    static String version(int rgss) {
        return rgss >= 3 ? "1.9.3" : "1.8.7";
    }

    /** False for a build that leaves the old-Ruby libraries out: nothing is offered then. */
    static boolean available(Context context, int rgss) {
        return new File(context.getApplicationInfo().nativeLibraryDir, "lib" + library(rgss) + ".so").isFile();
    }

    /**
     * Pure: see {@link OnError}. {@code state} is the shortcut's; {@code ran} the seconds this Ruby has run the game
     * (on the old Ruby: over the whole trial), {@code base} those Ruby 3.1 ran before its script error.
     */
    static OnError onError(String state, boolean onOld, boolean scriptError, boolean available, long ran, long base) {
        if (onOld) return OLD.equals(state) || furtherThan(ran, base) ? OnError.KEEP : OnError.GIVE_UP;
        return scriptError && available && !NO.equals(state) ? OnError.OFFER : OnError.NONE;
    }

    static boolean furtherThan(long ran, long base) {
        return ran >= base + FURTHER;
    }

    /**
     * Pure: the state a start leaves in the shortcut, given the one it found. A trial that was started {@link #TRIES}
     * times and never recorded a second of running (a session that ends writes its time; a crash does not) is over;
     * every other state stays.
     */
    static String atStart(String state, int tries, long ran) {
        return TRY.equals(state) && tries >= TRIES && ran <= 0 ? NO : state == null ? "" : state;
    }

    /** True when {@code state}, as {@link #atStart} left it, runs the game on the old Ruby. */
    static boolean old(String state) {
        return TRY.equals(state) || OLD.equals(state);
    }

    /**
     * Called by AgvnRgssFiles.start before the game's process starts: true when this start runs on the old Ruby. A
     * trial's start is counted in the shortcut.
     */
    static boolean start(Activity activity, Intent from, Map<String, String> extras, File gameDir) {
        String found = extras.get(EXTRA);
        if (!old(found) || !available(activity, AgvnRgssGame.rgssVersion(gameDir))) return false;
        if (OLD.equals(found)) return true;
        int tries = number(extras.get(EXTRA_TRIES));
        String state = atStart(found, tries, number(extras.get(EXTRA_RAN)));
        Shortcut shortcut = shortcut(activity, from);
        if (shortcut != null) {
            shortcut.putExtra(EXTRA, state);
            shortcut.putExtra(EXTRA_TRIES, String.valueOf(tries + 1));
            shortcut.saveData();
        }
        return old(state);
    }

    /** The player took the offer after {@code ran} seconds on Ruby 3.1: the intent that starts the game again. */
    static Intent take(Activity activity, long ran, String... ownExtras) {
        Shortcut shortcut = shortcut(activity, activity.getIntent());
        if (shortcut == null) return null;
        shortcut.putExtra(EXTRA, TRY);
        shortcut.putExtra(EXTRA_BASE, String.valueOf(ran));
        shortcut.putExtra(EXTRA_TRIES, "0");
        shortcut.putExtra(EXTRA_RAN, "0");
        shortcut.saveData();
        Intent intent = new Intent(activity, XServerDisplayActivity.class); // AgvnHtmlGame.redirect reads the shortcut
        if (activity.getIntent().getExtras() != null) intent.putExtras(activity.getIntent().getExtras());
        for (String extra : ownExtras) intent.removeExtra(extra);
        return intent;
    }

    /** Writes {@code state} ({@link #OLD} or {@link #NO}) for the game this activity plays. */
    static void set(Activity activity, String state) {
        Shortcut shortcut = shortcut(activity, activity.getIntent());
        if (shortcut == null) return;
        shortcut.putExtra(EXTRA, state);
        shortcut.saveData();
    }

    /** A session of the trial ended after {@code seconds}: they count towards {@link #FURTHER}. */
    static void addRan(Activity activity, long seconds) {
        Shortcut shortcut = shortcut(activity, activity.getIntent());
        if (shortcut == null || !TRY.equals(shortcut.getExtra(EXTRA))) return;
        shortcut.putExtra(EXTRA_RAN, String.valueOf(number(shortcut.getExtra(EXTRA_RAN)) + Math.max(0, seconds)));
        shortcut.saveData();
    }

    /** The shortcut's state, read from its file. */
    static String state(Activity activity) {
        return extra(activity, EXTRA);
    }

    /** The seconds Ruby 3.1 ran before the trial. */
    static long base(Activity activity) {
        return number(extra(activity, EXTRA_BASE));
    }

    /** The seconds the trial's earlier sessions ran. */
    static long ran(Activity activity) {
        return number(extra(activity, EXTRA_RAN));
    }

    private static String extra(Activity activity, String name) {
        String path = activity.getIntent().getStringExtra("shortcut_path");
        String value = path != null ? AgvnHtmlGame.readExtras(new File(path)).get(name) : null;
        return value != null ? value : "";
    }

    private static int number(String text) {
        try {
            return text != null && !text.isEmpty() ? Integer.parseInt(text.trim()) : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Shortcut shortcut(Activity activity, Intent from) {
        String path = from.getStringExtra("shortcut_path");
        int id = from.getIntExtra("container_id", 0);
        if (id == 0 && path != null) id = AgvnHtmlGame.containerIdIn(new File(path));
        Container container = id != 0 ? new ContainerManager(activity).getContainerById(id) : null;
        return path != null && container != null ? new Shortcut(container, new File(path)) : null;
    }
}
