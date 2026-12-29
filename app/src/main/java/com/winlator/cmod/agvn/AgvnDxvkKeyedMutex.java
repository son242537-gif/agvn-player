/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.winlator.cmod.container.Container;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.TreeMap;

/**
 * DXVK without the keyed mutex of a shared texture, for a game that needs the texture and cannot have the lock.
 * Electra Player hands each movie frame to the drawing device through a shared texture with a keyed mutex
 * ({@link AgvnElectra}). Wine makes the mutex of a semaphore it can export, which Turnip on KGSL cannot make: with
 * the memory shared the movies stayed green ("create_keyed_mutex Failed to create semaphore", then
 * "import_keyed_mutex No smeaphore handle" at every frame; POCO F8 Pro, 0.1.125, 10/12/2026). Hiding the driver's
 * semaphores stopped the game (0.1.126). DXVK itself goes on without a lock when it finds no
 * VK_KHR_win32_keyed_mutex ("AcquireSync: Not supported", S_OK): so the one place its d3d11.dll names that
 * extension is given another last letter in the container's copy, and DXVK never finds it. The copy is put back at
 * the next start of any other game: a container is shared.
 * <p>
 * That left out more than the lock. DXVK's ReleaseSync also waits until the GPU has written the texture, and without
 * the extension it returns before that (d3d11_resource.cpp, v2.3.1), so the drawing device may read a frame half
 * written, as two devices on a PC with this DXVK did (scripts/agvn/dxvk/shared-texture-test.py). {@link #WAIT} gives
 * ReleaseSync its wait back, no lock. The movies' stripes had another reason ({@link AgvnMovieRows}).
 * DXVK is zlib-licensed; the changes are these few bytes.
 */
public final class AgvnDxvkKeyedMutex {
    private static final String TAG = "AGVN";
    static final String DLL = ".wine/drive_c/windows/system32/d3d11.dll";
    /** Beside the dll while it is changed: a start of another game reads nothing else to know. */
    static final String MARK = ".agvn-no-keyed-mutex";
    private static final int LIMIT = 64 << 20;
    /** A place in the dll: its bytes as DXVK has them, and as a game without the lock gets them. */
    private static final byte[][] NAME = {"VK_KHR_win32_keyed_mutex\0".getBytes(StandardCharsets.US_ASCII),
            "VK_KHR_win32_keyed_muteX\0".getBytes(StandardCharsets.US_ASCII)};
    /**
     * ReleaseSync in the app's two 64-bit builds of DXVK 2.3.1, as machine code: first the way out for a device without
     * the extension, which is closed, then, behind the wait, the call that lets go of the lock, which becomes S_OK.
     */
    static final String[][][] WAIT = {
            { // x64: "jne" -> "jmp"; "call rax" -> "xor eax, eax"
                    {"31c0 80791900 4889cb 4889d7 7510", "31c0 80791900 4889cb 4889d7 eb10"},
                    {"488b4958 488b4918 ffd0 f7d8", "488b4958 488b4918 31c0 f7d8"}},
            { // arm64ec: "b.ne" -> "nop"; Wine's look at where x11 leads -> "nop", "blr x11" -> "mov w0, wzr"
                    {"08644039 1f050071 21140054 f50300aa", "08644039 1f050071 1f2003d5 f50300aa"},
                    {"a80240f9 00013fd6 e20313aa 60013fd6 28008052", "a80240f9 1f2003d5 e20313aa e0031f2a 28008052"}}};
    private static volatile String note;

    private AgvnDxvkKeyedMutex() {}

    /** After DXVK's files are in the container, before Wine starts: {@code off} for this start, else as made. */
    public static void apply(Container container, boolean off) {
        note = null;
        if (container == null) return;
        try {
            String said = set(new File(container.getRootDir(), DLL), off, AgvnElectra.waits());
            if (off) note = said != null ? said : ", DXVK giữ nguyên (không phải bản app biết đổi)";
            if (said != null) Log.i(TAG, "DXVK keyed mutex" + said);
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "DXVK keyed mutex not changed", e);
        }
    }

    /**
     * Pure: gives {@code dll} the wanted state. With {@code off}, says what the dll does now; null when that is nothing
     * (no such file, or a d3d11.dll that does not name the extension exactly once: WineD3D's, an older DXVK's).
     */
    static String set(File dll, boolean off, boolean wait) throws IOException {
        File mark = new File(dll.getPath() + MARK);
        if (!off && !mark.exists()) return null; // the common start: one look at the folder
        byte[] all = dll.isFile() && dll.length() <= LIMIT ? Files.readAllBytes(dll.toPath()) : new byte[0];
        int name = only(all, NAME);
        if (name < 0) {
            mark.delete();
            return null;
        }
        Map<Integer, byte[]> writes = new TreeMap<>();
        put(all, name, NAME, off, writes);
        boolean waits = false;
        for (String[][] build : WAIT) {
            byte[][] out = bytes(build[0]), call = bytes(build[1]);
            int outAt = only(all, out), callAt = only(all, call);
            if (outAt < 0 || callAt < 0) continue; // one without the other would call nothing
            put(all, outAt, out, off && wait, writes);
            put(all, callAt, call, off && wait, writes);
            waits = off && wait;
        }
        if (off) mark.createNewFile(); // first: a start that is cut off here is still put back
        if (!writes.isEmpty()) {
            AgvnWineLinks.own(dll); // not in Wine's own file, should it ever name the extension
            try (RandomAccessFile file = new RandomAccessFile(dll, "rw")) {
                for (Map.Entry<Integer, byte[]> w : writes.entrySet()) {
                    file.seek(w.getKey());
                    file.write(w.getValue());
                }
            }
        }
        if (!off) mark.delete();
        return !off ? null : ", DXVK không dùng khoá của texture chia sẻ"
                + (waits ? ", chờ GPU ghi xong từng khung phim" : ", không chờ GPU ghi xong khung phim");
    }

    /** Adds what makes {@code place}, found at {@code at}, the changed one or the made one; nothing when it is. */
    private static void put(byte[] all, int at, byte[][] place, boolean changed, Map<Integer, byte[]> writes) {
        byte[] want = place[changed ? 1 : 0];
        if (!isAt(all, at, want)) writes.put(at, want);
    }

    /** Where {@code place} is in {@code all}, in either form, when it is there exactly once, else -1. */
    private static int only(byte[] all, byte[][] place) {
        int found = -1;
        for (int i = 0; i + place[0].length <= all.length; i++) {
            if (all[i] != place[0][0] || !isAt(all, i, place[0]) && !isAt(all, i, place[1])) continue;
            if (found >= 0) return -1;
            found = i;
        }
        return found;
    }

    private static boolean isAt(byte[] all, int at, byte[] what) {
        for (int j = 0; j < what.length; j++) if (all[at + j] != what[j]) return false;
        return true;
    }

    /** {@code place}'s two forms, written as hex. */
    static byte[][] bytes(String[] place) {
        byte[][] out = new byte[2][];
        for (int f = 0; f < 2; f++) {
            String hex = place[f].replace(" ", "");
            out[f] = new byte[hex.length() / 2];
            for (int i = 0; i < out[f].length; i++) {
                out[f][i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
            }
        }
        return out;
    }

    /** What the session's events say of the dll after {@link AgvnElectra}'s line, once; "" when nothing was asked. */
    static String takeNote() {
        String n = note;
        note = null;
        return n == null ? "" : n;
    }
}
