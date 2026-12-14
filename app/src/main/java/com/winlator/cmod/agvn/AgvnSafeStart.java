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
 * library. What in the library stops Wine on those phones is not known yet ({@link AgvnSilentStart} will say where).
 */
public final class AgvnSafeStart {
    /** "1" from a launch until the game shows frames: still there at the next launch, that start did not come up. */
    static final String EXTRA_PENDING = "agvnStartPending";
    /** Starts in a row that did not come up. */
    static final String EXTRA_MISSES = "agvnStartMisses";
    /** "" (never tried), "try" (this start is the trial), "keep" (it helped), "no" (it did not). */
    static final String EXTRA_STATE = "agvnSafeStart";
    static final int MISSES = 2;
    /** App preference, true once a trial came up on this phone: every game starts without the library. */
    public static final String PREF_PHONE = "agvn_fastdir_off_phone";
    private static volatile String note;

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
            case "no":
                return new String[]{"no", String.valueOf(now), "0"};
            default:
                return now >= MISSES ? new String[]{"try", String.valueOf(now), "1"} : new String[]{"", String.valueOf(now), "0"};
        }
    }

    /** True when this start runs without the library: by the game's own state, or by the phone's. */
    static boolean without(String[] next, boolean phoneOff) {
        return "1".equals(next[2]) || phoneOff && !"no".equals(next[0]);
    }

    /** Before the game's environment is made (XServerDisplayActivity), ahead of {@link AgvnFastDir#apply}. Never throws. */
    public static void atLaunch(android.content.Context context, Shortcut s, EnvVars env) {
        note = null;
        if (s == null) return;
        try {
            boolean phoneOff = context != null && androidx.preference.PreferenceManager
                    .getDefaultSharedPreferences(context).getBoolean(PREF_PHONE, false);
            String was = s.getExtra(EXTRA_STATE);
            String[] next = next(was, number(s.getExtra(EXTRA_MISSES)), "1".equals(s.getExtra(EXTRA_PENDING)));
            s.putExtra(EXTRA_STATE, next[0].isEmpty() ? null : next[0]);
            s.putExtra(EXTRA_MISSES, "0".equals(next[1]) ? null : next[1]);
            s.putExtra(EXTRA_PENDING, "1");
            s.saveData();
            boolean safe = without(next, phoneOff) && !env.has(AgvnFastDir.ENV);
            if (safe) env.put(AgvnFastDir.ENV, "0");
            if (safe && "try".equals(next[0])) note = "Game không lên hình " + next[1] + " lần mở liên tiếp: lần này app tự"
                    + " mở không có \"Tra tệp nhanh\" (libagvnfastdir.so) để thử; không lên hình thì lần sau bật lại";
            else if (safe && !"1".equals(next[2])) note = "Trên máy này một game từng chỉ lên hình khi không có \"Tra tệp"
                    + " nhanh\" (libagvnfastdir.so): mọi game mở như vậy";
            else if (safe) note = "Game này từng chỉ lên hình khi không có \"Tra tệp nhanh\" (libagvnfastdir.so): app mở như vậy";
            else if ("no".equals(next[0]) && "try".equals(was)) note = "Lần mở thử không có \"Tra tệp nhanh\" cũng không"
                    + " lên hình: bật lại, không thử nữa";
        } catch (RuntimeException e) {
            android.util.Log.w("AGVN", "safe start not decided", e);
        }
    }

    /** The game shows frames (AgvnStartupProgress): this start came up; a trial that came up is kept. */
    static void up(android.content.Context context, Shortcut s) {
        if (s == null) return;
        try {
            boolean trial = "try".equals(s.getExtra(EXTRA_STATE));
            if (trial && context != null) androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
                    .edit().putBoolean(PREF_PHONE, true).apply();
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
