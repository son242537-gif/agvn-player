/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The one way by which the app starts a Windows game again, or tries something on it, by itself. Each of the parts that
 * do so helps a game that did not come up; each deciding alone, they could close and open a game over and over, or change
 * two things in one start, and nobody would know which of them helped. So:
 * <ul>
 *   <li>for one tap on "Chơi" the app makes at most one start of its own ({@link #again}): a start it made itself never
 *   leads to another, and nothing new is tried in it;</li>
 *   <li>the order is fixed. A start is made again for a Wine that hung as it started ({@link AgvnSilentStart}: without "Tra
 *   tệp nhanh"), then for OpenGL's driver that could not open the GPU ({@link AgvnDoctor}: through Vulkan). The player's
 *   own start tries one thing: "Tra tệp nhanh" off after two that did not come up ({@link AgvnSafeStart}), else the
 *   first known fix of a problem that stopped the game twice ({@link AgvnAutoFix});</li>
 *   <li>what the next start does otherwise is written down before the app closes the game, so it holds for the player's
 *   next "Chơi" too when the app may not make that start itself;</li>
 *   <li>the player can turn it off for a game, in its "Tự sửa lỗi" ({@link #set}).</li>
 * </ul>
 * A web game's page that Android took is loaded again under the same rule ({@link AgvnHtmlReload}): once for a tap.
 * A start the player asks for ("Mở lại game ngay") is a tap of theirs and goes on as before.
 */
public final class AgvnAutoStart {
    /** The game's extra, "0" once the player wants nothing of this for it. */
    static final String EXTRA = "agvnAutoStart";
    /** The game's extra from the app's own start asked for (its time, ms) until that start takes it. */
    static final String EXTRA_ASKED = "agvnAutoAsked";
    /** The start that runs is one the app made itself. */
    private static volatile boolean own;
    private static volatile String note;

    private AgvnAutoStart() {}

    /** A start of {@code s} (null: Wine's desktop), before its settings are read (XServerDisplayActivity). Never throws. */
    public static void atLaunch(Activity a, Shortcut s) {
        own = false;
        note = null;
        if (s == null) return;
        try {
            own = begins(s::getExtra, s::putExtra, System.currentTimeMillis()); // the activity saves the game after this
            String tried = AgvnAutoFix.atLaunch(a, s, own);
            note = !own ? tried : "Lần mở này do app tự mở lại, không phải người chơi bấm: app không tự mở lại thêm lần nữa"
                    + (tried == null ? "" : ". " + tried);
        } catch (RuntimeException e) {
            Log.w("AGVN", "start not read", e);
        }
    }

    /**
     * True when the app may start {@code s} again by itself, and the library then does it as soon as it shows; the caller
     * ends this start. False for a start the app had made itself, or once the player turned it off.
     */
    static boolean again(Context ctx, Shortcut s) {
        if (!asks(own, s::getExtra, s::putExtra, System.currentTimeMillis())) return false;
        s.saveData();
        AgvnDoctorStore.relaunch(ctx, s);
        return true;
    }

    /** {@link #again} on the game's extras: the start is asked for, and the one the app ends is no miss of the game's. */
    static boolean asks(boolean own, Function<String, String> extra, BiConsumer<String, String> put, long nowMs) {
        if (own || !on(extra)) return false;
        put.accept(EXTRA_ASKED, String.valueOf(nowMs));
        put.accept(AgvnSafeStart.EXTRA_PENDING, null);
        return true;
    }

    /** A start begins: true when the app asked for it, and not so long ago that the library left it undone. */
    static boolean begins(Function<String, String> extra, BiConsumer<String, String> put, long nowMs) {
        String asked = extra.apply(EXTRA_ASKED);
        put.accept(EXTRA_ASKED, null);
        try {
            long ago = nowMs - Long.parseLong(asked);
            return ago >= 0 && ago <= AgvnDoctorStore.RELAUNCH_MS;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** True unless the player turned it off for {@code s}. */
    static boolean on(Shortcut s) {
        return on(s::getExtra);
    }

    static boolean on(Function<String, String> extra) {
        return !"0".equals(extra.apply(EXTRA));
    }

    /** The player turns it on or off for {@code s}, and reads what that means. UI thread. */
    static void set(Activity a, Shortcut s, boolean on) {
        s.putExtra(EXTRA, on ? null : "0");
        s.saveData();
        Toast.makeText(a, on ? R.string.agvn_nc_auto_is_on : R.string.agvn_nc_auto_is_off, Toast.LENGTH_LONG).show();
    }

    /** The line for the session's events, once; null for a start of the player's that tries nothing. */
    static String takeNote() {
        String n = note;
        note = null;
        return n;
    }
}
