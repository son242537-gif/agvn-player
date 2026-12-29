/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.winlator.cmod.container.Container;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

/**
 * A Windows environment whose system32 and syswow64 link to Wine's own files instead of holding a copy of each: 1,508
 * files and 448.6 MB for Proton 9. Wine finds, reads and lists a file through a link as it does the file (Valve's Proton
 * makes every game's folder so).
 *
 * <p>The danger is a write: what goes through a link changes Wine's own file, which every game reads. So whoever puts
 * another file in its place takes the link away first: the app in {@link #leave} and {@link #free}
 * (FileUtils.copy and write, TarCompressorUtils, the file manager's door), and a Windows program in libagvnwinelinks.so
 * (cpp/agvn/wine-links.c), preloaded for such an environment ({@link #preload}). The library knows the wineserver of the
 * two builds in {@link #reads}, and no other: another Wine gets its copies, as before.
 *
 * <p>Only an environment made with it on has links, marked by a file in it ({@link #MARK}); its duplicate has them too.
 * An app without this class must not run one: its "restore Wine's d3d9.dll" would empty Wine's file. So no going back to
 * a version before this one with {@link #EVERY} on.
 */
public final class AgvnWineLinks {
    /** Every environment the app makes, the first one too. Off until a phone has passed docs/agvn/phieu-thu-may.md, 7. */
    private static final boolean EVERY = false;
    /** Container extra, "1": the player chose it for the environment being made (ContainerEditorV2). */
    public static final String EXTRA = "agvnWineLinks";
    static final String MARK = ".wine/.agvn-wine-links", LIB = "libagvnwinelinks.so";
    private static final String[] FOLDERS = {"system32", "syswow64"};
    private static final Pattern WINE_FILE = Pattern.compile(".*/lib/wine/[^/]+-windows/[^/]+");
    private static volatile String note;

    private AgvnWineLinks() {}

    /** True for a Wine whose server libagvnwinelinks.so was checked against. */
    public static boolean reads(String wineVersion) {
        return "proton-9.0-arm64ec".equals(wineVersion) || AgvnWine10.BUILDS.of(wineVersion) == 9;
    }

    /** The environment {@code c}, being made in {@code root}, gets links when it was chosen and its Wine allows it. */
    public static void begin(Container c, File root) {
        if (!(EVERY || "1".equals(c.getExtra(EXTRA))) || !reads(c.getWineVersion())) return;
        try {
            Files.write(new File(root, MARK).toPath(), new byte[0]);
        } catch (IOException | RuntimeException e) {
            Log.w("AGVN", "the environment gets copies of Wine's files", e);
        }
    }

    static boolean marked(File root) {
        return root != null && new File(root, MARK).isFile();
    }

    /** Puts a link to {@code wine}, one of Wine's files, at {@code there} in the environment {@code root}; false: copy it. */
    public static boolean link(File wine, File root, File there) {
        return marked(root) && wineFile(wine.getAbsolutePath()) && link(wine.getAbsolutePath(), there);
    }

    private static boolean link(String target, File there) {
        try {
            Files.deleteIfExists(there.toPath());
            Files.createSymbolicLink(there.toPath(), new File(target).toPath());
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** wine-links.c's wine_file. */
    static boolean wineFile(String path) {
        return path != null && WINE_FILE.matcher(path.replace('\\', '/')).matches();
    }

    /** The file of Wine's that {@code f} links to; null when it is no such link. */
    static String target(File f) {
        try {
            if (f == null || !Files.isSymbolicLink(f.toPath())) return null;
            String to = Files.readSymbolicLink(f.toPath()).toString();
            return wineFile(to) ? to : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public static boolean is(File f) {
        return target(f) != null;
    }

    /** Before {@code to} is written whole: a link to Wine's file there is taken away. */
    public static void free(File to) {
        if (is(to) && !to.delete()) Log.w("AGVN", "a link to Wine's file stays: " + to);
    }

    /** Before {@code from} is copied over {@code to}: true when that links to it already, and nothing is to be done. */
    public static boolean leave(File from, File to) {
        String target = target(to);
        if (target == null) return false;
        if (new File(target).equals(from.getAbsoluteFile())) return true;
        free(to);
        return false;
    }

    /** Puts a copy of Wine's file in place of the link {@code f}, for whoever changes a part of it. */
    public static void own(File f) throws IOException {
        String target = target(f);
        if (target == null) return;
        File part = new File(f.getPath() + ".agvn");
        Files.copy(new File(target).toPath(), part.toPath(), StandardCopyOption.REPLACE_EXISTING);
        Files.move(part.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    /** The links of the environment {@code from}, made again in its copy {@code to} (FileUtils.copy leaves links out). */
    public static void duplicate(File from, File to) {
        if (!marked(from)) return;
        for (String folder : FOLDERS) {
            File[] files = folder(from, folder).listFiles();
            if (files != null) for (File f : files) {
                String target = target(f);
                if (target != null) link(target, new File(folder(to, folder), f.getName()));
            }
        }
    }

    private static File folder(File root, String name) {
        return new File(root, ".wine/drive_c/windows/" + name);
    }

    /**
     * GuestProgramLauncherComponent: {@code ldPreload} with the library when the environment {@code root} has links. An
     * APK without it (never seen) gives the environment its copies instead: Wine never starts on links nobody guards.
     */
    public static String preload(String ldPreload, String nativeLibDir, File root) {
        note = null;
        if (!marked(root)) return ldPreload;
        File lib = new File(nativeLibDir, LIB);
        if (lib.isFile()) {
            note = "Môi trường này dùng chung file của Wine (liên kết trong system32, syswow64), không có bản chép riêng."
                    + " File của Wine đổi từ khi có môi trường: " + changed(root);
            return ldPreload.isEmpty() ? lib.getPath() : ldPreload + ":" + lib.getPath();
        }
        try {
            for (String folder : FOLDERS) {
                File[] files = folder(root, folder).listFiles();
                if (files != null) for (File f : files) own(f);
            }
            Files.deleteIfExists(new File(root, MARK).toPath());
            note = "Thiếu " + LIB + ": môi trường này được chép lại file của Wine";
        } catch (IOException | RuntimeException e) {
            Log.e("AGVN", "links to Wine's files without " + LIB, e);
            note = "Thiếu " + LIB + ", và không chép lại được file của Wine: " + e;
        }
        return ldPreload;
    }

    /** "0/1508": Wine's files written since the environment {@code root} was made; all of them after the app put Wine back. */
    static String changed(File root) {
        long made = new File(root, MARK).lastModified();
        int all = 0, newer = 0;
        for (String folder : FOLDERS) {
            File[] files = folder(root, folder).listFiles();
            if (files != null) for (File f : files) {
                String target = target(f);
                if (target == null) continue;
                all++;
                if (new File(target).lastModified() > made) newer++;
            }
        }
        return newer + "/" + all;
    }

    /** The line for the session's events, once; null for an environment with its own copies. */
    static String takeNote() {
        String n = note;
        note = null;
        return n;
    }
}
