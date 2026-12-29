/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Build;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * The phone's memory card: may a game go there? Android 9 and 10 let an app read a card, not write to it as to a folder,
 * so there nothing is tried. A card in FAT32 has no file above 4 GB. A stick on the USB port is no place for games: they
 * are gone when it is pulled out. Pure Java but {@link #find}.
 */
final class AgvnMemoryCard {
    /** The biggest file FAT32 can have. */
    static final long FAT32_LARGEST = (1L << 32) - 1;

    /** What speaks against a game on the card. */
    enum Fit { YES, NO_ROOM, OLD_ANDROID, BIG_FILE }

    final File root;
    final long free;
    /** "vfat", "exfat", "ext4"...; null when Android does not tell. */
    private final String type;
    private final int sdk;

    AgvnMemoryCard(File root, long free, String type, int sdk) {
        this.root = root;
        this.free = free;
        this.type = type;
        this.sdk = sdk;
    }

    /** The card with the most room; null when there is none. Slow: off the main thread. */
    static AgvnMemoryCard find() {
        List<File> volumes = AgvnGameImporter.storageVolumes();
        String mounts;
        try {
            mounts = new String(Files.readAllBytes(Paths.get("/proc/self/mounts")), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            mounts = "";
        }
        AgvnMemoryCard best = null;
        for (File volume : volumes.subList(1, volumes.size())) {
            String[] mount = mount(mounts, volume.getName());
            if (mount != null && isUsb(mount[0]) || volume.getTotalSpace() <= 0) continue;
            AgvnMemoryCard card = new AgvnMemoryCard(volume, volume.getUsableSpace(), mount != null ? mount[1] : null, Build.VERSION.SDK_INT);
            if (best == null || card.free > best.free) best = card;
        }
        return best;
    }

    /** The device and the file system of the volume {@code name} ("1234-ABCD") in {@code mounts}; null when it is not told. */
    static String[] mount(String mounts, String name) {
        for (String line : mounts.split("\n")) { // "/dev/block/vold/public:179,65 /mnt/media_rw/1234-ABCD vfat rw,..."
            String[] f = line.split(" ");
            if (f.length > 2 && f[1].equals("/mnt/media_rw/" + name)) return new String[]{f[0], f[2]};
        }
        return null;
    }

    /** Linux counts disks on USB as 8 (and 65 to 71), cards as 179. */
    static boolean isUsb(String device) {
        return device.matches(".*:(8|6[5-9]|7[01]),\\d+");
    }

    /** The games folder on it. */
    File games() {
        return new File(root, "AGVN");
    }

    /** For a game of {@code total} bytes, its biggest file {@code largest}. */
    Fit fit(long total, long largest) {
        if (total + AgvnUnpack.SPARE_BYTES > free) return Fit.NO_ROOM;
        if (!writable()) return Fit.OLD_ANDROID;
        return "vfat".equals(type) && largest > FAT32_LARGEST ? Fit.BIG_FILE : Fit.YES;
    }

    /** May the app write to it, and delete from it? */
    boolean writable() {
        return sdk >= 30;
    }

    boolean holds(File dir) {
        return dir.getPath().startsWith(root.getPath() + File.separator);
    }
}
