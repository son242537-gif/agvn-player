/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;

import com.winlator.cmod.container.Shortcut;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * "Tự sửa lỗi" for what the player sees and the app cannot tell from a log (hình chập chờn, đốm đen, chữ lỗi...): the
 * player picks it (game-problems.json, "reported"), and the app tries its fixes one at a time, each with a new start of
 * the game, then asks whether it is gone ({@link AgvnRepairAsk}, or the library's {@link AgvnRepairDialog}). Gone: the
 * fix stays and these settings become the game's good ones. Not gone: the game's settings go back to what they were
 * before the first try and the next fix is tried; when none is left they stay as before and "Gửi nhật ký" is offered.
 * Kept per game with the doctor's state ({@link AgvnGoodConfig}). Only that game changes, and only once reported.
 */
final class AgvnRepair {
    static final String PREFIX = "report", SYMPTOM = "report", TRYING = "report.trying", LABEL = "report.label",
            TRIED = "report.tried", HAS_BEFORE = "report.before", BEFORE = "report.before.", AT = "report.at",
            TO = "report.to";
    /** The library asked about the fix on trial once ({@link AgvnRepairAsk#leave}). */
    static final String ASKED = "report.asked";
    /** The app tries this fix by itself, for a problem no player reported ({@link AgvnAutoFix}): the settings with it. */
    static final String AUTO = "report.auto";
    /**
     * Settings the fixes change besides AgvnGoodConfig.KEYS: Đồ họa's texture pool, tier and FPS preset, Unity's own
     * quality, the runner of a "Chạy nhẹ" game, RPG Maker's frame skip, Godot for Android's renderer and touches as a
     * real mouse, the 64-bit exe, the main exe, .NET's Vietnamese text (AgvnMlangFix) and the
     * libraries taken from an installer in the game's folder (AgvnRuntimeFiles) and the app's
     * fonts (AgvnFontConfig). They go back too.
     */
    static final List<String> MORE_KEYS = Collections.unmodifiableList(Arrays.asList(
            AgvnGameImporter.EXTRA_TEXTURE_POOL, AgvnGameImporter.EXTRA_TIER, "graphicsFpsPreset",
            AgvnUnityQuality.EXTRA_OWN, AgvnHtmlGame.EXTRA_RUNNER, AgvnRgssFiles.EXTRA_FRAME_SKIP,
            AgvnGodotLight.EXTRA_RENDERER, AgvnRawMouse.EXTRA, AgvnExe64.EXTRA, AgvnExeMain.EXTRA,
            AgvnMlangFix.EXTRA, AgvnRuntimeFiles.EXTRA, AgvnFontConfig.EXTRA));

    private AgvnRepair() {}

    static List<String> keys() {
        List<String> keys = new ArrayList<>(AgvnGoodConfig.KEYS);
        keys.addAll(AgvnGoodConfig.IN_GAME);
        keys.addAll(MORE_KEYS);
        return keys;
    }

    /** The game's settings the fixes may change, as they are now; left out as {@link AgvnGoodConfig#snapshot} does. */
    static Map<String, String> snapshot(Shortcut s) {
        Map<String, String> now = AgvnGoodConfig.snapshot(s);
        for (String key : MORE_KEYS) {
            String value = s.getExtra(key);
            if (!value.isEmpty()) now.put(key, value);
        }
        return now;
    }

    /**
     * Puts {@code before} back on the game: each setting it had, and none it did not. One that a trial begun before an
     * update does not know stays ({@link AgvnGoodConfig#knows}). The caller saves.
     */
    static void restore(Shortcut s, Map<String, String> before) {
        restore(s::putExtra, before);
    }

    static void restore(BiConsumer<String, String> put, Map<String, String> before) {
        for (String key : keys())
            if (MORE_KEYS.contains(key) || AgvnGoodConfig.knows(before, key)) put.accept(key, AgvnGoodConfig.own(before, key));
    }

    static String symptom(Properties state) {
        return state.getProperty(SYMPTOM, "");
    }

    /** The fix being tried, "" when none; its words as the player saw them ({@link #label}). */
    static String trying(Properties state) {
        return state.getProperty(TRYING, "");
    }

    static String label(Properties state) {
        return state.getProperty(LABEL, "");
    }

    static Set<String> tried(Properties state) {
        Set<String> tried = new LinkedHashSet<>();
        for (String id : state.getProperty(TRIED, "").split(",")) if (!id.isEmpty()) tried.add(id);
        return tried;
    }

    /**
     * The game has started since the fix on trial was put on ({@code lastRunAt}: the shortcut's, stamped at each
     * start), so the player can tell whether it helped. Before that, "Vẫn còn lỗi" would drop a fix nobody tried. A
     * trial begun before 0.1.27 has no time: asked as before.
     */
    static boolean ran(Properties state, String lastRunAt) {
        long at = number(state.getProperty(AT));
        return at <= 0 || number(lastRunAt) >= at;
    }

    private static long number(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static Map<String, String> before(Properties state) {
        Map<String, String> before = new LinkedHashMap<>();
        for (String key : keys()) {
            String value = state.getProperty(BEFORE + key);
            if (value != null) before.put(key, value);
        }
        return before;
    }

    /**
     * The player reports {@code symptom}: the settings {@code now} are kept to go back to. The same symptom again goes
     * on where it was (the fixes tried; with a fix on trial, its settings before too); another one starts afresh. With
     * no fix on trial the game has no fix of the report on it, so {@code now} are its settings to go back to: the old
     * ones were kept, and "Vẫn còn lỗi" then undid what the player had set in "Cấu hình" in between (audit of
     * 20/11/2026).
     */
    static void begin(Properties state, String symptom, Map<String, String> now) {
        boolean goesOn = symptom.equals(symptom(state)) && state.containsKey(HAS_BEFORE);
        if (goesOn && !trying(state).isEmpty()) return;
        if (goesOn) for (String key : keys()) state.remove(BEFORE + key);
        else clear(state);
        state.setProperty(SYMPTOM, symptom);
        state.setProperty(HAS_BEFORE, "1");
        for (Map.Entry<String, String> e : now.entrySet()) state.setProperty(BEFORE + e.getKey(), e.getValue());
    }

    /** {@code fix} is on the game now, to be asked about once the game has run with it ({@link #ran}). */
    static void trying(Properties state, AgvnFixes.Fix fix) {
        state.setProperty(TRYING, fix.id);
        state.setProperty(LABEL, fix.label);
        state.setProperty(TO, fix.to != null ? fix.to : ""); // what it sets: did a start have it (AgvnRepairCheck)
        state.setProperty(AT, String.valueOf(System.currentTimeMillis()));
        state.remove(ASKED);
        state.remove(AUTO);
        AgvnTuneRules.forget(state);
        Set<String> tried = tried(state);
        tried.add(fix.id);
        state.setProperty(TRIED, String.join(",", tried));
    }

    /** No fix on trial any more; the report goes on (its settings before, the fixes tried, that one too). */
    static void stopTrying(Properties state) {
        for (String key : new String[]{TRYING, LABEL, AT, TO, ASKED, AUTO}) state.remove(key);
        AgvnTuneRules.forget(state);
    }

    /** Forgets the report: what was tried and the settings before it. */
    static void clear(Properties state) {
        for (String key : state.stringPropertyNames()) {
            if (key.equals(PREFIX) || key.startsWith(PREFIX + ".")) state.remove(key);
        }
    }

    /** True when a fix is on trial for another symptom than {@code symptom}. */
    static boolean otherOnTrial(Properties state, String symptom) {
        return !trying(state).isEmpty() && !symptom.equals(symptom(state));
    }

    /** The player picks another problem while a fix is on trial: the settings go back, the report is forgotten. */
    static void abandon(Context a, Shortcut s) {
        Properties state = AgvnGoodConfig.load(a, s);
        AgvnRepairEnd.goBack(s, state);
        s.saveData();
        clear(state);
        AgvnGoodConfig.save(a, s, state);
    }

    /** The fixes that change the game and were not tried for {@code finding}'s symptom yet, in the catalog's order. */
    static List<AgvnFixes.Fix> left(Activity a, Shortcut s, AgvnProblemCatalog.Finding finding, Properties state) {
        Set<String> tried = finding.id().equals(symptom(state)) ? tried(state) : Collections.emptySet();
        List<AgvnFixes.Fix> left = new ArrayList<>();
        for (AgvnFixes.Fix fix : AgvnFixes.applicable(a, s, finding, tried, state)) {
            if (fix.changesGame() && !fix.id.equals(AgvnStartHang.FIX)) left.add(fix); // a new start alone changes nothing
        }
        return left;
    }

    /** Starts trying {@code fix} for {@code finding}: false when it could not be put on the game. */
    static boolean start(Activity a, Shortcut s, AgvnProblemCatalog.Finding finding, AgvnFixes.Fix fix) {
        Properties state = AgvnGoodConfig.load(a, s);
        if (AgvnAutoFix.helped(state)) clear(state); // the fix that got this game going stays under the new one
        if (otherOnTrial(state, finding.id())) { // not asked about any more: it goes back first, as the dialog does,
            abandon(a, s); // else it stayed on the game for good (the black-screen bar's fix over a report's trial)
            state = AgvnGoodConfig.load(a, s);
        }
        begin(state, finding.id(), snapshot(s));
        if (!AgvnFixApply.apply(a, s, fix, state)) return false;
        trying(state, fix);
        AgvnGoodConfig.save(a, s, state);
        AgvnSessionLog.event("Tự sửa lỗi: người chơi báo \"" + finding.title() + "\", thử: " + fix.id + " – " + fix.label);
        return true;
    }

    /** The player says the problem is gone: the fix stays, and the game's settings are its good ones. */
    static void fixed(Context a, Shortcut s) {
        Properties state = AgvnGoodConfig.load(a, s);
        AgvnFixMemory.trial(a, state, true);
        AgvnSessionLog.event("Tự sửa lỗi: hết lỗi nhờ " + trying(state) + " – " + label(state));
        clear(state);
        AgvnGoodConfig.setGood(state, AgvnGoodConfig.snapshot(s));
        AgvnGoodConfig.save(a, s, state);
    }

    /**
     * The player says the problem is still there: the settings go back to before the first try, then the next fix is
     * put on the game and returned; null when none is left (the report is then forgotten).
     */
    static AgvnFixes.Fix next(Activity a, Shortcut s) {
        Properties state = AgvnGoodConfig.load(a, s);
        AgvnFixMemory.trial(a, state, false);
        AgvnSessionLog.event("Tự sửa lỗi: vẫn còn lỗi với " + trying(state) + " – " + label(state)
                + ", trả cấu hình về như trước");
        AgvnRepairEnd.goBack(s, state);
        s.saveData();
        AgvnProblemCatalog.Finding f = AgvnDoctor.catalog(a).finding(symptom(state), AgvnGodotGame.params(s));
        for (AgvnFixes.Fix fix : f != null ? left(a, s, f, state) : Collections.<AgvnFixes.Fix>emptyList()) {
            if (!AgvnFixApply.apply(a, s, fix, state)) continue;
            trying(state, fix);
            AgvnGoodConfig.save(a, s, state);
            AgvnSessionLog.event("Tự sửa lỗi: thử tiếp " + fix.id + " – " + fix.label);
            return fix;
        }
        clear(state);
        AgvnGoodConfig.save(a, s, state);
        AgvnSessionLog.event("Tự sửa lỗi: đã thử hết cách trong app");
        return null;
    }
}
