/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * agvn-profile.json, schema v1. Declarative launch settings for one game folder; never holds runtime state.
 * Example:
 * <pre>
 * {"schemaVersion": 1, "name": "My Game", "exe": "MyGame/Binaries/Win64/MyGame-Win64-Shipping.exe",
 *  "args": ["-dx11"], "env": {"DXVK_HUD": "0"}, "resolution": "1280x720", "fpsLimit": 30,
 *  "texturePool": 1024, "simulatedTouchscreen": true,
 *  "weakDevice": {"resolution": "854x480", "fpsLimit": 24, "texturePool": 512}, "controls": "action",
 *  "locale": "ja_JP", "ueEngineIni": {"/Script/Engine.RendererSettings": {"r.TextureStreamingPoolSize": "512"}}}
 * </pre>
 * Fields are public for Gson; treat instances as read-only after {@link #parse}.
 */
public final class AgvnProfile {
    public static final String FILE_NAME = "agvn-profile.json";
    public static final int SCHEMA_VERSION = 1;
    /** What a file name cannot have, on Windows and in Wine: \ / : * ? " < > |. */
    static final Pattern FORBIDDEN = Pattern.compile("[\\\\/:*?\"<>|]");

    /** Optional overrides for weak phones (applied by device tiering). */
    public static final class Preset {
        public String resolution;
        public Integer fpsLimit;
        public Integer texturePool;
    }

    public int schemaVersion;
    public String name;
    /** Relative to the game folder; empty means "let GameExeResolver pick". */
    public String exe;
    /** {@link #exe} is what the player picked, which may be a .bat or .msi: a profile itself names an .exe only. */
    transient boolean picked;
    /** {@link #exe} was picked beside the folder's own game ({@link AgvnExeChoice#beside}): it runs itself, on Windows. */
    transient boolean beside;
    /** {@link #exe} when the player has the folder's own game start with it ({@link AgvnExeChoice#EXTRA_CHOSEN}), else null. */
    transient String chosen;
    public List<String> args = new ArrayList<>();
    public Map<String, String> env = new LinkedHashMap<>();
    public String resolution;
    /** 0 = unlimited. */
    public Integer fpsLimit;
    /** UE texture streaming pool in MB; 0 or missing = leave the game default. */
    public Integer texturePool;
    public Boolean simulatedTouchscreen;
    public Preset weakDevice;
    /**
     * Extra Wine DLL overrides, e.g. {"dinput8": "n,b"}, or "d" (also "disabled", "") to turn one off; proxy DLLs next
     * to the exe are detected automatically.
     */
    public Map<String, String> dllOverrides = new LinkedHashMap<>();
    /** UE Engine.ini overrides: section -> key -> value. */
    public Map<String, Map<String, String>> ueEngineIni = new LinkedHashMap<>();
    /**
     * On-screen controls: pc, vn, rpg, 2d, action or mouse (see {@link AgvnLayouts}), or a .icp file in the game folder
     * ({@link AgvnProfileControls}); missing = chosen by engine.
     */
    public String controls;
    /** Wine LC_ALL, e.g. "ja_JP"; "" = container default; missing = chosen by engine (see {@link AgvnLocale}). */
    public String locale;
    /** "html" or "wine" for RPG Maker MV/MZ and Tyrano games; missing = html when index.html is there. */
    public String runner;
    /** Game settings whatever the phone, by shortcut key ({@link AgvnProfileSettings#KEYS}); missing = the app's own. */
    public Map<String, String> settings;

    public static AgvnProfile parse(String json) throws AgvnProfileException {
        AgvnProfile profile;
        try {
            profile = new Gson().fromJson(json, AgvnProfile.class);
        } catch (JsonParseException e) {
            throw new AgvnProfileException("File agvn-profile.json bị lỗi định dạng JSON.");
        }
        if (profile == null) throw new AgvnProfileException("File agvn-profile.json trống.");
        if (profile.args == null) profile.args = new ArrayList<>();
        if (profile.env == null) profile.env = new LinkedHashMap<>();
        if (profile.ueEngineIni == null) profile.ueEngineIni = new LinkedHashMap<>();
        if (profile.dllOverrides == null) profile.dllOverrides = new LinkedHashMap<>();
        return profile;
    }

    /** Profile for a game folder without agvn-profile.json: readable title, exe auto-detected, tier presets decide the rest. */
    public static AgvnProfile defaultFor(String folderName) {
        AgvnProfile p = new AgvnProfile();
        p.schemaVersion = SCHEMA_VERSION;
        String name = AgvnGameTitle.pretty(folderName.replaceAll("[\\\\/:*?\"<>|]", " "));
        if (name.isEmpty()) name = "Game";
        p.name = name.length() > 80 ? name.substring(0, 80).trim() : name;
        p.simulatedTouchscreen = true;
        return p;
    }

    /**
     * {@code name} fit for a file name, which the game's shortcut takes it for: "Tên game: Phụ đề" becomes "Tên game -
     * Phụ đề", and the other characters a file name cannot have become spaces. A profile whose name had one was refused
     * (03/11/2026). A name without any stays as it is, trimmed, so its shortcut keeps its file. "" for none.
     */
    public static String cleanName(String name) {
        if (name == null) return "";
        if (!FORBIDDEN.matcher(name).find()) return name.trim();
        String clean = name.replaceAll("^\\s*:+\\s*|\\s*:+\\s*$", "").replaceAll("\\s*:+\\s*", " - ")
                .replaceAll("[\\\\/*?\"<>|]", " ");
        return clean.replaceAll("\\s+", " ").trim();
    }

    /** "Collection - game2" for game2.exe: the name of one game of a folder that holds several, or of an exe picked by hand. */
    public static String variantName(String name, String exe) {
        String file = exe.substring(exe.lastIndexOf('/') + 1);
        int dot = file.lastIndexOf('.');
        String base = dot > 0 ? file.substring(0, dot) : file;
        return name + " - " + base.replaceAll("[\\\\/:*?\"<>|]", " ").trim();
    }

    public boolean isSimulatedTouchscreen() {
        return simulatedTouchscreen == null || simulatedTouchscreen;
    }

    public int getFpsLimit() {
        return fpsLimit != null ? fpsLimit : 0;
    }

    public int getTexturePool() {
        return texturePool != null ? texturePool : 0;
    }

    public String toJson() {
        return new Gson().toJson(this);
    }

    /** For a file a person reads and edits ("Lưu hồ sơ game"). */
    public String toPrettyJson() {
        return new com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(this) + "\n";
    }
}
