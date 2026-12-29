/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.Properties;

/**
 * The "Chạy nhẹ" toolkit's settings, in files/agvn-light.properties: keys hidden per game, the keys' opacity and
 * vibration, the HUD, each game's own key set and the key profile it was made from, its speed of "Tua nhanh", how its
 * picture is enlarged, whether it is played upright, and the profile picked for each game when it last ran
 * ({@link AgvnLightPick}). A file rather than
 * SharedPreferences, because the Ren'Py and RPG Maker games run in processes of their own and SharedPreferences keeps
 * each process's first read. Pure Java.
 */
final class AgvnLightPrefs {
    /** As the Windows controls start (InputControlsView.DEFAULT_OVERLAY_OPACITY). */
    static final float DEFAULT_OPACITY = 0.85f, MIN_OPACITY = 0.15f;
    static final String FILE_NAME = "agvn-light.properties";

    private final File file;
    private final Properties props;

    AgvnLightPrefs(File dir) {
        file = new File(dir, FILE_NAME);
        props = AgvnPropsFile.load(file);
    }

    boolean keysHidden(String game) {
        return "1".equals(props.getProperty("hidden." + game));
    }

    void setKeysHidden(String game, boolean hidden) {
        if (hidden) props.setProperty("hidden." + game, "1");
        else props.remove("hidden." + game);
        save();
    }

    /** True when the player keeps this game's keys on the screen with a gamepad ({@link AgvnPadPlay}). */
    boolean padKeys(String game) {
        return "1".equals(props.getProperty("padKeys." + game));
    }

    void setPadKeys(String game, boolean keep) {
        if (keep) props.setProperty("padKeys." + game, "1");
        else props.remove("padKeys." + game);
        save();
    }

    /** True once "Tua nhanh" was added to this game's keys, or offered to keys the player arranged. */
    boolean fastOffered(String game) {
        return "1".equals(props.getProperty("fast." + game));
    }

    void setFastOffered(String game) {
        props.setProperty("fast." + game, "1");
        save();
    }

    /** As {@link #fastOffered}, for "Lưu", "Tải" and "Tự chạy" ({@link AgvnReadingKeys}). */
    boolean readingOffered(String game) {
        return "1".equals(props.getProperty("reading." + game));
    }

    void setReadingOffered(String game) {
        props.setProperty("reading." + game, "1");
        save();
    }

    /** How many times as fast "Tua nhanh" runs this game ({@link AgvnFastForward#speed}); 0: not picked yet. */
    int fastSpeed(String game) {
        return number(props.getProperty("fastSpeed." + game));
    }

    void setFastSpeed(String game, int speed) {
        props.setProperty("fastSpeed." + game, String.valueOf(speed));
        save();
    }

    /** "30 FPS, mát máy" ({@link AgvnLightCool}). */
    boolean cool(String game) {
        return "1".equals(props.getProperty("cool." + game));
    }

    void setCool(String game, boolean on) {
        if (on) props.setProperty("cool." + game, "1");
        else props.remove("cool." + game);
        save();
    }

    /** How mkxp-z enlarges this game's picture ({@link AgvnRgssScaling}). */
    int scaling(String game) {
        return AgvnRgssScaling.of(props.getProperty("scaling." + game));
    }

    void setScaling(String game, int mode) {
        props.setProperty("scaling." + game, String.valueOf(mode));
        save();
    }

    /** "Xoay dọc" ({@link AgvnUpright}). */
    boolean upright(String game) {
        return "1".equals(props.getProperty("upright." + game));
    }

    void setUpright(String game, boolean on) {
        if (on == upright(game)) return; // told at every pause: what another game's process kept since would be lost
        if (on) props.setProperty("upright." + game, "1");
        else props.remove("upright." + game);
        save();
    }

    float opacity() {
        try {
            return AgvnLightLayout.clamp(Float.parseFloat(props.getProperty("opacity", "")), MIN_OPACITY, 1f);
        } catch (NumberFormatException e) {
            return DEFAULT_OPACITY;
        }
    }

    void setOpacity(float opacity) {
        props.setProperty("opacity", String.valueOf(AgvnLightLayout.clamp(opacity, MIN_OPACITY, 1f)));
        save();
    }

    /** "Rung khi chạm màn hình" as last set in a "Chạy nhẹ" game; null: as in Windows games ({@link AgvnKeyVibration}). */
    Boolean vibrates() {
        String set = props.getProperty("vibrates");
        return set != null ? set.equals("1") : null;
    }

    /** {@code on} null: the Windows games have it now. */
    void setVibrates(Boolean on) {
        if (on != null) props.setProperty("vibrates", on ? "1" : "0");
        else props.remove("vibrates");
        save();
    }

    boolean hud() {
        return "1".equals(props.getProperty("hud"));
    }

    void setHud(boolean on) {
        props.setProperty("hud", on ? "1" : "0");
        save();
    }

    /** The game's own key set ({@link AgvnLightLayout#toJson}), or null: the game type's keys then. */
    String layout(String game) {
        return props.getProperty("layout." + game);
    }

    /** Keeps {@code json} as the game's own key set, made from the key profile {@code base} (0: AGVN's keys). */
    void setLayout(String game, String json, int base) {
        props.setProperty("layout." + game, json);
        props.setProperty("layoutBase." + game, String.valueOf(base));
        props.setProperty("layoutAt." + game, String.valueOf(System.currentTimeMillis()));
        save();
    }

    /** The game's own key set is a saved set now ({@link AgvnLightSets#keep}): the game's pick shows. */
    void clearLayout(String game) {
        props.remove("layout." + game);
        props.remove("layoutBase." + game);
        props.remove("layoutAt." + game);
        save();
    }

    /**
     * When the game's own key set was kept (ms); for one kept before 0.1.33, which has no time, the file's last write,
     * which came at or after it.
     */
    long layoutAt(String game) {
        try {
            return Long.parseLong(props.getProperty("layoutAt." + game, "").trim());
        } catch (NumberFormatException e) {
            return file.lastModified();
        }
    }

    /** The key profile the game's own key set was made from; 0 for AGVN's keys, as every set before 0.1.29. */
    int layoutBase(String game) {
        return number(props.getProperty("layoutBase." + game));
    }

    /** The key profile picked for the game when it last ran ({@link AgvnLightPick#id}). */
    int lastPick(String game) {
        return number(props.getProperty("pick." + game));
    }

    /** The game now runs with {@code pick}, newly picked: its keys show even if hidden, unless "Tắt" was picked. */
    void picked(String game, int pick) {
        props.setProperty("pick." + game, String.valueOf(pick));
        if (pick != AgvnLightPick.OFF) props.remove("hidden." + game);
        save();
    }

    /** The places and sizes AGVN 0.1.6 to 0.1.8 kept per game type ({@link AgvnLightLayout#apply}), or null. */
    String positions(String kind) {
        return props.getProperty("keys." + kind);
    }

    /**
     * What is kept for the game in the folder {@code from} (or for one below it) is kept for the one in {@code to} too, but
     * where that has its own: a new version of it, or the game itself moved.
     */
    void carry(String from, String to) {
        boolean any = false;
        for (String key : props.stringPropertyNames()) { // "layout./storage/emulated/0/Download/Game"
            int at = key.indexOf('.') + 1;
            String game = key.substring(at);
            if (at == 0 || !game.equals(from) && !game.startsWith(from + "/")) continue;
            any |= props.putIfAbsent(key.substring(0, at) + to + game.substring(from.length()), props.getProperty(key)) == null;
        }
        if (any) save();
    }

    private static int number(String value) {
        try {
            return value != null ? Integer.parseInt(value.trim()) : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Written whole, then moved over the old file ({@link AgvnPropsFile}): a crash never leaves half a file. */
    private void save() {
        AgvnPropsFile.store(props, file, "AGVN Player: Chạy nhẹ toolkit");
    }
}
