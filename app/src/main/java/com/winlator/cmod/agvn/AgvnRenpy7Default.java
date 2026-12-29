/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Whether "Thêm game" puts a new Ren'Py 6 or 7 game on "Chạy nhẹ" (Ren'Py 7.8.7, {@link AgvnRenpy7}) by itself.
 * {@link #ON} is the only switch, off until enough such games were played on phones: the player tries one with "Cách
 * chạy". Once it is on, a new game goes there when nothing in its folder speaks against it ({@link #fits}). A game in
 * the library stays as it runs, one that does not pass goes to Windows as now, and both have "Cách chạy" to change it.
 */
final class AgvnRenpy7Default {
    static final boolean ON = false;

    /** Enough of a compiled script for its first slot to begin in. */
    private static final int HEAD = 4096;

    private AgvnRenpy7Default() {}

    /**
     * As "Thêm game" shows {@code box}, which says {@code text}: looks through a new game's folder off the main thread,
     * and says so when the game goes to "Chạy nhẹ". The import comes after it, as {@link AgvnImportDialog#IO} does one
     * thing at a time.
     */
    static void look(Activity a, AgvnGameImporter.Candidate c, boolean inLibrary, AlertDialog box, String text) {
        if (!asks(ON, c, inLibrary)) return;
        AgvnImportDialog.IO.execute(() -> {
            try {
                if (!AgvnRenpyGame.onRenpy7(a, c.gameDir) || !fits(c.gameDir)) return;
                c.onRenpy7 = true;
                a.runOnUiThread(() -> {
                    if (box.isShowing()) box.setMessage(text + "\n" + a.getString(R.string.agvn_import_preview_html));
                });
            } catch (RuntimeException e) {
                Log.w("AGVN", "Ren'Py game not looked through", e);
            }
        });
    }

    /** A Ren'Py game new to the library, which neither its profile nor the file picked by hand (.bat) sends elsewhere. */
    static boolean asks(boolean on, AgvnGameImporter.Candidate c, boolean inLibrary) {
        return on && !inLibrary && c.engine == GameExeResolver.Engine.RENPY && c.profile.runner == null
                && GameExeResolver.isExe(c.exe);
    }

    /**
     * True when nothing in the game's folder is known to stop on Ren'Py 7.8.7. The game says which Ren'Py made it, 7.8
     * at the latest: Ren'Py goes by that to behave as the game expects. Its archives and compiled scripts are as Ren'Py
     * writes them; a changed Ren'Py, which only the game has, may write its own. It has no Live2D model (no library for
     * one here), no Windows library and no Python packages of its own, which were picked for a PC.
     */
    static boolean fits(File gameDir) {
        File game = new File(gameDir, "game");
        int[] v = AgvnRenpyWine.version(FileUtils.readString(new File(game, "script_version.txt")));
        boolean known = v != null && (v[0] == 6 || v[0] == 7 && v[1] <= 8);
        return known && !new File(game, "python-packages").isDirectory() && folder(game);
    }

    /** {@code dir}, in game/, and the folders in it; true for a file without an extension too. */
    private static boolean folder(File dir) {
        String[] names = dir.list();
        if (names == null) return true;
        boolean script = false; // one is enough: they were all compiled by the same Ren'Py
        for (String n : names) {
            File f = new File(dir, n);
            if (windowsOnly(n)) return false;
            if (n.endsWith(".rpa") && !archive(f) || n.indexOf('.') < 0 && !folder(f)) return false;
            if (script || !n.endsWith(".rpyc")) continue;
            script = true;
            if (!compiled(AgvnRpaArchive.read(f, head(n, 0, f.length(), new byte[0]), HEAD))) return false;
        }
        return true;
    }

    private static boolean archive(File rpa) {
        Map<String, AgvnRpaArchive.Entry> packed = AgvnRpaArchive.index(rpa);
        AgvnRpaArchive.Entry script = null;
        for (AgvnRpaArchive.Entry e : packed.values()) {
            if (windowsOnly(e.name)) return false;
            if (e.name.endsWith(".rpyc") && e.prefix.length <= HEAD) script = e;
        }
        return !packed.isEmpty() && (script == null
                || compiled(AgvnRpaArchive.read(rpa, head(script.name, script.offset, script.length, script.prefix), HEAD)));
    }

    private static AgvnRpaArchive.Entry head(String name, long offset, long length, byte[] prefix) {
        return new AgvnRpaArchive.Entry(name, offset, Math.min(length, HEAD), prefix);
    }

    private static boolean windowsOnly(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.endsWith(".moc3") || n.endsWith(".dll") || n.endsWith(".pyd");
    }

    /**
     * Pure: {@code head}, the first bytes of a .rpyc, is Ren'Py's: a pickle packed with zlib, which the first slot of a
     * "RENPY RPC2" file points at and which is all there is in an older one.
     */
    static boolean compiled(byte[] head) {
        if (head == null) return false;
        boolean slots = new String(head, 0, Math.min(10, head.length), StandardCharsets.ISO_8859_1).equals("RENPY RPC2");
        Inflater zlib = new Inflater();
        try {
            int at = slots ? ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN).getInt(14) : 0; // after the slot's number
            byte[] first = new byte[1];
            zlib.setInput(head, at, head.length - at);
            return zlib.inflate(first) == 1 && first[0] == (byte) 0x80;
        } catch (DataFormatException | RuntimeException e) {
            return false; // cut short, or in a form of its own
        } finally {
            zlib.end();
        }
    }
}
