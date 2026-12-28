/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.regex.Pattern;

/**
 * Drive Z of the file manager ({@link com.winlator.cmod.FileManagerFragment}) is the app's own system: without it no game
 * starts, and its Wine folders hold links ("f:", "d:") to the phone's whole storage. It is shown and copied from, never
 * changed there. The C: drives inside it are the player's and open under their own name. Pure Java (JVM-testable).
 */
public final class AgvnDriveZ {
    /** What a C: drive holds: home/xuser-1/.wine/drive_c/... */
    private static final Pattern IN_DRIVE_C = Pattern.compile("home/[^/]+/\\.wine/drive_c/.+");

    private AgvnDriveZ() {}

    /**
     * {@code file} belongs to the system in {@code imageFs}: by where it really lies, or by the way the player came
     * (Z:, then ".wine/dosdevices/f:", then a folder of the phone's storage).
     */
    public static boolean holds(File file, File imageFs) {
        File parent = file.getAbsoluteFile().getParentFile();
        if (parent == null) return false;
        return below(file.getAbsolutePath(), imageFs.getAbsolutePath())
                || below(new File(AgvnFilePaste.real(parent), file.getName()).getPath(), AgvnFilePaste.real(imageFs).getPath());
    }

    private static boolean below(String path, String root) {
        if (!path.startsWith(root + File.separator)) return false;
        return !IN_DRIVE_C.matcher(path.substring(root.length() + 1).replace(File.separatorChar, '/')).matches();
    }
}
