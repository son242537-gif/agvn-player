/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Wine's driver for graphics memory shared between two devices (sharedgpures.sys, the service SharedGpuResources),
 * put where Wine loads it from. The container made for Proton 9 arm64ec has the service in its registry and no such
 * file in C:\windows\system32\drivers, though the Wine itself brings one: the service never starts, and every
 * shared texture fails ("Failed to load module ...sharedgpures.sys; status=c0000135", then "create_gpu_resource
 * Failed to load open a shared resource handle" and DXVK's "Memory allocation failed" with room left). That, not
 * the driver, kept the movies of an Unreal game with Electra Player black or green: PUKEY GODDESS SHOT TRICK, POCO
 * F8 Pro (Adreno 830) and Xiaomi 25053RT47C (Adreno 825), read from the driver's full log of 0.1.124, 10/12/2026.
 * The file is copied from the game's own Wine when the container lacks it. Pure Java but the log.
 */
final class AgvnSharedGpu {
    static final String NAME = "sharedgpures.sys";
    /** Where a Wine keeps the driver its 64-bit programs' kernel side loads, and where the container wants it. */
    static final String IN_WINE = "lib/wine/aarch64-windows/" + NAME;
    static final String IN_CONTAINER = ".wine/drive_c/windows/system32/drivers/" + NAME;

    private AgvnSharedGpu() {}

    /**
     * True when {@code containerRoot} has the driver, already or as copied now from {@code wineDir}; false when the
     * Wine brings none (an x86_64 Wine keeps it elsewhere, and its container has the file) or the copy failed.
     */
    static boolean ensure(File wineDir, File containerRoot) {
        if (wineDir == null || containerRoot == null) return false;
        File to = new File(containerRoot, IN_CONTAINER), from = new File(wineDir, IN_WINE);
        if (to.isFile() && to.length() > 0) return true;
        if (!from.isFile() || !to.getParentFile().isDirectory()) return false;
        File half = new File(to.getPath() + ".part");
        try {
            Files.copy(from.toPath(), half.toPath(), StandardCopyOption.REPLACE_EXISTING);
            if (half.length() != from.length() || !half.renameTo(to)) throw new IOException("not written whole");
            Log.i("AGVN", NAME + " put into " + to.getParent());
            return true;
        } catch (IOException | RuntimeException e) {
            Log.w("AGVN", NAME + " not copied", e);
            half.delete();
            return false;
        }
    }
}
