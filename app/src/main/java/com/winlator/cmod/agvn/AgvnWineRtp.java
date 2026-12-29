/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.util.Log;

import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.WineRegistryEditor;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The RTP (RPG Maker's shared pictures and music) for a game that runs on Windows. "Chạy nhẹ" finds the one in
 * AGVN-Player/RTP by itself; RPG Maker's own Game.exe asks the registry where its installer put it, so the RTP the
 * player had downloaded was no use to it and it closed with "RPGVXAce RTP is required to run this game". Before Wine
 * starts, the RTP the game names is written into the container's registry by its place on a drive of the game's. When the
 * phone has none, that box is a problem of its own (game-problems.json, "rtp-missing") whose first button downloads it
 * from its maker, as in "Chạy nhẹ" ({@link AgvnRtpDialog}).
 */
public final class AgvnWineRtp {
    private static final String TAG = "AGVN";
    static final String FIX = "rtp-download";
    /** Where RPG Maker 2000 and 2003 look, in HKCU: the first by the Japanese editor's name, then the English one's. */
    private static final String[] KEYS_2000 = {"Software\\ASCII\\RPG2000", "Software\\KADOKAWA\\RPG2000"};
    private static final String[] KEYS_2003 = {"Software\\Enterbrain\\RPG2003", "Software\\KADOKAWA\\RPG2003"};

    private AgvnWineRtp() {}

    /** An RTP a game names: {@code rgss} 1 to 3 (XP, VX, VX Ace), or 0 with the name "2000" or "2003". */
    static final class Wanted {
        final int rgss;
        final String name;

        Wanted(int rgss, String name) {
            this.rgss = rgss;
            this.name = name;
        }
    }

    /** Before Wine starts: the RTPs the game asks for and the phone has are where RPG Maker looks. Never throws. */
    public static void apply(Container container, Shortcut s) {
        if (s == null || !maker(s)) return;
        try {
            Map<String, String> drives = AgvnExeRedirect.driveMap(container);
            File wine = new File(container.getRootDir(), ".wine");
            for (Wanted w : wanted(AgvnEngineLogs.gameDir(s))) {
                File dir = find(w, root(), new File(wine, "drive_c"));
                String path = dir != null ? windowsPath(dir, drives) : null;
                if (path == null) continue;
                register(new File(wine, w.rgss == 0 ? "user.reg" : "system.reg"), w, path, drives);
                Log.i(TAG, "RTP " + w.name + " for a game on Windows: " + path);
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "RTP not registered for Wine", e);
        }
    }

    /** Pure: what the game in {@code gameDir} asks for by its own files; empty for one that brings everything. */
    static List<Wanted> wanted(File gameDir) {
        List<Wanted> out = new ArrayList<>();
        int rgss = gameDir != null ? AgvnRgssGame.rgssVersion(gameDir) : 0;
        if (rgss != 0) {
            for (String name : AgvnRgssGame.rtpNames(AgvnRgssGame.readIni(gameDir))) out.add(new Wanted(rgss, name));
        } else if (gameDir != null && AgvnEasyRpgRtp.asksForRtp(gameDir)) {
            int maker = AgvnEasyRpgDatabase.maker(gameDir);
            if (maker != 0) out.add(new Wanted(0, String.valueOf(maker)));
        }
        return out;
    }

    /** Pure: the folder of {@code w} in {@code rtpRoot} (AGVN-Player/RTP), else in Wine's Common Files; null for none. */
    static File find(Wanted w, File rtpRoot, File driveC) {
        if (w.rgss != 0) return AgvnRgssGame.findRtp(w.name, w.rgss, rtpRoot, driveC);
        File dir = new File(rtpRoot, w.name);
        String[] there = dir.list();
        return there == null || there.length == 0 ? null : dir;
    }

    /** Pure: the first RTP the game asks for that the phone lacks; null when it has them all. */
    static Wanted missing(File gameDir, File rtpRoot, File driveC) {
        for (Wanted w : wanted(gameDir)) if (find(w, rtpRoot, driveC) == null) return w;
        return null;
    }

    static Wanted missing(Shortcut s) {
        return maker(s) ? missing(AgvnEngineLogs.gameDir(s), root(), new File(s.container.getRootDir(), ".wine/drive_c"))
                : null;
    }

    /** Pure: {@code dir} as Wine names it, by the drive that reaches it most closely; null when none does. */
    static String windowsPath(File dir, Map<String, String> drives) {
        String path = dir.getAbsolutePath(), best = null;
        int length = -1;
        for (Map.Entry<String, String> e : drives.entrySet()) {
            String root = new File(e.getValue()).getAbsolutePath();
            if (!path.startsWith(root + File.separator) || root.length() <= length) continue;
            length = root.length();
            best = e.getKey() + ":" + path.substring(length).replace(File.separatorChar, '\\');
        }
        return best;
    }

    /** Pure: the registry keys an RTP is looked up under; XP, VX and VX Ace are 32-bit programs, but both views agree. */
    static String[] keys(Wanted w) {
        if (w.rgss == 0) return w.name.equals("2000") ? KEYS_2000 : KEYS_2003;
        String key = "Enterbrain\\" + AgvnRgssGame.enterbrainDir(w.rgss) + "\\RTP";
        return new String[]{"Software\\" + key, "Software\\Wow6432Node\\" + key};
    }

    /** Writes {@code path} as the place of {@code w}. One an installer or the player named that is still there stays. */
    static void register(File reg, Wanted w, String path, Map<String, String> drives) {
        if (!reg.isFile()) return;
        String value = w.rgss == 0 ? "RuntimePackagePath" : w.name;
        try (WineRegistryEditor editor = new WineRegistryEditor(reg)) {
            for (String key : keys(w))
                if (!there(editor.getStringValue(key, value, ""), drives)) editor.setStringValue(key, value, path);
        }
    }

    /** Pure: the Windows path {@code named} is a folder that exists. */
    static boolean there(String named, Map<String, String> drives) {
        String unix = named.isEmpty() ? null : AgvnExeRedirect.toUnixPath(named, drives);
        return unix != null && new File(unix).isDirectory();
    }

    /** "Tải RTP (37 MB)" for a game on Windows whose RTP the phone lacks and its maker gives away; else null. */
    static AgvnFixes.Fix fix(Activity a, Shortcut s) {
        AgvnRtpRecipe r = recipe(a, missing(s));
        return r != null ? new AgvnFixes.Fix(FIX, AgvnRtpDialog.button(a, r), r.id) : null;
    }

    /** The maker's license, the download, then the game again. Turned down, nothing changes. */
    static void download(Activity a, Shortcut s, AgvnFixes.Fix fix) {
        AgvnRtpRecipe r = AgvnRtp.recipe(a, fix.to);
        if (r != null) AgvnRtpDialog.offer(a, r, new File(root(), r.name), () -> AgvnRelaunch.start(a, s), () -> {});
    }

    private static AgvnRtpRecipe recipe(Activity a, Wanted w) {
        return w == null ? null : AgvnRtp.recipe(a, w.rgss == 0 ? w.name : AgvnRtp.idFor(w.rgss, w.name));
    }

    /** An RPG Maker game by its library entry; an entry from before engines were kept is looked into. */
    private static boolean maker(Shortcut s) {
        GameExeResolver.Engine engine = AgvnRunMode.engine(s.getExtra(AgvnGameImporter.EXTRA_ENGINE));
        return engine == GameExeResolver.Engine.RPGMAKER || engine == GameExeResolver.Engine.UNKNOWN;
    }

    private static File root() {
        return new File(SettingsFragment.DEFAULT_WINLATOR_PATH, AgvnRgssConfig.RTP_FOLDER);
    }
}
