/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * "Tự sửa lỗi" for a game that stopped because MFC, OpenAL or PhysX is missing ({@link AgvnRuntimeKind}) and whose own
 * folder holds the installer of it: the DLLs are taken out of that installer and put beside the game's exe. The
 * installer never runs, nothing is downloaded, and no file of the game is replaced. The fix is a setting of the game
 * ({@link #EXTRA}, the DLLs Wine asked for), which "Vẫn còn lỗi" puts back as it does the others: at each start
 * {@link #atLaunch} puts the files there while it is on, and takes the app's own away when it is off. The app keeps a
 * copy of them, by which it knows them again.
 */
public final class AgvnRuntimeFiles {
    static final String EXTRA = "agvnRuntime";
    /** The finding's parameter: the DLL the installer is there for; it travels with the finding to the library. */
    static final String PARAM = "runtime";
    private static final String TAG = "AGVN", KEPT = "agvn-runtime", WORK = "agvn-runtime-work";
    private static volatile String note;

    private AgvnRuntimeFiles() {}

    /** A game ended for {@code f}, off the UI thread: is there an installer of the DLL it lacks in its folder? */
    static void into(AgvnProblemCatalog.Finding f, Shortcut s, List<String> lines) {
        String dll = f.params.get("1");
        AgvnRuntimeKind kind = f.id().equals("missing-dll") && dll != null ? AgvnRuntimeKind.of(dll) : null;
        File exe = kind != null ? AgvnMlangFix.exe(s) : null, dir = kind != null ? AgvnEngineLogs.gameDir(s) : null;
        if (exe == null || dir == null || !neededHere(lines, dll, exe.getName())) return;
        if (!kind.installers(dir, dll, x64(exe)).isEmpty()) f.params.put(PARAM, dll.toLowerCase(Locale.ROOT));
    }

    /**
     * Pure: a DLL beside {@code exe} helps: Wine's line about {@code dll} names that program or a DLL, not another
     * program in a folder of its own.
     */
    static boolean neededHere(List<String> lines, String dll, String exe) {
        for (String line : lines) {
            int at = line.indexOf("Library " + dll + " (which is needed by "), end = line.indexOf(") not found");
            if (at < 0 || end < at) continue;
            String by = line.substring(at, end).replace("\"", "");
            by = by.substring(by.lastIndexOf('\\') + 1);
            return by.equalsIgnoreCase(exe) || !by.toLowerCase(Locale.ROOT).endsWith(".exe");
        }
        return true;
    }

    /** "Lấy mfc100.dll từ bộ cài trong thư mục game", or null when {@link #into} found no installer of this kind. */
    static AgvnFixes.Fix fix(Context a, AgvnProblemCatalog.Finding finding, String id) {
        String dll = finding != null ? finding.params.get(PARAM) : null;
        return dll != null && AgvnRuntimeKind.of(dll) == AgvnRuntimeKind.byFix(id)
                ? new AgvnFixes.Fix(id, a.getString(R.string.agvn_nc_fix_runtime, dll), dll) : null;
    }

    /** Pure: {@code dll} added to the DLLs in {@code extra}. */
    static String with(String extra, String dll) {
        List<String> dlls = new ArrayList<>(list(extra));
        if (!dlls.contains(dll)) dlls.add(dll);
        return String.join(",", dlls);
    }

    private static List<String> list(String extra) {
        return extra == null || extra.isEmpty() ? new ArrayList<>() : Arrays.asList(extra.split(","));
    }

    /** Before Wine starts, off the UI thread, before GameDllOverrides reads the exe's folder. Never throws. */
    public static void atLaunch(Context ctx, Shortcut s, String exePath, Container container) {
        note = null;
        if (s == null || exePath == null) return;
        try {
            File gameDir = AgvnEngineLogs.gameDir(s);
            String unix = AgvnExeRedirect.toUnixPath(exePath, container);
            if (gameDir == null || unix == null) return;
            File kept = new File(new File(ctx.getFilesDir(), KEPT), Integer.toHexString(gameDir.getPath().hashCode()));
            File exe = new File(unix);
            List<String> dlls = list(s.getExtra(EXTRA));
            if (dlls.isEmpty()) {
                if (kept.isDirectory()) takeAway(kept, exe.getParentFile());
                return;
            }
            StringBuilder told = new StringBuilder();
            for (String dll : dlls) {
                if (!new File(kept, dll).isFile()) unpack(ctx, gameDir, dll, x64(exe), kept);
                told.append(told.length() > 0 ? "; " : "").append(dll)
                        .append(new File(kept, dll).isFile() ? "" : ": không có trong bộ cài nào ở thư mục game");
            }
            note = "Thư viện lấy từ bộ cài trong thư mục game: " + told + ". " + put(kept, exe.getParentFile());
            Log.i(TAG, note);
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "run-time files not prepared", e);
            note = "Thư viện lấy từ bộ cài trong thư mục game: không làm được (" + e + ")";
        }
    }

    /** The DLLs that go with {@code dll}, from the first installer in {@code gameDir} that has it, into {@code kept}. */
    private static void unpack(Context ctx, File gameDir, String dll, boolean x64, File kept) throws IOException {
        AgvnRuntimeKind kind = AgvnRuntimeKind.of(dll);
        File sevenZip = new File(ctx.getApplicationInfo().nativeLibraryDir, AgvnUnpackDialog.SEVEN_ZIP);
        if (kind == null || !sevenZip.isFile()) return;
        for (File installer : kind.installers(gameDir, dll, x64)) {
            File work = new File(ctx.getCacheDir(), WORK);
            FileUtils.delete(work); // of a start that was cut short
            try {
                if (!work.mkdirs()) throw new IOException("cannot create " + work);
                Map<String, File> found = new AgvnInstallerFiles(sevenZip, work, x64 ? 0x8664 : 0x14c,
                        name -> kind.goesWith(name, dll)).take(installer);
                if (keep(found, dll, kept)) return;
            } finally {
                FileUtils.delete(work);
            }
        }
    }

    /** {@code found} into {@code kept} when it has {@code dll}. */
    static boolean keep(Map<String, File> found, String dll, File kept) throws IOException {
        if (!found.containsKey(dll)) return false;
        if (!kept.isDirectory() && !kept.mkdirs()) throw new IOException("cannot create " + kept);
        for (Map.Entry<String, File> e : found.entrySet()) copy(e.getValue(), new File(kept, e.getKey()));
        return true;
    }

    /** The files of {@code kept} beside the exe; one the game has there already stays. What was done, for the log. */
    static String put(File kept, File beside) {
        List<String> there = new ArrayList<>(), own = new ArrayList<>(), failed = new ArrayList<>();
        File[] files = kept.listFiles();
        if (files != null) for (File f : files) {
            File to = new File(beside, f.getName());
            if (to.exists()) {
                (same(f, to) ? there : own).add(f.getName());
                continue;
            }
            try {
                copy(f, to);
                there.add(f.getName());
            } catch (IOException e) {
                failed.add(f.getName());
            }
        }
        return "Cạnh file chạy của game: " + there + (own.isEmpty() ? "" : ", game có sẵn: " + own)
                + (failed.isEmpty() ? "" : ", không ghi được: " + failed);
    }

    /** The fix was put back: the app's files beside the exe go, then its copies. Any other file stays. */
    static void takeAway(File kept, File beside) {
        File[] files = kept.listFiles();
        if (files != null) for (File f : files) {
            File there = new File(beside, f.getName());
            if (there.isFile() && same(f, there)) there.delete();
            f.delete();
        }
        kept.delete();
    }

    private static boolean same(File a, File b) {
        return a.length() == b.length() && AgvnMlangFix.same(FileUtils.read(a), FileUtils.read(b));
    }

    /** Whole or not at all: under another name first. */
    private static void copy(File from, File to) throws IOException {
        File part = new File(to.getPath() + ".agvn");
        try {
            java.nio.file.Files.copy(from.toPath(), part.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            if (part.length() != from.length() || !part.renameTo(to)) throw new IOException("cannot write " + to);
        } finally {
            part.delete();
        }
    }

    private static boolean x64(File exe) {
        return AgvnPeFacts.machine(exe) == 0x8664;
    }

    /** The line for the session's events, once; null when the fix is off. */
    static String takeNote() {
        String n = note;
        note = null;
        return n;
    }
}
