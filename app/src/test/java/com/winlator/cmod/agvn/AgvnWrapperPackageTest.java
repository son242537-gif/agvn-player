/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;

/**
 * The Vulkan wrapper's package and its fix for Android 17. A phone unpacks the package once and then compares only a
 * marker's name, so a changed package must come with a new name; the APK's own copies of the same code are built from
 * the fixed sources (what the fix does is tested by scripts/agvn/adrenotools/test-android17.py).
 */
public class AgvnWrapperPackageTest {
    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/" + path).toPath()), StandardCharsets.UTF_8);
    }

    /** The start of the name git has for the file: git hash-object. */
    private static String gitName(String asset) throws Exception {
        byte[] data = Files.readAllBytes(new File("src/main/assets/" + asset).toPath());
        MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
        sha1.update(("blob " + data.length + "\0").getBytes(StandardCharsets.US_ASCII));
        StringBuilder name = new StringBuilder();
        for (byte b : sha1.digest(data)) name.append(String.format("%02x", b & 0xff));
        return name.substring(0, 8);
    }

    @Test
    public void aChangedPackageReachesPhonesInUse() throws Exception {
        String activity = source("java/com/winlator/cmod/XServerDisplayActivity.java");
        String wrapper = gitName("graphics_driver/wrapper.tzst"), libs = gitName("graphics_driver/extra_libs.tzst");
        assertTrue("a new package needs its name in the marker: " + wrapper + " " + libs,
                activity.contains("usr/lib/.winlator-graphics-runtime-" + wrapper + "-" + libs + "-"));
        assertTrue(activity.contains("wrapper=" + wrapper + ";extra_libs=" + libs + ";layers=" + gitName("layers.tzst")));
    }

    @Test
    public void theAppsOwnCopiesAreBuiltFromTheFixedSources() throws Exception {
        String cmake = source("cpp/CMakeLists.txt");
        assertTrue(cmake.contains("include(agvn/adrenotools.cmake)"));
        assertFalse(cmake.contains("\nadd_subdirectory(adrenotools)"));
    }
}
