/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.EnvVars;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * A game of .NET 5 or newer (MonoGame, FNA, Godot 4 in C#, a Unity game's BepInEx 6): it brings its own .NET and needs no
 * Wine Mono ({@link AgvnWineMono}), but two variables, which that .NET alone reads. "Thêm game" gives them to a new game
 * and "Về cấu hình gốc" to one already there, among its own variables, where the player sees and can take them off; what
 * its profile sets wins:
 * <ul>
 *   <li>DOTNET_SYSTEM_GLOBALIZATION_USENLS=true: .NET asks icu.dll how languages sort and write, and ends the program when
 *   one function is missing (abort() in its pal_icushim.c). Wine's icu.dll only names icuuc68.dll and icuin68.dll for
 *   each, which no Wine of the app has, so such a game closed as it started. With it .NET asks Windows' own functions, as
 *   it did before .NET 5, and Wine has those. A game with an ICU of its own keeps that;</li>
 *   <li>DOTNET_EnableWriteXorExecute=0: from .NET 7 on, code .NET makes is written through a second view of its memory
 *   (executableallocator.cpp), which costs several calls to Wine's server each time, and an emulator that watches the
 *   code's own pages for changes may not see it.</li>
 * </ul>
 * Pure Java (JVM-testable).
 */
final class AgvnDotNetCore {
    static final String NLS = "DOTNET_SYSTEM_GLOBALIZATION_USENLS", TWO_VIEWS = "DOTNET_EnableWriteXorExecute";
    private static final String RUNTIME = "coreclr.dll";
    /** The mark in the data of the exe .NET makes for a program, one-file games' too (bundle_marker.cpp). */
    private static final int[] MARK = {
            0x8b, 0x12, 0x02, 0xb9, 0x6a, 0x61, 0x20, 0x38, 0x72, 0x7b, 0x93, 0x02, 0x14, 0xd7, 0xa0, 0x32,
            0x13, 0xf5, 0xb9, 0xe6, 0xef, 0xae, 0x33, 0x18, 0xee, 0x3b, 0x2d, 0xce, 0x24, 0xb3, 0x6a, 0xae};
    private static final int MAX_DATA = 1 << 20;

    private AgvnDotNetCore() {}

    /** {@code envVars}, what a game's profile gives it, with the two variables when {@code exe} is such a game's. */
    static String env(String envVars, File exe) {
        File runtime = runtime(exe);
        if (runtime == null) return envVars;
        EnvVars vars = new EnvVars(envVars);
        String[] icu = runtime.list((dir, name) -> name.toLowerCase(Locale.ROOT).startsWith("icuuc"));
        if (!vars.has(NLS) && (icu == null || icu.length == 0)) vars.put(NLS, "true");
        if (!vars.has(TWO_VIEWS)) vars.put(TWO_VIEWS, "0");
        return vars.toString();
    }

    /**
     * The folder of the .NET {@code exe} runs on, or null for a game without one: its own for the exe .NET makes, else the
     * one with coreclr.dll, there or right below (Godot's data_..., BepInEx's dotnet).
     */
    static File runtime(File exe) {
        File dir = exe.getParentFile();
        if (dir == null) return null;
        if (made(exe) || new File(dir, RUNTIME).isFile()) return dir;
        File[] all = dir.listFiles();
        if (all != null) for (File sub : all) if (new File(sub, RUNTIME).isFile()) return sub;
        return null;
    }

    /** True for an exe .NET makes: {@link #MARK} in its .data section. */
    private static boolean made(File exe) {
        try (RandomAccessFile f = new RandomAccessFile(exe, "r")) {
            AgvnPeFacts.Header h = AgvnPeFacts.Header.read(f);
            for (int at = 0; h != null && at < h.table.length; at += 40) {
                if (!new String(h.table, at, 8, StandardCharsets.US_ASCII).startsWith(".data")) continue;
                long size = AgvnPeCheck.u32(h.table, at + 16);
                byte[] data = AgvnPeCheck.read(f, AgvnPeCheck.u32(h.table, at + 20), (int) Math.min(size, MAX_DATA));
                if (data != null && marked(data)) return true;
            }
            return false;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    private static boolean marked(byte[] data) {
        for (int i = 0; i + MARK.length <= data.length; i++) {
            int n = 0;
            while (n < MARK.length && (data[i + n] & 0xff) == MARK[n]) n++;
            if (n == MARK.length) return true;
        }
        return false;
    }
}
