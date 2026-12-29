/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Puts another profile on a game in the library, and back. Only what the former profile had given and the player left
 * as it was changes ({@link AgvnReimport#changes}), and how the game runs with it; variables, arguments and language
 * follow the profile's copy at the next start ({@link AgvnProfileEnv}). What was there is kept with the game's state
 * ({@link AgvnGoodConfig}), which goes where the game goes.
 */
final class AgvnProfileSwitch {
    /** In the game's state: the profile it was asked about; what changed, from and to; the former profile's file. */
    static final String ASKED = "profile.asked", WAS = "profile.was.", IS = "profile.is.", COPY = "profile.copy";
    /** In the game's state: it has run well with the other profile ({@link AgvnGoodConfig#setGood}). */
    static final String WELL = "profile.well";

    private AgvnProfileSwitch() {}

    /** What a profile sets, apart from what it calls the game and the exe it starts. */
    static String content(AgvnProfile p) {
        JsonObject o = JsonParser.parseString(p.toJson()).getAsJsonObject();
        for (String key : new String[]{"schemaVersion", "name", "exe", "simulatedTouchscreen"}) o.remove(key);
        o.addProperty("simulatedTouchscreen", p.isSimulatedTouchscreen());
        return o.toString();
    }

    /** {@code s} from its profile to {@code p}; {@code state} then holds the way back, for the caller to save. */
    static void to(Shortcut s, AgvnProfile p, Properties state, DeviceTierRules rules) {
        AgvnProfile old = AgvnQuality.profileOf(s);
        Map<String, String> extras = AgvnReimport.extras(s.file);
        Map<String, String> changes = AgvnReimport.changes(extras, given(extras, old, rules, s), given(extras, p, rules, s));
        File copy = new File(s.getExtra(AgvnGameImporter.EXTRA_PROFILE_PATH));
        remember(state, extras, changes, copy.isFile() ? FileUtils.readString(copy) : null);
        put(s, moved(changes, extras));
        p.name = s.name;
        if (old.exe != null && !old.exe.trim().isEmpty()) p.exe = old.exe; // the exe this entry was added for
        copy.getParentFile().mkdirs();
        FileUtils.writeString(copy, p.toJson());
        Log.i("AGVN", s.name + ": another profile, changed " + changes);
    }

    /** {@link AgvnReimport#given}, and how the profile makes the game run ({@link AgvnGameImporter#applyProfile}). */
    private static Map<String, String> given(Map<String, String> extras, AgvnProfile p, DeviceTierRules rules, Shortcut s) {
        Map<String, String> out = AgvnReimport.given(extras, p, rules);
        AgvnRunMode.Light light = AgvnRunMode.atImport(p, AgvnRunMode.engine(extras.get(AgvnGameImporter.EXTRA_ENGINE)),
                new File(s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR)), AgvnGameVersions.exeOf(s), null);
        if (light != null) out.put(AgvnHtmlGame.EXTRA_RUNNER, light.runner);
        if (light != null && light.index != null) out.put(AgvnHtmlGame.EXTRA_INDEX, light.index);
        return out;
    }

    /**
     * {@code changes} of a game with {@code extras}, and its page's saves go with it when they change the way it runs
     * ({@link AgvnPageSaveMove}): the page they are found by stays, also where only Windows is left.
     */
    static Map<String, String> moved(Map<String, String> changes, Map<String, String> extras) {
        if ("".equals(changes.get(AgvnHtmlGame.EXTRA_INDEX))) changes.remove(AgvnHtmlGame.EXTRA_INDEX);
        String was = extras.getOrDefault(AgvnHtmlGame.EXTRA_RUNNER, ""), is = changes.getOrDefault(AgvnHtmlGame.EXTRA_RUNNER, was);
        String mark = AgvnRepairEnd.wayBack(extras.getOrDefault(AgvnPageSaveMove.EXTRA, ""), was, is);
        changes.put(AgvnPageSaveMove.EXTRA, mark != null ? mark : "");
        return changes;
    }

    private static void put(Shortcut s, Map<String, String> extras) {
        for (Map.Entry<String, String> e : extras.entrySet()) s.putExtra(e.getKey(), e.getValue().isEmpty() ? null : e.getValue());
        s.saveData();
    }

    /** Keeps in {@code state} how to go back: {@code extras} before {@code changes}, and the former profile's JSON. */
    static void remember(Properties state, Map<String, String> extras, Map<String, String> changes, String copy) {
        forget(state);
        state.setProperty(COPY, copy != null ? copy : "");
        for (Map.Entry<String, String> e : changes.entrySet()) {
            state.setProperty(WAS + e.getKey(), extras.getOrDefault(e.getKey(), ""));
            state.setProperty(IS + e.getKey(), e.getValue());
        }
    }

    private static void forget(Properties state) {
        for (String key : state.stringPropertyNames())
            if (key.startsWith(WAS) || key.startsWith(IS) || key.equals(COPY) || key.equals(WELL)) state.remove(key);
    }

    static boolean canGoBack(Properties state) {
        return state.containsKey(COPY);
    }

    static boolean ranWell(Properties state) {
        return state.containsKey(WELL);
    }

    /** The settings that go back: each one the other profile changed and nobody has since ({@code extras}: now). */
    static Map<String, String> back(Properties state, Map<String, String> extras) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String name : state.stringPropertyNames()) {
            String key = name.startsWith(WAS) ? name.substring(WAS.length()) : null;
            if (key != null && extras.getOrDefault(key, "").equals(state.getProperty(IS + key))) out.put(key, state.getProperty(name));
        }
        return out;
    }

    /** {@code s} back on its former profile, once; the caller saves {@code state}. */
    static void back(Shortcut s, Properties state) {
        String copy = state.getProperty(COPY, "");
        Map<String, String> extras = AgvnReimport.extras(s.file);
        put(s, moved(back(state, extras), extras));
        if (!copy.isEmpty()) FileUtils.writeString(new File(s.getExtra(AgvnGameImporter.EXTRA_PROFILE_PATH)), copy);
        forget(state);
    }
}
