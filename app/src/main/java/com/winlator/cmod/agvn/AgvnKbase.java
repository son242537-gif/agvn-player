/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.regex.Pattern;

/**
 * The kernel driver of a Mali phone (kbase), which an open graphics driver talks to without root. Its version tells
 * whether that driver is safe there: on the chips from Mali-G615 on (architecture 11 to 13) one with an interface older
 * than 1.34 can hang the GPU when memory is nearly full (zenithblue-oss/panvk-kbase-android, 12/2026).
 */
final class AgvnKbase {
    private static final Pattern NEWER = Pattern.compile("Mali-G(615|620|715|720|725|925|1-)", Pattern.CASE_INSENSITIVE);

    private AgvnKbase() {}

    /** Pure: whether an open driver may be offered on {@code gpu} with a kernel driver {@code packed} ({@link #version}). */
    static boolean fits(String gpu, int packed) {
        if (gpu == null || packed == 0) return false;
        int major = packed >>> 16, minor = packed & 0xFFFF;
        return !NEWER.matcher(gpu).find() || major > 1 || major == 1 && minor >= 34;
    }

    /** "1.34"; "không đọc được" for 0. */
    static String name(int packed) {
        return packed == 0 ? "không đọc được" : (packed >>> 16) + "." + (packed & 0xFFFF);
    }

    /** The version now, 0 when it cannot be read. */
    static int read() {
        try {
            System.loadLibrary("winlator");
            return version();
        } catch (LinkageError e) {
            return 0;
        }
    }

    /** cpp/agvn/kbase.c: major << 16 | minor. */
    private static native int version();
}
