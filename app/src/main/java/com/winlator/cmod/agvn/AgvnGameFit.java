/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.agvn.GameExeResolver.Engine;

import java.io.File;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * "Can my phone play this game?", which players ask often: one careful line under the preview of a game being added,
 * where they saw only a level, a frame rate and a resolution. It is a guess and blocks nothing. Where no known game says
 * how such a game runs on such a phone, there is no line. {@link #of}, the table, was made from the games that
 * AgvnGameFitTest lists: a new result goes there first, then the table is changed until all of them fit. Pure Java
 * except {@link #tell}.
 */
final class AgvnGameFit {
    enum Fit {
        UNKNOWN(0), GOOD(R.string.agvn_nc_fit_good), LOWER(R.string.agvn_nc_fit_lower), HEAVY(R.string.agvn_nc_fit_heavy),
        NO_DRIVER(R.string.agvn_nc_fit_no_driver), NO_32BIT(R.string.agvn_nc_fit_no_32bit);

        final int words;

        Fit(int words) {
            this.words = words;
        }
    }

    /** What the table looks at. */
    static final class Facts {
        Engine engine = Engine.UNKNOWN;
        /** Added as "Chạy nhẹ": no Windows and no DirectX. */
        boolean light;
        boolean exe32;
        /** Its exe itself loads Direct3D. Most engines load it later, which no import shows. */
        boolean direct3d;
        /** {@link #dataMb} of a Unity game; 0 for the others, and when its folder was not found. */
        long dataMb;
        String gpu = "";
        /** Vulkan of the phone's own driver ({@link AgvnDxvkPick#systemVulkan}), 0 when unknown. */
        int vulkan;
        DeviceTier tier = DeviceTier.YEU;
        /** As the system tells it: about 7300 on an 8 GB phone. */
        long ramMb;
    }

    /**
     * The GPUs the app's Turnip opens, Adreno 845 and 850 not yet. Turnip reads packed (BCn) textures; without it they
     * are unpacked, to {@link AgvnBcn#UNPACKED} times their size or more.
     */
    private static final Pattern TURNIP = Pattern.compile("Adreno\\D*([67]\\d\\d|8(10|25|29|30|40))(?!\\d)");
    /** 2D engines whose games ran well in Windows on strong phones. */
    private static final Set<Engine> SMALL = EnumSet.of(Engine.GAMEMAKER, Engine.KIRIKIRI, Engine.RENPY, Engine.WOLFRPG);
    /** Films and sound, by the name of the file or of its folder: they are read while they play, never all in RAM. */
    private static final Pattern PLAYED = Pattern.compile("video|movie|\\.(mp4|webm|m4v|mov|avi|wmv|mpe?g|ogv|usm|bk2"
            + "|resource|bank|wem|ogg|wav|mp3)$", Pattern.CASE_INSENSITIVE);

    private AgvnGameFit() {}

    static Fit of(Facts f) {
        boolean strong = f.tier == DeviceTier.FLAGSHIP, weak = f.tier == DeviceTier.YEU;
        boolean unity = f.engine == Engine.UNITY, unreal = f.engine == Engine.UNREAL;
        boolean turnip = TURNIP.matcher(f.gpu).find(), mali = f.gpu.contains("Mali");
        if (f.light) { // the old RPG Maker games ran on weak phones too; web pages, Ren'Py and Godot are not known there
            boolean runs = strong || f.engine == Engine.RPGMAKER || !weak && f.engine != Engine.GODOT;
            return runs && f.ramMb >= 3000 ? Fit.GOOD : Fit.UNKNOWN;
        }
        // DirectX 10 and 11 need transform feedback, which no older PowerVR driver has
        if (f.gpu.contains("PowerVR") && (unity || unreal))
            return f.gpu.contains("Rogue") || below(f.vulkan, 1, 3) ? Fit.NO_DRIVER : Fit.UNKNOWN;
        // these drivers put the graphics memory where a 32-bit program cannot reach it: a black screen
        boolean direct3d = unity || unreal || f.engine == Engine.RENPY || f.engine == Engine.WOLFRPG || f.direct3d;
        if (mali && f.exe32 && direct3d && below(f.vulkan, 1, 2)) return Fit.NO_32BIT;
        if (!unity && !unreal) return strong && turnip && SMALL.contains(f.engine) ? Fit.GOOD : Fit.UNKNOWN;
        if (!turnip && !mali) return Fit.UNKNOWN;
        if (unreal) { // reads its textures bit by bit: the size of the game says little
            if (weak || !turnip && f.ramMb < 8000) return Fit.HEAVY;
            return strong && f.ramMb >= 8000 ? Fit.GOOD : Fit.LOWER;
        }
        // Unity keeps a scene's textures in RAM, so the size counts
        if (turnip ? f.dataMb * 3 > f.ramMb * 2 : f.dataMb * AgvnBcn.UNPACKED > f.ramMb) return Fit.HEAVY;
        if (f.ramMb < 5000 || f.dataMb == 0) return Fit.UNKNOWN; // a small game on a phone with 4 GB, or a size not known
        return strong && f.dataMb * 3 <= f.ramMb ? Fit.GOOD : Fit.LOWER;
    }

    private static boolean below(int vulkan, int major, int minor) {
        return vulkan > 0 && !AgvnDxvkPick.atLeast(vulkan, major, minor);
    }

    /** The size of {@code dir} in MB, without films and sound. Stops once over {@code enough}: more changes no answer. */
    static long dataMb(File dir, long enough) {
        return bytes(dir, enough << 20) >> 20;
    }

    private static long bytes(File dir, long enough) {
        long sum = 0;
        for (File f : AgvnRgssGame.list(dir)) {
            if (PLAYED.matcher(f.getName()).find()) continue;
            sum += f.isDirectory() ? bytes(f, enough - sum) : f.length();
            if (sum > enough) break;
        }
        return sum;
    }

    /** Adds the line to the preview {@code shown}, a moment after it opened: the game's files are read for it. */
    static void tell(MainActivity activity, AgvnGameImporter.Candidate game, AlertDialog shown, String message) {
        new Thread(() -> {
            try {
                Fit fit = of(read(activity, game));
                if (fit == Fit.UNKNOWN) return;
                activity.runOnUiThread(() -> {
                    if (shown.isShowing()) shown.setMessage(message + "\n\n" + activity.getString(fit.words));
                });
            } catch (RuntimeException e) {
                Log.w("AGVN", "no guess how this game will run: " + game.gameDir, e);
            }
        }, "AgvnGameFit").start();
    }

    private static Facts read(Context ctx, AgvnGameImporter.Candidate game) {
        File exe = new File(game.gameDir, game.exe);
        Facts f = new Facts();
        f.engine = game.engine;
        f.light = AgvnHtmlGame.useHtml(game.profile, AgvnHtmlGame.indexFor(game.gameDir, game.engine))
                || AgvnRenpyGame.useRenpy(game.profile, game.engine, game.gameDir)
                || AgvnRgssGame.useRgss(game.profile, game.engine, game.gameDir)
                || AgvnEasyRpgGame.useEasyRpg(game.profile, game.engine, game.gameDir)
                || AgvnGodotLight.useGodot(game.profile, game.engine, exe);
        f.exe32 = AgvnPeFacts.machine(exe) == 0x14c;
        List<String> dlls = f.exe32 ? AgvnPeFacts.imports(exe) : null;
        if (dlls != null) for (String dll : dlls) f.direct3d |= dll.startsWith("d3d");
        f.gpu = AgvnDeviceFacts.gpu(ctx);
        f.vulkan = AgvnDxvkPick.systemVulkan(ctx);
        f.tier = DeviceTierManager.detect(ctx); // the phone's own, whatever level the player picks for the game
        f.ramMb = DeviceTierManager.totalRamMb(ctx);
        if (f.engine == Engine.UNITY) f.dataMb = dataMb(AgvnUnityInput.dataDir(exe), f.ramMb);
        return f;
    }
}
