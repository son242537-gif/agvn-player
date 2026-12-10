/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.winlator.cmod.container.Container;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * DXVK without the keyed mutex of a shared texture, for a game that needs the texture and cannot have the lock.
 * Electra Player hands each movie frame to the drawing device through a shared texture with a keyed mutex
 * ({@link AgvnElectra}). Wine makes the mutex of a semaphore it can export, which Turnip on KGSL cannot make: with
 * the memory shared the movies stayed green ("create_keyed_mutex Failed to create semaphore", then
 * "import_keyed_mutex No smeaphore handle" at every frame; POCO F8 Pro, 0.1.125, 10/12/2026). Hiding the driver's
 * semaphores stopped the game (0.1.126). DXVK itself goes on without a lock when it finds no
 * VK_KHR_win32_keyed_mutex ("AcquireSync: Not supported", S_OK): so the one place its d3d11.dll names that
 * extension is given another last letter in the container's copy, and DXVK never finds it. The copy is put back at
 * the next start of any other game: a container is shared. DXVK is zlib-licensed; the change is this one byte.
 */
public final class AgvnDxvkKeyedMutex {
    private static final String TAG = "AGVN";
    static final String DLL = ".wine/drive_c/windows/system32/d3d11.dll";
    /** Beside the dll while it is changed: a start of another game reads nothing else to know. */
    static final String MARK = ".agvn-no-keyed-mutex";
    private static final byte[] NAME = "VK_KHR_win32_keyed_mutex\0".getBytes(StandardCharsets.US_ASCII);
    private static final int LETTER = NAME.length - 2, LIMIT = 64 << 20;

    private AgvnDxvkKeyedMutex() {}

    /** After DXVK's files are in the container, before Wine starts: {@code off} for this start, else as made. */
    public static void apply(Container container, boolean off) {
        if (container == null) return;
        try {
            String said = set(new File(container.getRootDir(), DLL), off);
            if (said != null) Log.i(TAG, "DXVK keyed mutex: " + said);
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "DXVK keyed mutex not changed", e);
        }
    }

    /**
     * Pure: gives {@code dll} the wanted state and says what was done; null when nothing was (already so, no such
     * file, or a d3d11.dll that does not name the extension exactly once: WineD3D's, an older DXVK's).
     */
    static String set(File dll, boolean off) throws IOException {
        File mark = new File(dll.getPath() + MARK);
        if (!off && !mark.exists()) return null; // the common start: one look at the folder
        if (!dll.isFile() || dll.length() > LIMIT) {
            mark.delete();
            return null;
        }
        byte[] all = Files.readAllBytes(dll.toPath());
        byte[] from = NAME.clone(), to = NAME.clone();
        (off ? to : from)[LETTER] = 'X';
        int at = only(all, from);
        if (at < 0) { // already as wanted, or not DXVK's
            if (off && only(all, to) >= 0) mark.createNewFile();
            else mark.delete();
            return null;
        }
        if (off) mark.createNewFile(); // first: a start that is cut off here is still put back
        try (RandomAccessFile out = new RandomAccessFile(dll, "rw")) {
            out.seek(at + LETTER);
            out.write(to[LETTER]);
        }
        if (!off) mark.delete();
        return off ? "off for this game (its shared texture goes without a lock)" : "back as DXVK has it";
    }

    /** Where {@code what} is in {@code all} when it is there exactly once, else -1. */
    private static int only(byte[] all, byte[] what) {
        int found = -1;
        outer:
        for (int i = 0; i + what.length <= all.length; i++) {
            if (all[i] != what[0]) continue;
            for (int j = 1; j < what.length; j++) if (all[i + j] != what[j]) continue outer;
            if (found >= 0) return -1;
            found = i;
        }
        return found;
    }
}
