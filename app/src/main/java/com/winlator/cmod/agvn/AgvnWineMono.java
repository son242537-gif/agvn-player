/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.core.TarCompressorUtils;
import com.winlator.cmod.core.WineInfo;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Wine Mono, the .NET runtime Wine runs .NET (C#) programs with; without it Wine closes them at once ("Wine Mono is not
 * installed"). The app bundles Wine Mono's own release archive (44 MB) in the version the bundled Proton's mscoree.dll
 * asks for, and unpacks it (235 MB) where Proton's own build puts it, share/wine/mono/wine-mono-VERSION in the Wine
 * folder (mscoree.dll finds it through WINEDATADIR): once per Wine, and only for a game whose exe is a .NET program
 * ({@link #isDotNet}) or whose player chose the doctor's fix ({@link #EXTRA}, for a launcher that starts one).
 *
 * <p>Proton 10 and 11 ask for a newer version, a package of its own ({@link #part}). Until the app offers it
 * (AgvnNewParts.MONO), a game that needs .NET does not run on them and is not moved there ({@link #staysOnNine}).
 */
public final class AgvnWineMono {
    private static final String TAG = "AGVN";
    /** What Proton 9's mscoree.dll asks for, and what Proton 10's and 11's do. */
    static final String VERSION = "9.3.1", NEWER = "10.4.1";
    static final String ASSET = "wine-mono-" + VERSION + "-x86.tar.xz";
    /**
     * Bytes of the archive's files, for the progress; unpacking needs that much free space, and the margin. The newer
     * archive is the smaller one (40 MB, not 44) and is counted the same.
     */
    static final long UNPACKED_BYTES = 234_887_961L, MARGIN_BYTES = 64L << 20;
    /** Shortcut extra "1": the player chose the fix for "Wine Mono is not installed", so the next start unpacks it. */
    static final String EXTRA = "agvnWineMono";
    /** IMAGE_DIRECTORY_ENTRY_COM_DESCRIPTOR: the CLR header, which only a .NET program has. */
    private static final int CLR_DIRECTORY = 14;
    private static final String[] MSCOREE = {"aarch64-windows", "x86_64-windows", "i386-windows"};
    /** What the last start did about Wine Mono, for its session log ({@link #takeNote}); null when nothing. */
    private static volatile String note;
    /** Whether the game that started last needs .NET ({@link #prepare}). */
    private static volatile boolean needed;

    private AgvnWineMono() {}

    /**
     * Before Wine starts: unpacks Wine Mono for a game that needs it and lacks it, telling {@code status} how far it is
     * (null when done). Runs off the main thread and never throws: the game starts either way.
     */
    public static void prepare(Activity a, Shortcut s, String winePath, String exePath, Consumer<String> status) {
        note = null;
        needed = false;
        if (s == null || winePath == null || winePath.isEmpty()) return;
        try {
            String unix = AgvnExeRedirect.toUnixPath(exePath, s.container);
            needed = needs(s, unix != null ? new File(unix) : null);
            if (!needed) return;
            File wine = new File(winePath);
            String version = wantedVersion(wine);
            File dir = dir(wine, version);
            note = isInstalled(dir) ? "Game cần .NET: đã có Wine Mono " + version : install(a, wine, dir, version, status);
            Log.i(TAG, "Wine Mono: " + note + " (" + dir + ")");
        } catch (RuntimeException e) {
            Log.w(TAG, "Wine Mono not prepared", e);
        }
    }

    /** Unpacks the Wine Mono the Wine asks for into {@code dir} when the app has it and there is room; its log note. */
    private static String install(Activity a, File wine, File dir, String version, Consumer<String> status) {
        AgvnParts.Part part = part(version);
        if (part == null) {
            String other = version.isEmpty() ? "khác" : version, has = VERSION + (AgvnNewParts.MONO ? ", " + NEWER : "");
            return "Game cần .NET: bản Wine này cần Wine Mono " + other + ", app chỉ có " + has;
        }
        // a build without Wine Mono asks to download it; the game starts either way
        if (!AgvnPartDialog.await(a, part, UNPACKED_BYTES)) {
            return "Game cần .NET: chưa tải Wine Mono " + version;
        }
        long freeMb = wine.getUsableSpace() >> 20, neededMb = (UNPACKED_BYTES + MARGIN_BYTES) >> 20;
        if (freeMb < neededMb) {
            toast(a, a.getString(R.string.agvn_wine_mono_no_space, neededMb, freeMb));
            return "Không cài được Wine Mono " + version + ": máy còn trống " + freeMb + " MB, cần " + neededMb + " MB";
        }
        long start = System.currentTimeMillis();
        boolean ok = unpack(a, part, dir, p -> status.accept(a.getString(R.string.agvn_wine_mono_installing, p)));
        status.accept(null);
        long seconds = (System.currentTimeMillis() - start) / 1000;
        if (!ok) toast(a, a.getString(R.string.agvn_wine_mono_failed));
        return (ok ? "Đã cài" : "Không cài được") + " Wine Mono " + version + " cho game cần .NET (" + seconds + " s)";
    }

    /** The package with the Wine Mono {@code version} a Wine asks for, or null when the app has none. */
    static AgvnParts.Part part(String version) {
        if (VERSION.equals(version)) return AgvnParts.MONO;
        return AgvnNewParts.MONO && NEWER.equals(version) ? AgvnNewParts.MONO_10_4_1 : null;
    }

    /** True when {@code s} needs .NET: its {@code exe} is a .NET program, or its player chose the fix. */
    private static boolean needs(Shortcut s, File exe) {
        return "1".equals(s.getExtra(EXTRA)) || exe != null && isDotNet(exe);
    }

    /** True when Proton 10 and 11 would not run {@code s}: it needs .NET, and theirs is not offered. Reads its exe. */
    static boolean staysOnNine(Shortcut s) {
        return !AgvnNewParts.MONO && needs(s, AgvnEngineLogs.exe(s));
    }

    /** The same for the game on screen, as its start found it: nothing is read, so for the UI thread too. */
    static boolean staysOnNine() {
        return !AgvnNewParts.MONO && needed;
    }

    /**
     * True when the doctor can offer to install it for {@code s}: the game's Wine asks for a version the app has, and it
     * is not there yet.
     */
    static boolean offered(Context ctx, Shortcut s) {
        try {
            File wine = wineDir(ctx, s);
            String version = wine != null ? wantedVersion(wine) : "";
            return part(version) != null && !isInstalled(dir(wine, version));
        } catch (RuntimeException e) {
            Log.w(TAG, "Wine Mono: no Wine folder for " + s.name, e);
            return false;
        }
    }

    /** What the game about to start got, once, for its session log; null when it is not a .NET game. */
    static String takeNote() {
        String n = note;
        note = null;
        return n;
    }

    /** Where Wine Mono goes for the Wine in {@code wine}: its data folder, as Proton's own build does. */
    static File dir(File wine, String version) {
        return new File(wine, "share/wine/mono/wine-mono-" + version);
    }

    /** True when {@code dir} holds Wine Mono's runtime for 32-bit and for 64-bit programs. */
    static boolean isInstalled(File dir) {
        File bin = new File(dir, "bin");
        return new File(bin, "libmono-2.0-x86.dll").isFile() && new File(bin, "libmono-2.0-x86_64.dll").isFile();
    }

    /** True when {@code exe} is a .NET program: a PE file with a CLR header. */
    static boolean isDotNet(File exe) {
        try (RandomAccessFile raf = new RandomAccessFile(exe, "r")) {
            byte[] dos = AgvnPeCheck.read(raf, 0, 64);
            if (dos == null || dos[0] != 'M' || dos[1] != 'Z') return false;
            long pe = AgvnPeCheck.u32(dos, 0x3c);
            byte[] nt = AgvnPeCheck.read(raf, pe, 26);
            if (nt == null || nt[0] != 'P' || nt[1] != 'E' || nt[2] != 0 || nt[3] != 0) return false;
            int optionalSize = AgvnPeCheck.u16(nt, 20), magic = AgvnPeCheck.u16(nt, 24);
            int dirs = magic == 0x10b ? 96 : magic == 0x20b ? 112 : -1; // data directories, in the optional header
            int entry = dirs + CLR_DIRECTORY * 8;
            if (dirs < 0 || entry + 8 > optionalSize) return false;
            byte[] optional = AgvnPeCheck.read(raf, pe + 24, entry + 8);
            return optional != null && AgvnPeCheck.u32(optional, dirs - 4) > CLR_DIRECTORY
                    && AgvnPeCheck.u32(optional, entry) != 0 && AgvnPeCheck.u32(optional, entry + 4) != 0;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** The Wine Mono version the mscoree.dll of the Wine in {@code wine} looks for, e.g. "9.3.1"; "" when unknown. */
    static String wantedVersion(File wine) {
        for (String arch : MSCOREE) {
            File dll = new File(wine, "lib/wine/" + arch + "/mscoree.dll");
            try {
                String version = dll.isFile() ? versionIn(Files.readAllBytes(dll.toPath())) : "";
                if (!version.isEmpty()) return version;
            } catch (IOException | RuntimeException e) {
                Log.w(TAG, "cannot read " + dll, e);
            }
        }
        return "";
    }

    /** The digits and dots after "\wine-mono-" in UTF-16 text (mscoree's folder name for Wine Mono); "" when none. */
    static String versionIn(byte[] data) {
        byte[] key = "\\wine-mono-".getBytes(StandardCharsets.UTF_16LE);
        search:
        for (int i = 0; i + key.length <= data.length; i++) {
            for (int k = 0; k < key.length; k++) if (data[i + k] != key[k]) continue search;
            StringBuilder version = new StringBuilder();
            for (int j = i + key.length; j + 1 < data.length && data[j + 1] == 0; j += 2) {
                char c = (char) data[j];
                if (c != '.' && (c < '0' || c > '9')) break;
                version.append(c);
            }
            if (version.length() > 0) return version.toString();
        }
        return "";
    }

    /** Unpacks the archive beside {@code dir} first, so a cut-short unpack (storage full) never looks installed. */
    private static boolean unpack(Context ctx, AgvnParts.Part from, File dir, IntConsumer percent) {
        File part = new File(dir.getParentFile(), "." + dir.getName() + ".part");
        FileUtils.delete(part);
        if (!part.mkdirs()) return false;
        long[] done = {0};
        int[] shown = {-1};
        boolean ok = AgvnParts.extract(ctx, from, TarCompressorUtils.Type.XZ, part, (file, size) -> {
            done[0] += Math.max(size, 0);
            int p = (int) Math.min(99, done[0] * 100 / UNPACKED_BYTES);
            if (p != shown[0]) percent.accept(shown[0] = p);
            return file;
        });
        File top = new File(part, dir.getName()); // the archive's one folder, wine-mono-VERSION
        if (ok && isInstalled(top)) FileUtils.delete(dir); // what a half copy may have left
        ok = ok && isInstalled(top) && top.renameTo(dir);
        FileUtils.delete(part);
        if (ok) AgvnParts.unpacked(ctx, from);
        return ok;
    }

    /** The folder of the Wine the game's container runs, or null when it is not known. */
    static File wineDir(Context ctx, Shortcut s) {
        String version = s.container.getWineVersion();
        ContentsManager contents = new ContentsManager(ctx);
        if (!WineInfo.isMainWineVersion(version)) contents.syncContents();
        String path = WineInfo.fromIdentifier(ctx, contents, version).path;
        return path == null || path.isEmpty() ? null : new File(path);
    }

    private static void toast(Activity a, String text) {
        a.runOnUiThread(() -> Toast.makeText(a, text, Toast.LENGTH_LONG).show());
    }
}
