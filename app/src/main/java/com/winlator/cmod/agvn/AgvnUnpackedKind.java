/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What an archive turned out to hold when no game was found in it, so the player is told what to do instead of "không
 * thấy game": the Android version of the game (an .apk), more archives (the download was an archive in an archive),
 * the macOS or Linux version, an installer, or nothing the app knows. Whether there is a game is {@link AgvnGameScanner}'s word
 * alone; this only names what is there in its place. Pure Java (JVM-testable).
 */
final class AgvnUnpackedKind {
    enum Kind {
        /** The scanner found a game (or a folder with an exe that may be one). */
        GAME,
        /** Only .apk/.xapk (and .obb): the Android version. */
        ANDROID,
        /** Archives, and no program beside them: {@link #archives}. */
        INNER_ARCHIVE,
        /** A .app bundle, a .dmg or Linux programs, and no .exe. */
        OTHER_OS,
        /** An installer, the game still packed in it ({@link AgvnInstaller}): {@link #file}. */
        INSTALLER,
        NOTHING
    }

    private static final int DEPTH = 4, MAX_VISITED = 4000;
    private static final List<String> APK = Arrays.asList(".apk", ".xapk", ".apks", ".apkm");
    private static final List<String> LINUX = Arrays.asList(".x86_64", ".x86", ".appimage", ".sh");

    final Kind kind;
    /** ANDROID: the .apk when there is exactly one (else null). INSTALLER: the installer. */
    final File file;
    /** ANDROID: what can be installed, in one part or several ({@link AgvnApkSet}); null when it is unclear or unreadable. */
    AgvnApkSet apks;
    /** INNER_ARCHIVE: the archives, a split one by the part to open, each with the size of all its parts. */
    final Map<File, Long> archives;
    /** OTHER_OS: "macOS" or "Linux". */
    final String system;

    private AgvnUnpackedKind(Kind kind, File file, Map<File, Long> archives, String system) {
        this.kind = kind;
        this.file = file;
        this.archives = archives;
        this.system = system;
    }

    /** What the folder of an unpacked archive is. */
    static AgvnUnpackedKind classify(File dir) {
        AgvnGameScanner.Found found = AgvnGameScanner.find(Collections.singletonList(new AgvnGameScanner.Root(dir, DEPTH, true)));
        return found.games.isEmpty() && found.unsure.isEmpty() ? withoutGame(dir) : new AgvnUnpackedKind(Kind.GAME, null, null, null);
    }

    /** What a folder in which the scanner found no game holds instead. */
    static AgvnUnpackedKind withoutGame(File dir) {
        Seen seen = new Seen();
        walk(dir, DEPTH, seen);
        if (!seen.exe && (!seen.apks.isEmpty() || seen.obb)) {
            AgvnUnpackedKind android = new AgvnUnpackedKind(Kind.ANDROID, seen.apks.size() == 1 && seen.apks.get(0).getName().toLowerCase(Locale.ROOT).endsWith(".apk")
                    ? seen.apks.get(0) : null, null, null);
            android.apks = AgvnApkSet.of(seen.apks, seen.obb);
            return android;
        }
        if (!seen.exe && !seen.mac && !seen.linux && !seen.archives.isEmpty())
            return new AgvnUnpackedKind(Kind.INNER_ARCHIVE, null, seen.archives, null);
        if (!seen.exe && (seen.mac || seen.linux)) return new AgvnUnpackedKind(Kind.OTHER_OS, null, null, seen.mac ? "macOS" : "Linux");
        if (seen.installer != null) return new AgvnUnpackedKind(Kind.INSTALLER, seen.installer, null, null);
        return new AgvnUnpackedKind(Kind.NOTHING, null, null, null);
    }

    private static final class Seen {
        final List<File> apks = new ArrayList<>();
        final Map<File, Long> archives = new LinkedHashMap<>();
        boolean obb, exe, mac, linux;
        File installer;
        int visited;
    }

    private static void walk(File dir, int depthLeft, Seen seen) {
        File[] children = dir.listFiles();
        if (children == null || seen.visited++ > MAX_VISITED) return;
        Arrays.sort(children);
        if (seen.installer == null) seen.installer = AgvnInstaller.in(dir);
        List<AgvnNewArchives.Entry> packed = new ArrayList<>();
        for (File child : children) {
            String name = child.getName(), lower = name.toLowerCase(Locale.ROOT);
            if (child.isDirectory()) {
                // a macOS program is a folder "Game.app" with Contents inside
                if (lower.endsWith(".app") && new File(child, "Contents").isDirectory()) seen.mac = true;
                else if (depthLeft > 0) walk(child, depthLeft - 1, seen);
                continue;
            }
            if (AgvnArchiveKind.isArchiveName(name)) packed.add(new AgvnNewArchives.Entry(name, child.length(), 0));
            if (lower.endsWith(".exe")) seen.exe = true;
            else if (lower.endsWith(".obb")) seen.obb = true;
            else if (lower.endsWith(".dmg")) seen.mac = true;
            else if (ends(lower, APK)) seen.apks.add(child);
            else if (ends(lower, LINUX)) seen.linux = true;
        }
        // one name per split archive, as "Thêm từ tệp nén" lists them
        for (AgvnNewArchives.Entry archive : AgvnNewArchives.archives(packed)) seen.archives.put(new File(dir, archive.name), archive.total);
    }

    private static boolean ends(String lower, List<String> endings) {
        for (String e : endings) if (lower.endsWith(e)) return true;
        return false;
    }
}
