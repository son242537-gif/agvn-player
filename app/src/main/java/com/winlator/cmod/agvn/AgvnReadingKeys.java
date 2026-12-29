/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;

/**
 * "Lưu", "Tải" and "Tự chạy": keys the app adds to the column of keys a visual novel is read with, in a "Chạy nhẹ"
 * game whose engine has them: Ren'Py's quick save, quick load and auto-forward, RPG Maker MV/MZ's save and load
 * screens. One thumb works the whole column, and [⇄] of the bar at the top puts it at the other side of the screen
 * ({@link #flip}). A key set with an arrow pad is for walking: it stays as it is. The bindings are no keys of a
 * keyboard: {@link AgvnLightTools} takes them out before the runner's keys, the runner does them
 * ({@link AgvnLightTools.Host#read}) and answers ({@link #said}). UI thread; the static methods are pure Java.
 */
final class AgvnReadingKeys {
    static final String SAVE = "AGVN_SAVE", LOAD = "AGVN_LOAD", AUTO = "AGVN_AUTO";
    static final String[] KEYS = {SAVE, LOAD, AUTO};
    /** x, y and size in the column of controls-vn.icp: above its first key, and "Tự chạy" below "Tiếp", at the thumb. */
    private static final float[][] PLACES = {{0.95f, 0.05f, 0.7f}, {0.95f, 0.13f, 0.7f}, {0.94f, 0.94f, 0.9f}};

    private final AgvnLightTools tools;
    private final String[] labels;

    AgvnReadingKeys(AgvnLightTools tools) {
        this.tools = tools;
        labels = new String[]{tools.activity.getString(R.string.agvn_nc_key_save),
                tools.activity.getString(R.string.agvn_nc_key_load), tools.activity.getString(R.string.agvn_nc_key_auto)};
    }

    /** As the game starts: at every start, or once to the player's {@code own} keys ({@link AgvnFastForward#adds}). */
    void start(boolean own) {
        boolean offered = tools.prefs.readingOffered(tools.game);
        if (AgvnFastForward.adds(own, offered) && add(tools.layout) && own) {
            tools.prefs.setLayout(tools.game, tools.layout.toJson(), tools.prefs.layoutBase(tools.game));
        }
        if (!offered) tools.prefs.setReadingOffered(tools.game);
    }

    boolean add(AgvnLightLayout layout) {
        return add(layout, labels);
    }

    /**
     * What the engine says of {@code key}: "on" and "off" as "Tự chạy" starts and ends, also by the game's own button;
     * "no" when the game cannot do it now; "none" when nothing was saved yet.
     */
    void said(String key, String word) {
        if (key.equals(AUTO)) tools.keys.light(AUTO, word.equals("on"));
        else if (word.equals("none")) AppUtils.showToast(tools.activity, R.string.agvn_nc_read_none);
        else if (word.equals("no"))
            AppUtils.showToast(tools.activity, key.equals(SAVE) ? R.string.agvn_nc_read_no_save : R.string.agvn_nc_read_no_load);
    }

    static boolean is(String binding) {
        for (String key : KEYS) if (key.equals(binding)) return true;
        return false;
    }

    /** Keys to read with: some, and no arrow pad among them. */
    static boolean column(AgvnLightLayout layout) {
        for (AgvnLightLayout.Element e : layout.elements) if (e.pad) return false;
        return !layout.elements.isEmpty();
    }

    /** Adds the keys {@code layout} has not, each where nothing else is; true when it added one. */
    static boolean add(AgvnLightLayout layout, String[] labels) {
        if (!column(layout)) return false;
        int had = layout.elements.size();
        for (int i = 0; i < KEYS.length; i++) {
            AgvnLightLayout.Element key = AgvnLightLayout.Element.button(labels[i], KEYS[i]);
            key.x = PLACES[i][0];
            key.y = PLACES[i][1];
            key.scale = PLACES[i][2];
            if (fits(layout, key)) layout.elements.add(key);
        }
        return layout.elements.size() > had;
    }

    /** No key of {@code layout} does the same as {@code key}, or is drawn where it would be (on a 20:9 screen). */
    private static boolean fits(AgvnLightLayout layout, AgvnLightLayout.Element key) {
        float unit = AgvnLightGeometry.unit(2400);
        for (AgvnLightLayout.Element e : layout.elements) {
            for (String b : e.bindings) if (key.bindings[0].equals(b)) return false;
            float apart = AgvnLightGeometry.halfWidth(e, unit) + AgvnLightGeometry.halfWidth(key, unit);
            float above = AgvnLightGeometry.halfHeight(e, unit) + AgvnLightGeometry.halfHeight(key, unit);
            if (Math.abs(e.x - key.x) * 2400 < apart && Math.abs(e.y - key.y) * 1080 < above) return false;
        }
        return true;
    }

    /** [⇄]: every key to the same place at the other side. */
    static void flip(AgvnLightLayout layout) {
        for (AgvnLightLayout.Element e : layout.elements) e.x = 1 - e.x;
    }
}
