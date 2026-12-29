/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * The phone's own storage, then its memory cards and USB drives. From Android 11 on "/storage" may not let an app list
 * it, though the card in it can be opened: Android is asked for its volumes too.
 */
final class AgvnStorageVolumes {
    private static volatile Context app;

    private AgvnStorageVolumes() {}

    static void init(Context context) {
        app = context;
    }

    static List<File> all() {
        List<File> volumes = new ArrayList<>();
        volumes.add(Environment.getExternalStorageDirectory());
        StorageManager storage = Build.VERSION.SDK_INT >= 30 && app != null ? app.getSystemService(StorageManager.class) : null;
        if (storage != null) for (StorageVolume v : storage.getStorageVolumes()) if (!v.isPrimary()) add(volumes, v.getDirectory());
        File[] mounted = new File("/storage").listFiles();
        if (mounted != null) for (File f : mounted)
            if (!f.getName().equals("emulated") && !f.getName().equals("self")) add(volumes, f);
        return volumes;
    }

    private static void add(List<File> volumes, File volume) {
        if (volume != null && !volumes.contains(volume) && volume.isDirectory() && volume.canRead()) volumes.add(volume);
    }
}
