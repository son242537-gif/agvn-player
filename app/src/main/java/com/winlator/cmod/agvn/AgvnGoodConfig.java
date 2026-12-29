/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * What {@link AgvnDoctor} remembers per game, in files/agvn/doctor/: the settings of the last session that ran well
 * ("good." keys), the fixes tried since then, and a screen size the game refused (Đồ họa then never goes that low
 * again). The settings are the game's own ones in its shortcut, those that decide how it runs. The file goes with the
 * game ({@link #forget}, {@link #renamed}, {@link #moved}): it used to stay, so a game added again under the same name
 * took the old one's good settings and fixes tried (audit of 20/11/2026). Pure Java except what takes a Context.
 */
public final class AgvnGoodConfig {
    /**
     * Shortcut extras that decide how a game runs ("nativeFpsLimit...": FpsLimiterControl's keys). A new one goes last:
     * from {@link #LATER} on, settings kept before the app knew the setting say nothing of it ({@link #knows}).
     */
    static final List<String> KEYS = Arrays.asList("screenSize", AgvnQuality.EXTRA_QUALITY, "nativeFpsLimit",
            "nativeFpsLimiterEnabled", "graphicsDriver", "graphicsDriverConfig", "dxwrapper", "dxwrapperConfig", "emulator",
            "box64Preset", "fexcorePreset", "envVars", "execArgs", "wincomponents", "audioDriver", "lc_all", "cpuList",
            "rendererDriverId", "rendererFilterMode", "rendererNative", "rendererPresentMode", "rendererSwapRB", "surfaceFormat",
            "trueDisplayX", "useDisplayX", "displayXBackPressure", "displayXPerformanceMode", "displayXPrecisePresentation",
            "displayXPresentAtRefreshRate", "sharpnessEffect", "sharpnessLevel", "sharpnessDenoise", "fullscreenStretched",
            // since 29/12/2026: the rest of what the game's settings screen writes (ui/shortcut/ShortcutEditorV2.kt)
            "fexcoreVersion", "box64Version", "startupSelection", "syncCpuTopology", "midiSoundFont",
            "autoMesaGlVersionOverride", "inputType", "exclusiveXInput", "disableXinput", "enableRelativeMouse",
            "disableMouse", "simTouchScreen", AgvnNoNetwork.EXTRA);
    private static final int LATER = KEYS.indexOf("fexcoreVersion");
    /**
     * What follows the Đồ họa step without deciding anything by itself: an Unreal game's texture pool (AgvnQuality).
     * Kept and put back with the good settings, where "Trả cấu hình chạy tốt" left the pool of the step the player had
     * moved to. Never compared ({@link #changed}), and put back only when kept: good settings saved before 20/11/2026
     * have no pool, and those games must neither read as changed nor lose the pool they have.
     */
    static final List<String> FOLLOW = Collections.singletonList(AgvnGameImporter.EXTRA_TEXTURE_POOL);
    /** The game's on-screen keys: the set shown, AGVN's own pick or not, the game's edited copy, hidden or not. */
    private static final List<String> KEY_SET = Arrays.asList(AgvnLayouts.EXTRA_PROFILE, AgvnLayouts.EXTRA_AUTO,
            AgvnControlsFork.EXTRA_OWN, AgvnControlsFork.EXTRA_HIDDEN);
    /**
     * What the player changes while playing as well, and no game fails for: its keys and the HUD. Kept as the session
     * left them ({@link #asLeft}) and put back with the good settings, but never compared: by themselves no change.
     */
    static final List<String> IN_GAME = join(KEY_SET, Collections.singletonList("hudMode"));
    private static final List<String> KEPT = join(KEYS, FOLLOW, IN_GAME);
    static final String GOOD = "good.", HAS_GOOD = "hasGood", TRIED = "tried", TOO_SMALL = "tooSmall", FIXED = "fixed.";

    private AgvnGoodConfig() {}

    /** The game's settings now; one it does not have is left out, or "" from {@link #LATER} on and {@link #IN_GAME}. */
    static Map<String, String> snapshot(Shortcut shortcut) {
        return snapshot(shortcut::getExtra);
    }

    static Map<String, String> snapshot(Function<String, String> extra) {
        Map<String, String> now = new LinkedHashMap<>();
        for (String key : KEPT) {
            String value = extra.apply(key);
            if (!value.isEmpty() || KEYS.indexOf(key) >= LATER || IN_GAME.contains(key)) now.put(key, value);
        }
        return now;
    }

    /**
     * False when {@code kept} is from before the app kept {@code key}: the game may have had it or not, so it is
     * neither changed nor put back. Of the settings before {@link #LATER} one left out means the game had none.
     */
    static boolean knows(Map<String, String> kept, String key) {
        int at = KEYS.indexOf(key);
        return kept.containsKey(key) || at >= 0 && at < LATER;
    }

    /** What {@code kept} puts on a game for {@code key}: null, none of its own, for "" too. */
    static String own(Map<String, String> kept, String key) {
        String value = kept.get(key);
        return value == null || value.isEmpty() ? null : value;
    }

    /**
     * {@code kept} as the game runs with it in the environment {@code c}, for {@link #changed} between two sessions or
     * two entries: where it has none of a setting from {@link #LATER} on, the environment's. The settings screen writes
     * a switch on the game even when it is set back, and the next crash then read "Game bị lỗi với cấu hình mới". Not
     * the MIDI sound font: "" is a choice there too (off).
     */
    static Map<String, String> asRun(Map<String, String> kept, Container c) {
        Map<String, String> env = new LinkedHashMap<>();
        env.put("fexcoreVersion", c.getFEXCoreVersion());
        env.put("box64Version", c.getBox64Version());
        env.put("startupSelection", String.valueOf(c.getStartupSelection()));
        env.put("syncCpuTopology", c.isSyncCpuTopology() ? "1" : "0");
        env.put("autoMesaGlVersionOverride", c.getExtra("autoMesaGlVersionOverride", "0"));
        env.put("inputType", String.valueOf(c.getInputType()));
        env.put("exclusiveXInput", c.isExclusiveXInput() ? "1" : "0");
        for (String off : Arrays.asList("disableXinput", "enableRelativeMouse", "disableMouse", "simTouchScreen", "agvnNoNetwork"))
            env.put(off, "0"); // the game's alone: off
        return asRun(kept, env);
    }

    static Map<String, String> asRun(Map<String, String> kept, Map<String, String> env) {
        Map<String, String> ran = new LinkedHashMap<>(kept);
        for (String key : env.keySet()) if ("".equals(kept.get(key))) ran.put(key, env.get(key));
        return ran;
    }

    @SafeVarargs
    private static List<String> join(List<String>... lists) {
        List<String> keys = new ArrayList<>();
        for (List<String> list : lists) keys.addAll(list);
        return keys;
    }

    /** The settings a session {@code ran} with, but {@link #IN_GAME} as they are at its end ({@code left}). */
    static Map<String, String> asLeft(Map<String, String> ran, Map<String, String> left) {
        Map<String, String> good = new LinkedHashMap<>(ran);
        for (String key : IN_GAME) if (left.containsKey(key)) good.put(key, left.get(key));
        return good;
    }

    static boolean hasGood(Properties state) {
        return "1".equals(state.getProperty(HAS_GOOD));
    }

    static Map<String, String> good(Properties state) {
        Map<String, String> good = new LinkedHashMap<>();
        for (String key : KEPT) {
            String value = state.getProperty(GOOD + key);
            if (value != null) good.put(key, value);
        }
        return good;
    }

    /** Keeps {@code now} as the settings the game ran well with, and forgets the fixes tried before. */
    static void setGood(Properties state, Map<String, String> now) {
        for (String key : KEPT) state.remove(GOOD + key);
        for (String key : KEYS) state.remove(FIXED + key);
        for (Map.Entry<String, String> e : now.entrySet()) state.setProperty(GOOD + e.getKey(), e.getValue());
        state.setProperty(HAS_GOOD, "1");
        state.remove(TRIED);
        AgvnAutoRules.forget(state);
        AgvnGoodParts.good(state);
        if (AgvnProfileSwitch.canGoBack(state)) state.setProperty(AgvnProfileSwitch.WELL, "1");
    }

    /** The settings whose value differs between the two snapshots; not one {@code good} does not know ({@link #knows}). */
    static List<String> changed(Map<String, String> good, Map<String, String> now) {
        List<String> keys = new ArrayList<>();
        for (String key : KEYS) if (knows(good, key) && !Objects.equals(own(good, key), own(now, key))) keys.add(key);
        return keys;
    }

    /**
     * The settings of {@code now} that differ from the good ones and are not what a fix tried since then set
     * ({@link #addTried(Properties, String, Map, Map)}): the doctor's own change, not the player's. After a fix of "Tự
     * sửa lỗi" the next failure read "Game bị lỗi với cấu hình mới" and offered only to undo it, though the game had
     * failed before the fix too (audit of 20/11/2026). A setting changed again after the fix has another value: counts.
     */
    static List<String> changedByPlayer(Properties state, Map<String, String> now) {
        List<String> keys = new ArrayList<>();
        for (String key : changed(good(state), now)) {
            String value = now.get(key);
            if (!(value != null ? value : "").equals(state.getProperty(FIXED + key))) keys.add(key);
        }
        return keys;
    }

    /**
     * {@code good} as "Trả cấu hình chạy tốt" puts it back on a game whose settings are {@code now}: the way it reads
     * movies is kept ({@link AgvnMediaFoundation#keepOldSource}), and so are keys the player has edited since: they are
     * the game's own copy ({@link AgvnControlsFork}), and players lost keys they had set up once.
     */
    static Map<String, String> restored(Map<String, String> good, Map<String, String> now) {
        Map<String, String> out = new LinkedHashMap<>(good);
        String env = AgvnMediaFoundation.keepOldSource(now.get("envVars"), good.get("envVars"));
        if (env == null || env.isEmpty()) out.remove("envVars");
        else out.put("envVars", env);
        String keys = own(now, AgvnLayouts.EXTRA_PROFILE);
        if (keys != null && keys.equals(now.get(AgvnControlsFork.EXTRA_OWN))) out.keySet().removeAll(KEY_SET);
        return out;
    }

    /** Puts the good settings back on the game: each one it had, and none it did not; one not known stays as it is. */
    static void restore(Shortcut shortcut, Map<String, String> good) {
        restore(shortcut::putExtra, good);
    }

    static void restore(BiConsumer<String, String> put, Map<String, String> good) {
        for (String key : KEPT) if (knows(good, key)) put.accept(key, own(good, key));
    }

    static Set<String> tried(Properties state) {
        Set<String> tried = new LinkedHashSet<>();
        for (String id : state.getProperty(TRIED, "").split(",")) if (!id.isEmpty()) tried.add(id);
        return tried;
    }

    static void addTried(Properties state, String fixId) {
        Set<String> tried = tried(state);
        tried.add(fixId);
        state.setProperty(TRIED, String.join(",", tried));
    }

    /** {@code fixId} is tried, and what it set is kept: the settings that differ between {@code was} and {@code now}. */
    static void addTried(Properties state, String fixId, Map<String, String> was, Map<String, String> now) {
        addTried(state, fixId);
        for (String key : changed(was, now)) state.setProperty(FIXED + key, now.containsKey(key) ? now.get(key) : "");
    }

    /** "640x360" when the game refused that screen, else "". */
    static String tooSmall(Properties state) {
        return state.getProperty(TOO_SMALL, "");
    }

    /** True when a screen of {@code size} ("854x480") is not larger than one the game refused. */
    static boolean refused(Properties state, String size) {
        long refused = pixels(tooSmall(state));
        return refused > 0 && pixels(size) > 0 && pixels(size) <= refused;
    }

    static long pixels(String size) {
        String[] wh = size == null ? new String[0] : size.toLowerCase().split("x");
        try {
            return wh.length == 2 ? Long.parseLong(wh[0].trim()) * Long.parseLong(wh[1].trim()) : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static File file(Context context, Shortcut shortcut) {
        return file(context.getFilesDir(), shortcut.container.id, shortcut.file.getName());
    }

    /** The state file of the game whose entry is {@code desktopName} ("Toeha.desktop") in container {@code id}. */
    static File file(File filesDir, int id, String desktopName) {
        String name = id + "-" + AgvnLogFolders.safeName(desktopName.replace(".desktop", ""));
        return new File(new File(filesDir, "agvn/doctor"), name + ".properties");
    }

    /** The game's entry is removed from the library: nothing of it is kept for a game added under its name later. */
    public static void forget(Context context, Shortcut shortcut) {
        file(context, shortcut).delete();
    }

    /** The entry {@code oldName} of {@code container} is now {@code newName} (both "….desktop"): its state too. */
    public static void renamed(Context context, Container container, String oldName, String newName) {
        carry(file(context.getFilesDir(), container.id, oldName), file(context.getFilesDir(), container.id, newName));
    }

    /**
     * The game went to another container (AgvnGameMove): its state too. "Chạy bằng Wine mới" on trial left its trial
     * with the old container, so nobody asked whether it helped and it could not be undone (audit of 20/11/2026).
     */
    static void moved(Context context, Shortcut from, Shortcut to) {
        carry(file(context, from), file(context, to));
    }

    /** {@code from} becomes {@code to}; what an earlier game of that name left at {@code to} goes either way. */
    static void carry(File from, File to) {
        if (from.equals(to)) return;
        to.delete();
        if (from.isFile()) from.renameTo(to);
    }

    static Properties load(Context context, Shortcut shortcut) {
        return AgvnPropsFile.load(file(context, shortcut));
    }

    static void save(Context context, Shortcut shortcut, Properties state) {
        File f = file(context, shortcut);
        File dir = f.getParentFile();
        if (dir != null) dir.mkdirs();
        AgvnPropsFile.store(state, f, "AGVN Player: settings that ran well, fixes tried");
    }
}
