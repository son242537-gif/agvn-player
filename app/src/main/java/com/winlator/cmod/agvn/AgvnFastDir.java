/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * libagvnfastdir.so (app/src/main/cpp/agvn/fast-dir.h) for the drives on Android's shared storage: Wine's lookups of
 * files that are not there, answered from each folder's list instead of a trip to Android's storage service each.
 *
 * <p>Kameko (Unity 6000.0 Mono, Naninovel, POCO F8 Pro, 01/12/2026) stood black for 3.5 minutes, the original and the
 * Việt hóa alike: Mono looked for UnityEditor.CoreModule, which only the Unity Editor has, about 250,000 times, 8 paths
 * each, in Kameko_Data/Managed (WINEDEBUG=+file), and each miss on /storage cost Wine a stat, an open, two ioctls (one
 * SELinux refuses), a statfs and a read of all 150 entries. Fuck Everything (Unity 6000.3, Naninovel, vivo V2453A,
 * 30/11/2026) stopped at the same step for minutes, the busiest thread at 1-17% of a core. On a PC it takes
 * no time. The library keeps a folder's list for a second, or until anything there is created, renamed or removed;
 * what Wine finds stays the same (scripts/agvn/fastdir/run-test.sh).
 *
 * <p>Every game on such a drive gets it: no game finds a different file, only the lookups that find nothing get faster.
 * A player's AGVN_FASTDIR in the container's or the game's variables is kept ("0" turns it off). Pure Java but
 * {@link #apply}'s file and {@link #preload}.
 */
public final class AgvnFastDir {
    static final String ENV = "AGVN_FASTDIR", GEN = "AGVN_FASTDIR_GEN", LIB = "libagvnfastdir.so";
    static final String GEN_FILE = "agvn-fastdir-gen";
    private static volatile String note;

    private AgvnFastDir() {}

    /**
     * The folders the library looks after, as Wine names them ({@code wineprefix}/dosdevices/d:/) and as Android does
     * (/storage/emulated/0/Download/), '|' between them; "" when no drive is on shared storage. A game that starts through
     * a link of {@link AgvnPathLink} has its files there too, and Wine names them by the link, in drive C.
     */
    static String prefixes(String wineprefix, Iterable<String[]> drives) {
        List<String> out = new ArrayList<>();
        for (String[] drive : drives) {
            String letter = drive[0].toLowerCase(Locale.ROOT), path = drive[1];
            if (letter.length() != 1 || letter.equals("c") || letter.equals("z") || !path.startsWith("/storage/")) continue;
            out.add(wineprefix + "/dosdevices/" + letter + ":/");
            out.add(path.endsWith("/") ? path : path + "/");
        }
        if (!out.isEmpty()) out.add(wineprefix + "/dosdevices/c:/" + AgvnPathLink.LINKS + "/");
        return String.join("|", out);
    }

    /**
     * At launch, after the container's and the game's variables (XServerDisplayActivity): AGVN_FASTDIR and the
     * counter file all of Wine's processes share (AGVN_FASTDIR_GEN), in {@code tmpDir}, which the launch empties.
     */
    public static void apply(EnvVars env, String wineprefix, Iterable<String[]> drives, File tmpDir) {
        note = null;
        AgvnFileLoad.start(null);
        if (env.has(ENV)) return; // the player's own choice
        String prefixes = prefixes(wineprefix, drives);
        if (prefixes.isEmpty()) return;
        File gen = new File(tmpDir, GEN_FILE);
        try {
            tmpDir.mkdirs();
            try (FileOutputStream out = new FileOutputStream(gen)) {
                out.write(new byte[16]); // what changed in the folders, and the files opened there (AgvnFileLoad)
            }
        } catch (IOException | RuntimeException e) {
            return; // without the shared counter the library stays off
        }
        env.put(ENV, prefixes);
        env.put(GEN, gen.getPath());
        AgvnFileLoad.start(gen);
        note = "Tra tệp nhanh trên bộ nhớ máy (libagvnfastdir.so): tìm tệp không có trong thư mục game được trả lời từ"
                + " danh sách thư mục đọc mỗi giây, thay cho mỗi lần một lượt đọc đĩa";
    }

    /**
     * GuestProgramLauncherComponent: {@code ldPreload} with the library, copied next to libfakeinput.so, when
     * {@link #apply} set it up.
     */
    public static String preload(String ldPreload, String nativeLibDir, File libDir, EnvVars env) {
        if (env == null || !env.has(GEN) || env.get(ENV).isEmpty() || env.get(ENV).equals("0")) return ldPreload;
        File src = new File(nativeLibDir, LIB), dest = new File(libDir, LIB);
        try {
            if (!src.isFile()) return ldPreload;
            if (dest.length() != src.length() || dest.lastModified() < src.lastModified()) FileUtils.copy(src, dest);
        } catch (RuntimeException e) {
            return ldPreload;
        }
        if (!dest.isFile()) return ldPreload;
        return ldPreload.isEmpty() ? dest.getAbsolutePath() : ldPreload + ":" + dest.getAbsolutePath();
    }

    /** The line for the session's events, once; null when the library is off. */
    static String takeNote() {
        String n = note;
        note = null;
        return n;
    }
}
