/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * The text of "Chia sẻ cấu hình" ({@link AgvnConfigShare#compose}) read again, and what it changes on the game of the phone
 * that got it: only settings and values the app knows ({@link AgvnConfigRules}), and none of the friend's phone
 * ({@link AgvnWholeGame#PHONE}) when this one has another GPU. A setting the text does not name stays as it is. The way back
 * is kept with the game's state ({@link AgvnGoodConfig}), which goes where the game goes. Pure Java.
 */
final class AgvnConfigRead {
    private static final String WAS = "share.was.", IS = "share.is.";

    String game = "", engine = "", runner = "", gpu = "", wine = "";
    /** The key set the friend made, or null; whether the text says there is one that is not in it. */
    String keys;
    boolean keysMissing;
    private final Map<String, String> own = new LinkedHashMap<>(), container = new LinkedHashMap<>();

    /** What the text does to a game: the settings it gets ("" for one that goes), and what was not taken. */
    static final class Changes {
        final Map<String, String> settings = new LinkedHashMap<>();
        final List<String> left = new ArrayList<>();
        /** Settings of the friend's phone, which has another GPU. */
        int phone;
    }

    private AgvnConfigRead() {}

    /** Null when {@code text} is not from "Chia sẻ cấu hình". Words a chat app put around it are no matter. */
    static AgvnConfigRead of(String text) {
        AgvnConfigRead read = null;
        String part = "";
        for (String line : Normalizer.normalize(text, Normalizer.Form.NFC).split("[\\r\\n]+")) {
            line = line.trim();
            if (line.endsWith(AgvnConfigShare.HEAD)) {
                read = new AgvnConfigRead();
                part = "";
            } else if (read == null) {
                continue;
            } else if (line.startsWith("[") && line.endsWith("]")) {
                part = line;
            } else if (part.isEmpty()) {
                if (line.startsWith(AgvnConfigShare.GAME)) read.game = line.substring(AgvnConfigShare.GAME.length()).trim();
                if (line.startsWith(AgvnConfigShare.ENGINE)) read.engine = line.substring(AgvnConfigShare.ENGINE.length()).trim();
                if (line.startsWith(AgvnConfigShare.RUNNER)) read.runner = line.substring(AgvnConfigShare.RUNNER.length()).trim();
            } else if (part.equals(AgvnConfigShare.PHONE)) {
                if (line.startsWith(AgvnConfigShare.GPU)) read.gpu = line.substring(AgvnConfigShare.GPU.length()).trim();
            } else {
                read.setting(part, line);
            }
        }
        if (read == null || read.own.isEmpty() && read.container.isEmpty() && read.keys == null) return null;
        int pick = read.pick();
        read.keysMissing = read.keys == null && pick > 0 && !AgvnControlsFork.isReservedId(pick);
        return read;
    }

    private void setting(String part, String line) {
        int eq = line.indexOf('=');
        if (eq <= 0) return;
        String key = line.substring(0, eq), value = line.substring(eq + 1);
        if (part.equals(AgvnConfigShare.OWN)) own.put(key, value);
        else if (part.equals(AgvnConfigShare.CONTAINER) && key.equals("wineVersion")) wine = value;
        else if (part.equals(AgvnConfigShare.CONTAINER)) container.put(key, value);
        else if (part.equals(AgvnConfigShare.KEYS)) keys = AgvnKeySetCheck.known(value); // null when it was cut on its way
    }

    private int pick() {
        return AgvnLightPick.picked(own.get(AgvnLayouts.EXTRA_PROFILE), own.get(AgvnLayouts.EXTRA_AUTO));
    }

    /**
     * {@code extras}: the game's settings now; {@code here}: its environment's. {@code light}: it runs with "Chạy nhẹ" here,
     * where the friend's environment decides nothing. Nor does it for another GPU: the app set it up for his.
     */
    Changes changes(Map<String, String> extras, Map<String, String> here, boolean sameGpu, boolean light) {
        Changes out = new Changes();
        Map<String, String> theirs = new LinkedHashMap<>(own);
        if (!light && sameGpu) for (Map.Entry<String, String> e : container.entrySet())
            if (!e.getKey().equals("envVars")) theirs.putIfAbsent(e.getKey(), e.getValue()); // the environment's own, on both phones
        for (Map.Entry<String, String> e : theirs.entrySet()) {
            String key = e.getKey(), now = extras.getOrDefault(key, "");
            if (AgvnReimport.PLAYER.contains(key) && !AgvnConfigRules.known(key)) continue; // of the friend, or of his folder
            if (now.isEmpty() && !key.equals("envVars")) now = here.getOrDefault(key, "");
            List<String> left = new ArrayList<>();
            String to = AgvnConfigRules.clean(key, e.getValue(), now, sameGpu, left);
            if (!sameGpu && AgvnWholeGame.PHONE.contains(key)) {
                if (to != null && !to.equals(now)) out.phone++;
                continue;
            }
            out.left.addAll(left);
            if (to != null && !to.equals(now)) out.settings.put(key, to);
        }
        if (out.settings.containsKey("screenSize")) { // checked again on the new screen; the step it is of, or none
            if (extras.containsKey(AgvnScreenFit.EXTRA_FIT)) out.settings.put(AgvnScreenFit.EXTRA_FIT, "");
            if (extras.containsKey(AgvnQuality.EXTRA_QUALITY) && !own.containsKey(AgvnQuality.EXTRA_QUALITY))
                out.settings.put(AgvnQuality.EXTRA_QUALITY, "");
        }
        int pick = pick();
        String set = own.getOrDefault(AgvnLayouts.EXTRA_PROFILE, "").trim();
        if (keys == null && (pick == AgvnLightPick.OFF || pick > 0 && AgvnLayouts.isAgvnId(set)) && !set.equals(extras.get(AgvnLayouts.EXTRA_PROFILE))) {
            out.settings.put(AgvnLayouts.EXTRA_PROFILE, set);
            out.settings.put(AgvnLayouts.EXTRA_AUTO, "");
        }
        return out;
    }

    /** Keeps in {@code state} how to go back from the settings {@code now} to {@code was}, in place of an older way. */
    static void remember(Properties state, Map<String, String> was, Map<String, String> now) {
        forget(state);
        Map<String, String> all = new LinkedHashMap<>(was);
        all.putAll(now);
        for (String key : all.keySet()) {
            String from = was.getOrDefault(key, ""), to = now.getOrDefault(key, "");
            if (from.equals(to)) continue;
            state.setProperty(WAS + key, from);
            state.setProperty(IS + key, to);
        }
    }

    static boolean canGoBack(Properties state) {
        for (String key : state.stringPropertyNames()) if (key.startsWith(WAS)) return true;
        return false;
    }

    /** The settings that go back: each one the text changed and nobody has since ({@code extras}: now). */
    static Map<String, String> back(Properties state, Map<String, String> extras) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String name : state.stringPropertyNames()) {
            String key = name.startsWith(WAS) ? name.substring(WAS.length()) : null;
            if (key != null && extras.getOrDefault(key, "").equals(state.getProperty(IS + key))) out.put(key, state.getProperty(name));
        }
        return out;
    }

    static void forget(Properties state) {
        for (String key : state.stringPropertyNames()) if (key.startsWith(WAS) || key.startsWith(IS)) state.remove(key);
    }
}
