/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;

/**
 * One of the app's own libraries, put where Wine finds it: written only when it is not there yet, or another version of
 * the app brought another one. libfakeinput.so (0.9 MB) was written at every start. The files' bytes are compared: an
 * installed library's time is the fixed one of the APK's entries, and two versions can have the same size.
 */
public final class AgvnLibCopy {
    private AgvnLibCopy() {}

    public static void update(File src, File dest) {
        if (!same(src, dest)) FileUtils.copy(src, dest);
    }

    static boolean same(File a, File b) {
        try {
            return a.length() == b.length() && Arrays.equals(Files.readAllBytes(a.toPath()), Files.readAllBytes(b.toPath()));
        } catch (IOException e) {
            return false; // not there
        }
    }
}
