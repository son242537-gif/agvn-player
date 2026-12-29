/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * The fixes the app saw failing on a game: with one on, a game that had run closed by itself or crashed within a minute
 * ({@link AgvnRepairEnd#endedTooSoon}). The fixes tried are forgotten after each session that went well
 * ({@link AgvnGoodConfig#setGood}), so once the settings were back, the bar over a slow game or the question after a
 * frozen one could offer the very change that had ended the game, as DXVK 2.3.1 did every start of Av Director Life
 * (15/10/2026). A warning leaves such a fix out ({@link AgvnFixes#applicable}) on the app version that saw it; "Tự sửa
 * lỗi" in the game's menu, which the player opens for it, still tries it. Kept with the game's doctor state. Pure Java.
 */
final class AgvnFailedFix {
    /** The fix put on last and the settings it changed, until a session ran with it. */
    private static final String ON = "fixOn", SET = "fixOn.";
    /** The game's last session ended too soon; "failed." + a fix: the app version that saw it fail. */
    private static final String SOON = "endedSoon", FAILED = "failed.";

    private AgvnFailedFix() {}

    /** {@code fix} was put on the game: its settings {@code was} are {@code now}. */
    static void putOn(Properties state, AgvnFixes.Fix fix, Map<String, String> was, Map<String, String> now) {
        forget(state);
        List<String> changed = AgvnGoodConfig.changed(was, now);
        if (changed.isEmpty()) return; // another Wine or "Chạy nhẹ": a session's settings do not tell that it was on
        state.setProperty(ON, key(fix));
        for (String key : changed) state.setProperty(SET + key, now.containsKey(key) ? now.get(key) : "");
    }

    /**
     * A session ended that ran with the settings {@code ran}, {@code tooSoon} or not: the fix put on last failed when it
     * was on and the session before did not end so. True when {@code state} changed.
     */
    static boolean ended(Properties state, Map<String, String> ran, boolean tooSoon, long app) {
        boolean before = "1".equals(state.getProperty(SOON)), on = ranWith(state, ran) != null;
        if (on && tooSoon && !before) state.setProperty(FAILED + state.getProperty(ON), String.valueOf(app));
        if (on) forget(state);
        if (tooSoon) state.setProperty(SOON, "1");
        else state.remove(SOON);
        return on || tooSoon != before;
    }

    /** The fix put on last ({@link #key}) when a session with the settings {@code ran} had it on; else null. */
    static String ranWith(Properties state, Map<String, String> ran) {
        for (String key : AgvnGoodConfig.KEYS) {
            String set = state.getProperty(SET + key);
            if (set != null && !set.equals(ran.containsKey(key) ? ran.get(key) : "")) return null; // it ran without it
        }
        return state.getProperty(ON);
    }

    /** True when the app of version {@code app} saw {@code fix} fail on this game. */
    static boolean failed(Properties state, AgvnFixes.Fix fix, long app) {
        return String.valueOf(app).equals(state.getProperty(FAILED + key(fix)));
    }

    /** {@code fix}, or null when a warning leaves it out: tried since the last good run, or seen ending the game. */
    static AgvnFixes.Fix untried(Properties state, AgvnFixes.Fix fix, long app) {
        return fix == null || AgvnGoodConfig.tried(state).contains(fix.id) || failed(state, fix, app) ? null : fix;
    }

    /** The game's screen changed to {@code size} by a bar ({@link AgvnScreenFit#resize}), watched as a fix is. */
    static AgvnFixes.Fix screen(String size) {
        return new AgvnFixes.Fix("screen", "", size);
    }

    private static void forget(Properties state) {
        state.remove(ON);
        for (String key : AgvnGoodConfig.KEYS) state.remove(SET + key);
    }

    /** A fix is what it sets: another DXVK version or Đồ họa step under the same id is another fix. */
    private static String key(AgvnFixes.Fix fix) {
        return key(fix.id, fix.to);
    }

    static String key(String id, String to) {
        return id + "=" + (to != null ? to : "");
    }
}
