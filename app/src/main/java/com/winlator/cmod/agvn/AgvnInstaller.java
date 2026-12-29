/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * An installer where a game should be: setup.exe and its data, an .msi. The game is still packed in it, so "Thêm game"
 * passed such a folder by in silence, and an archive that held one was said to be a patch to copy into the game. Told by
 * its name, or by what the makers of installers leave in every one: Inno Setup and NSIS the name of their program in its
 * manifest, near the end of the exe and before the packed files, and WiX a section of its own. Pure Java except
 * {@link #tell}.
 */
final class AgvnInstaller {
    private static final Pattern NAMED = Pattern.compile("(setup|install(er)?)([ _.()\\d-].*)?\\.exe|.*\\.msi");
    /** Parts of Windows and disc menus that come with an installer or a game: neither. */
    private static final Pattern PART = Pattern.compile("redist|directx|dxwebsetup|dotnet|ndp\\d|oalinst|physx|autorun");
    private static final Set<String> PART_FOLDERS = new HashSet<>(
            Arrays.asList("_commonredist", "commonredist", "_redist", "redist", "directx"));
    private static final byte[][] MARKS = {"JR.Inno.Setup".getBytes(StandardCharsets.US_ASCII),
            "Nullsoft.NSIS".getBytes(StandardCharsets.US_ASCII)};
    private static final int TAIL = 256 << 10, DEPTH = 3, MAX_FOLDERS = 300;

    private AgvnInstaller() {}

    /** The installer in {@code dir} itself, when no other program is there or below: one of those may be the game. Else null. */
    static File in(File dir) {
        File found = null;
        File[] files = AgvnRgssGame.list(dir);
        Arrays.sort(files);
        for (File f : files) if (found == null && f.isFile() && is(f)) found = f;
        return found != null && !another(dir, DEPTH, new int[1]) ? found : null;
    }

    private static boolean another(File dir, int depthLeft, int[] visited) {
        if (visited[0]++ > MAX_FOLDERS) return true; // too much for an installer
        for (File f : AgvnRgssGame.list(dir)) {
            String name = f.getName().toLowerCase(Locale.ROOT);
            if (f.isDirectory()) {
                if (depthLeft > 0 && !PART_FOLDERS.contains(name) && another(f, depthLeft - 1, visited)) return true;
            } else if (name.endsWith(".exe") && !GameExeResolver.neverAGame(name) && !PART.matcher(name).find() && !is(f)) {
                return true;
            }
        }
        return false;
    }

    /** True for an installer of a program, not of a part of Windows and not an uninstaller. */
    static boolean is(File file) {
        String name = file.getName().toLowerCase(Locale.ROOT);
        if (GameExeResolver.neverAGame(name) || PART.matcher(name).find()) return false;
        return NAMED.matcher(name).matches() || name.endsWith(".exe") && made(file);
    }

    private static boolean made(File exe) {
        try (RandomAccessFile f = new RandomAccessFile(exe, "r")) {
            AgvnPeFacts.Header h = AgvnPeFacts.Header.read(f);
            if (h == null) return false;
            long end = 0;
            for (int i = 0; i < h.count; i++) {
                if (new String(h.table, i * 40, 8, StandardCharsets.US_ASCII).equals(".wixburn")) return true;
                end = Math.max(end, AgvnPeCheck.u32(h.table, i * 40 + 20) + AgvnPeCheck.u32(h.table, i * 40 + 16));
            }
            if (end <= 0 || f.length() <= end) return false; // nothing packed behind the program
            long from = Math.max(0, end - TAIL);
            byte[] tail = AgvnPeCheck.read(f, from, (int) (end - from));
            for (byte[] mark : MARKS) if (tail != null && AgvnUnityInput.indexOf(tail, tail.length, mark) >= 0) return true;
            return false;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** What {@code file} is and the two ways to the game in it. */
    static String words(Context ctx, File file) {
        return ctx.getString(R.string.agvn_nc_installer, AgvnImportTwin.where(ctx, file));
    }

    static void tell(Context ctx, File file) {
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.agvn_nc_installer_title)
                .setMessage(words(ctx, file))
                .setPositiveButton(R.string.agvn_close, null)
                .show();
    }
}
