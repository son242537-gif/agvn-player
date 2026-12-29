/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The three Windows run-time libraries no Wine of the app brings: Visual C++'s MFC, OpenAL and PhysX. Which DLLs each
 * is, and what its installer is called in a game's folder ("_CommonRedist", "Redist", "Support"...). Pure Java.
 */
enum AgvnRuntimeKind {
    MFC("runtime-mfc", "mfcm?(\\d{2,3})(?:u|[a-z]{3})?\\.dll", "vcredist", "vcppredist", "visualc", "prereqsetup"), // Unreal's holds Visual C++'s
    OPENAL("runtime-openal", "(?:openal32|wrap_oal)\\.dll", "oalinst", "openal"),
    PHYSX("runtime-physx", "(?:physx(?:loader|core|device|cooking)|nxcharacter)(?:64)?\\.dll", "physx");

    private static final int DEPTH = 6, MAX_FOLDERS = 3000;

    /** The fix that takes it from the installer ({@link AgvnRuntimeFiles}). */
    final String fix;
    private final Pattern dlls;
    private final List<String> installers;

    AgvnRuntimeKind(String fix, String dlls, String... installers) {
        this.fix = fix;
        this.dlls = Pattern.compile(dlls);
        this.installers = Arrays.asList(installers);
    }

    /** The library {@code dll} ("MFC100.dll") is of, or null for any other file. */
    static AgvnRuntimeKind of(String dll) {
        for (AgvnRuntimeKind kind : values()) if (kind.dlls.matcher(dll.toLowerCase(Locale.ROOT)).matches()) return kind;
        return null;
    }

    static AgvnRuntimeKind byFix(String id) {
        for (AgvnRuntimeKind kind : values()) if (kind.fix.equals(id)) return kind;
        return null;
    }

    /** {@code dll} belongs beside {@code wanted}: the same library, and for MFC of the same Visual C++. */
    boolean goesWith(String dll, String wanted) {
        Matcher a = dlls.matcher(dll), b = dlls.matcher(wanted.toLowerCase(Locale.ROOT));
        return a.matches() && b.matches() && (this != MFC || a.group(1).equals(b.group(1)));
    }

    /**
     * The installers in {@code gameDir} that may hold {@code dll} for a 64-bit ({@code x64}) or 32-bit game, by their
     * names and versions; none is opened. The one nearest to the top comes first.
     */
    List<File> installers(File gameDir, String dll, boolean x64) {
        List<File> found = new ArrayList<>(), level = new ArrayList<>();
        level.add(gameDir);
        int folders = 0;
        for (int depth = 0; depth < DEPTH && !level.isEmpty(); depth++) {
            List<File> next = new ArrayList<>();
            for (File dir : level) {
                File[] files = ++folders <= MAX_FOLDERS ? dir.listFiles() : null;
                if (files == null) continue;
                Arrays.sort(files);
                for (File f : files) {
                    if (named(f.getName(), x64)) {
                        if (f.isFile() && versionFits(dll, AgvnPeName.major(f))) found.add(f);
                    } else if (f.getName().indexOf('.') < 0 || f.isDirectory()) next.add(f);
                }
            }
            level = next;
        }
        return found;
    }

    /** {@code name} is that of an installer of this library, and not of one for another kind of Windows. */
    boolean named(String name, boolean x64) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".exe") && !lower.endsWith(".msi")) return false;
        String plain = lower.substring(0, lower.length() - 4).replaceAll("[^a-z0-9]", "");
        if (plain.contains("arm64") || plain.contains("ia64")) return false;
        // OpenAL's and PhysX's bring both kinds in one file; Visual C++'s says in its name which it is, mostly
        if (this == MFC && plain.contains(x64 ? "x86" : "x64")) return false;
        for (String word : installers) if (plain.contains(word)) return true;
        return false;
    }

    /** False only when the installer's own version ({@code major}) is that of another Visual C++ than MFC's. */
    boolean versionFits(String dll, int major) {
        Matcher m = dlls.matcher(dll.toLowerCase(Locale.ROOT));
        if (this != MFC || major < 8 || major > 14 || !m.matches()) return true; // 2005's says nothing of itself
        return Integer.parseInt(m.group(1)) == major * 10;
    }
}
