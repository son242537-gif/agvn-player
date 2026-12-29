/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipOutputStream;

/** The zips of "Sao lưu" until 12/2026, which are on the players' phones: paths in the Windows user folder, no marker. */
final class AgvnOldBackup {
    private static final String LEFT_OUT = "(?i)AppData/Local/(Temp|CrashDumps)/.*|Desktop/.*\\.(lnk|desktop|url)";

    private AgvnOldBackup() {}

    /** Zips the files under {@code roots} of {@code profile} as the app did, null: under all of it; returns how many. */
    static int write(File profile, List<String> roots, File zip) throws IOException {
        TreeSet<String> names = new TreeSet<>();
        for (String root : roots != null ? roots : Collections.singletonList("")) {
            Path start = profile.toPath().resolve(root);
            if (Files.exists(start)) try (Stream<Path> all = Files.walk(start)) {
                names.addAll(all.filter(Files::isRegularFile).map(f -> profile.toPath().relativize(f).toString().replace('\\', '/'))
                        .filter(rel -> !rel.matches(LEFT_OUT) && (roots != null || !AgvnSaveBackups.stray(rel))).collect(Collectors.toList()));
            }
        }
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip))) {
            for (String name : names) {
                File file = new File(profile, name);
                out.putNextEntry(AgvnSaveCopy.zipEntry(name, file));
                Files.copy(file.toPath(), out);
                out.closeEntry();
            }
        }
        return names.size();
    }

    /** The newest copy in {@code dir} of the saves as the player had them, or null. */
    static File latest(File dir) {
        return first(dir, false);
    }

    /** The newest copy of saves that others took the place of, or null. */
    static File latestKept(File dir) {
        return first(dir, true);
    }

    private static File first(File dir, boolean kept) {
        for (File zip : AgvnSaveBackups.list(dir)) if (AgvnSaveBackups.kept(zip.getName()) == kept) return zip;
        return null;
    }
}
