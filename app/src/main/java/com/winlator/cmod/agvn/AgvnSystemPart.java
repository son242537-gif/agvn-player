/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One package of the APK that {@link AgvnSystemInstall} unpacks, and the folder it goes to. Pure Java. */
final class AgvnSystemPart {
    final String asset;
    final File folder;
    /** Bytes: the package in the APK, and the room its files take in {@link #folder}. */
    final long packed, unpacked;
    /** The system itself (imagefs), whose folder holds the other parts and what is the player's. */
    private final boolean root;

    private AgvnSystemPart(String asset, File folder, long packed, long unpacked, boolean root) {
        this.asset = asset;
        this.folder = folder;
        this.packed = packed;
        this.unpacked = unpacked;
        this.root = root;
    }

    static AgvnSystemPart system(String asset, File root, long packed, long unpacked) {
        return new AgvnSystemPart(asset, root, packed, unpacked, true);
    }

    static AgvnSystemPart in(File folder, String asset, long packed, long unpacked) {
        return new AgvnSystemPart(asset, folder, packed, unpacked, false);
    }

    boolean isThere() {
        return list(folder).length > 0;
    }

    void remove() {
        for (File f : files()) FileUtils.delete(f);
    }

    /** What is there of it, in bytes; links are not followed (storage/ is the phone's). */
    long size() {
        long[] bytes = {0};
        SimpleFileVisitor<Path> count = new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                if (attributes.isRegularFile()) bytes[0] += attributes.size();
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException e) {
                return FileVisitResult.CONTINUE;
            }
        };
        for (File f : files()) {
            try {
                Files.walkFileTree(f.toPath(), count);
            } catch (IOException ignored) {
                // gone meanwhile
            }
        }
        return bytes[0];
    }

    /**
     * Its folder; for the system all that is in the root but the player's: home/ (the environments, with saves) and the
     * folders in opt/, the Protons they downloaded. The app's own Proton there is a part by itself.
     */
    private List<File> files() {
        if (!root) return Collections.singletonList(folder);
        List<File> files = new ArrayList<>();
        for (File f : list(folder)) {
            if (f.getName().equals("home")) continue;
            if (!f.getName().equals("opt")) files.add(f);
            else for (File in : list(f)) if (!in.isDirectory()) files.add(in);
        }
        return files;
    }

    private static File[] list(File dir) {
        File[] files = dir.listFiles();
        return files != null ? files : new File[0];
    }
}
