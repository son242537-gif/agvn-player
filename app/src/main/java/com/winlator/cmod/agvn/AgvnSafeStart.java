/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;

/**
 * A Windows game that did not come up twice in a row starts once without what AGVN adds to Wine's file lookups
 * (libagvnfastdir.so, {@link AgvnFastDir}), by itself: the player is asked nothing. Players on OPPO and OnePlus phones
 * (PLE110, PKG110; Android 16 and 17, 0.1.127 to 0.1.133, 11-13/12/2026) reported Unity games that had run and now
 * showed the loading ring for minutes, start after start, while Winlator on the same phone ran them; their logs held
 * no line of Wine's, so the cause is not known. Winlator has no such library, and it is the one part of AGVN inside
 * every Wine process, changed in 0.1.124. So the app tries the start without it:
 * <ul>
 *   <li>the game shows frames: it keeps starting so, and the session's events say so (the cause is then known);</li>
 *   <li>it does not: the library is back from the next start on, and the trial is not made again for that game.</li>
 * </ul>
 * A game that comes up is never touched. A player's own AGVN_FASTDIR stays. Pure Java but the shortcut.
 *
 * <p>The maintainer's word, 14/12/2026: on those phones the third start came up. So the library is what stops Wine
 * there, and a phone where one game's trial came up starts every game without it from then on
 * ({@link #PREF_PHONE}): its other games need not fail twice each. A game whose own trial did not help keeps the
 * library.
 *
 * <p>0.1.140: the library was made anew so that it never waits (fast-dir.h); the one before waited for itself for
 * good when a file was opened while it set itself up, which a PC shows (scripts/agvn/fastdir/run-test.sh) and no
 * phone has confirmed. So a phone, or a game, that the old library was turned off for gives the new one a single
 * start ({@link #PREF_RETEST}): it comes up, and the library is back for every game; it does not, and the next
 * start is without it again, for good, with what {@link AgvnSilentStart} wrote in that session's events.
 *
 * <p>A start in which Wine writes nothing at all, as on those phones, is no longer waited out: {@link AgvnSilentStart}
 * has the game started again without the library after half a minute, at the first such start ({@link #hung}). Two
 * starts in a row that only do not come up still bring the trial, as before.
 *
 * <p>29/12/2026: a start comes up once Wine draws, be it its desktop, or with the game's first frame. Before, the game
 * had to draw steadily or answer a tap, so a still title screen left twice without one turned the library off for the
 * whole phone, for good (POCO F8 Pro).
 * {@link #LIB} was raised for it: such a phone gives the library one more start.
 */
public final class AgvnSafeStart {
    /** "1" from a launch until the game shows frames: still there at the next launch, that start did not come up. */
    static final String EXTRA_PENDING = "agvnStartPending";
    /** Starts in a row that did not come up. */
    static final String EXTRA_MISSES = "agvnStartMisses";
    /**
     * "" (never tried), "try" (this start is the trial), "silent" (Wine hung with the library in: the next starts are the
     * trial), "keep" (it helped), "no" (one start without it did not come up, or the player left it early: for good up
     * to 0.1.147, now until a hang brings "silent"), "no:2" (the two starts after a hang did not come up either).
     */
    static final String EXTRA_STATE = "agvnSafeStart";
    static final int MISSES = 2;
    /** App preference, true once a trial came up on this phone: every game starts without the library. */
    public static final String PREF_PHONE = "agvn_fastdir_off_phone";
    /** Raised when the library, or how it is judged (3), changes in a way that earns another start on those phones. */
    static final int LIB = 3;
    /** App preference: "" (not tried), "try:3" (this start is the new library's), "ok:3", "bad:3". */
    public static final String PREF_RETEST = "agvn_fastdir_retest";
    private static volatile String note;
    /** This start is the new library's one start ({@link #retest}). */
    private static volatile boolean retesting;

    private AgvnSafeStart() {}

    /**
     * What a launch does, from the state kept, the misses counted and whether the last start came up: {state, misses,
     * "1" when this start runs without the library}.
     */
    static String[] next(String state, int misses, boolean lastMissed) {
        int now = lastMissed ? misses + 1 : 0;
        switch (state == null ? "" : state) {
            case "keep":
                return new String[]{"keep", String.valueOf(now), "1"};
            case "try": // the trial itself did not come up (had it, up() made it "keep"): not tried again
                return lastMissed ? new String[]{"no", String.valueOf(now), "0"} : new String[]{"try", "0", "1"};
            case "silent": // two starts, so that a player who leaves the first one early does not lose the way out
                return now >= MISSES ? new String[]{"no:2", String.valueOf(now), "0"}
                        : new String[]{"silent", String.valueOf(now), "1"};
            case "no":
            case "no:2":
                return new String[]{state, String.valueOf(now), "0"};
            default:
                return now >= MISSES ? new String[]{"try", String.valueOf(now), "1"} : new String[]{"", String.valueOf(now), "0"};
        }
    }

    /** True when a start in state {@code state} is the game's own trial without the library. */
    static boolean trial(String state) {
        return "try".equals(state) || "silent".equals(state);
    }

    /** True when a game's next start ({@code extra}: its extras) is its trial without the library: that comes alone. */
    static boolean tries(java.util.function.Function<String, String> extra) {
        String[] next = next(extra.apply(EXTRA_STATE), number(extra.apply(EXTRA_MISSES)), "1".equals(extra.apply(EXTRA_PENDING)));
        return trial(next[0]) && "1".equals(next[2]);
    }

    /** The state after a start that hung with the library in; null once two starts without it did no better. */
    static String afterHang(String state) {
        return "no:2".equals(state) ? null : "silent";
    }

    /** True when this start runs without the library: by the game's own state, or by the phone's. */
    static boolean without(String[] next, boolean phoneOff) {
        return "1".equals(next[2]) || phoneOff && !next[0].startsWith("no");
    }

    /**
     * The new library's one start on a phone or game the old one was turned off for ({@code affected}), from the
     * preference kept: {preference after, "1" when this start has the library all the same, what the note says
     * ("try", "bad", "ok" or "")}.
     */
    static String[] retest(String pref, boolean affected) {
        String tried = "try:" + LIB, ok = "ok:" + LIB, bad = "bad:" + LIB;
        if (!affected) return new String[]{pref == null ? "" : pref, "0", ""};
        if (ok.equals(pref)) return new String[]{ok, "1", "ok"};
        if (bad.equals(pref)) return new String[]{bad, "0", ""};
        if (tried.equals(pref)) return new String[]{bad, "0", "bad"}; // its start did not come up: up() never ran
        return new String[]{tried, "1", "try"};
    }

    /** Before the game's environment is made (XServerDisplayActivity), ahead of {@link AgvnFastDir#apply}. Never throws. */
    public static void atLaunch(android.content.Context context, Shortcut s, EnvVars env) {
        note = null;
        retesting = false;
        try {
            android.content.SharedPreferences prefs = context == null ? null
                    : androidx.preference.PreferenceManager.getDefaultSharedPreferences(context);
            boolean phoneOff = prefs != null && prefs.getBoolean(PREF_PHONE, false);
            if (s == null) { // Wine's desktop, no game: it hangs on such a phone as the games did
                if (phoneOff && !env.has(AgvnFastDir.ENV)) env.put(AgvnFastDir.ENV, "0");
                return;
            }
            String was = s.getExtra(EXTRA_STATE);
            String[] next = next(was, number(s.getExtra(EXTRA_MISSES)), "1".equals(s.getExtra(EXTRA_PENDING)));
            s.putExtra(EXTRA_STATE, next[0].isEmpty() ? null : next[0]);
            s.putExtra(EXTRA_MISSES, "0".equals(next[1]) ? null : next[1]);
            s.putExtra(EXTRA_PENDING, "1");
            // not on a game's own trial start, which is there to run without the library
            boolean affected = phoneOff && !next[0].startsWith("no") && !trial(next[0]) || "keep".equals(next[0]);
            String had = prefs == null ? "" : prefs.getString(PREF_RETEST, "");
            String[] again = retest(had, affected && prefs != null && !env.has(AgvnFastDir.ENV));
            if (prefs != null && !again[0].equals(had)) prefs.edit().putString(PREF_RETEST, again[0]).apply();
            retesting = "try".equals(again[2]);
            if ("ok".equals(again[2])) { // the new library ran here: nothing is kept against it
                prefs.edit().remove(PREF_PHONE).apply();
                if ("keep".equals(next[0])) s.putExtra(EXTRA_STATE, null);
            }
            s.saveData();
            boolean safe = without(next, phoneOff) && !"1".equals(again[1]) && !env.has(AgvnFastDir.ENV);
            if (safe) env.put(AgvnFastDir.ENV, "0");
            if ("try".equals(again[2])) note = "\"Tra tệp nhanh\" (libagvnfastdir.so) đã được làm lại để không bao giờ"
                    + " đứng chờ. Máy này từng chỉ vào game khi tắt nó: lần mở này thử lại bản mới một lần; không lên"
                    + " hình thì từ lần sau app tự tắt lại";
            else if ("bad".equals(again[2])) note = "Lần mở thử \"Tra tệp nhanh\" bản mới không lên hình: máy này"
                    + " mở game không có nó, không thử nữa. Hãy gửi nhật ký cho AGVN";
            else if (safe && "try".equals(next[0])) note = "Game không lên hình " + next[1] + " lần mở liên tiếp: lần này app tự"
                    + " mở không có \"Tra tệp nhanh\" (libagvnfastdir.so) để thử; không lên hình thì lần sau bật lại";
            else if (safe && "silent".equals(next[0])) note = "Ở lần mở trước Wine bị treo khi có \"Tra tệp nhanh\""
                    + " (libagvnfastdir.so): lần này mở không có nó";
            else if (safe && !"1".equals(next[2])) note = "Trên máy này một game từng chỉ lên hình khi không có \"Tra tệp"
                    + " nhanh\" (libagvnfastdir.so): mọi game mở như vậy";
            else if (safe) note = "Game này từng chỉ lên hình khi không có \"Tra tệp nhanh\" (libagvnfastdir.so): app mở như vậy";
            else if (next[0].startsWith("no") && trial(was)) note = "Lần mở thử không có \"Tra tệp nhanh\" cũng không"
                    + " lên hình: bật lại, không thử nữa";
        } catch (RuntimeException e) {
            android.util.Log.w("AGVN", "safe start not decided", e);
        }
    }

    /**
     * Wine hung in this start, with the library in ({@link AgvnSilentStart}): true when the game is to start again without
     * it. Not when it did not come up without it either, so the app never ends a start of the same game over and over.
     */
    static boolean hung(android.content.Context context, Shortcut s) {
        try {
            if (retesting) { // the new library's one start here: it is off again, for every game
                androidx.preference.PreferenceManager.getDefaultSharedPreferences(context).edit()
                        .putString(PREF_RETEST, "bad:" + LIB).apply();
            } else {
                String state = afterHang(s.getExtra(EXTRA_STATE));
                if (state == null) return false;
                s.putExtra(EXTRA_STATE, state);
            }
            s.putExtra(EXTRA_PENDING, null); // the app ends this start itself: no miss to count
            s.putExtra(EXTRA_MISSES, null);
            s.saveData();
            return true;
        } catch (RuntimeException e) {
            android.util.Log.w("AGVN", "hung start not noted", e);
            return false;
        }
    }

    /** The game shows frames (AgvnStartupProgress): this start came up; a trial that came up is kept. */
    static void up(android.content.Context context, Shortcut s) {
        if (s == null) return;
        try {
            android.content.SharedPreferences prefs = context == null ? null
                    : androidx.preference.PreferenceManager.getDefaultSharedPreferences(context);
            boolean retested = prefs != null && retesting; // not by the preference: a trial may start while it is "try:3"
            boolean trial = !retested && trial(s.getExtra(EXTRA_STATE));
            // a trial that came up was against the library as it is now: it gets no second start here
            if (trial && prefs != null) {
                prefs.edit().putBoolean(PREF_PHONE, true).putString(PREF_RETEST, "bad:" + LIB).apply();
            }
            if (retested) {
                prefs.edit().putString(PREF_RETEST, "ok:" + LIB).remove(PREF_PHONE).apply();
                if ("keep".equals(s.getExtra(EXTRA_STATE))) s.putExtra(EXTRA_STATE, null);
                AgvnSessionLog.event("Game lên hình với \"Tra tệp nhanh\" bản mới trên máy từng kẹt với bản cũ: bật"
                        + " lại cho mọi game. Hãy gửi nhật ký cho AGVN");
            }
            if (trial) s.putExtra(EXTRA_STATE, "keep");
            s.putExtra(EXTRA_PENDING, null);
            s.putExtra(EXTRA_MISSES, null);
            s.saveData();
            if (trial) AgvnSessionLog.event("Game lên hình khi mở không có \"Tra tệp nhanh\" (libagvnfastdir.so), sau các lần"
                    + " không lên: từ nay mọi game trên máy này mở như vậy. Hãy gửi nhật ký cho AGVN");
        } catch (RuntimeException e) {
            android.util.Log.w("AGVN", "safe start not noted", e);
        }
    }

    private static int number(String value) {
        try {
            return Math.max(0, Integer.parseInt(value.trim()));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** The line for the session's events, once; null when the start is an ordinary one. */
    static String takeNote() {
        String n = note;
        note = null;
        return n;
    }
}
