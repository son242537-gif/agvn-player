/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Proton 10, the second Wine: what of its package is unpacked, and the name the app knows it by. */
public class AgvnWine10Test {
    @Test
    public void filesNothingLoadsAreLeftOut() {
        // Windows import libraries, copied into every container's system32 otherwise
        assertTrue(AgvnWine10.skip("lib/wine/i386-windows/libkernel32.a"));
        assertTrue(AgvnWine10.skip("./lib/wine/aarch64-windows/libmfplat.a"));
        // lib/ is not on the library path: its Wayland and Mesa libraries are for the package's Wayland driver
        assertTrue(AgvnWine10.skip("lib/libvulkan_freedreno_wayland_a8xx.so"));
        assertTrue(AgvnWine10.skip("lib/libgallium-26.3.0-devel.so"));
        assertTrue(AgvnWine10.skip("lib/libEGL.so.1"));
        assertTrue(AgvnWine10.skip("share/vulkan/icd.d/freedreno_icd.aarch64.json"));
        // Wine itself stays: its DLLs, its Unix libraries, its data, the prefix
        assertFalse(AgvnWine10.skip("lib/wine/i386-windows/mfplat.dll"));
        assertFalse(AgvnWine10.skip("lib/wine/aarch64-unix/winegstreamer.so"));
        assertFalse(AgvnWine10.skip("lib/wine/aarch64-unix/winex11.so"));
        assertFalse(AgvnWine10.skip("lib/wine/"));
        assertFalse(AgvnWine10.skip("bin/wine"));
        assertFalse(AgvnWine10.skip("share/wine/wine.inf"));
        assertFalse(AgvnWine10.skip("prefixPack.txz"));
        assertFalse(AgvnWine10.skip("profile.json"));
    }

    @Test
    public void theNameTheAppKnowsItBy() {
        // ContentsManager.getEntryName: type, versionName and versionCode of the package's profile.json
        assertEquals(AgvnNewParts.PROTON10 ? "Proton-10.0-4-arm64ec-21" : "Proton-10.0-4-arm64ec-9", AgvnWine10.IDENTIFIER);
        // WineInfo.fromIdentifier drops "-<versionCode>" and reads proton-<version>-<arch>
        String wine = AgvnWine10.IDENTIFIER.replaceFirst("-\\d+$", "").toLowerCase(java.util.Locale.ROOT);
        assertTrue(wine.matches("^(wine|proton)-([0-9.]+)-?([0-9.]+)?-(x86|x86_64|arm64ec)$"));
    }

    @Test
    public void ffmpegDecodesTheSoundOfAMovieNotSteamsConverter() throws Exception {
        // GStreamer 1.26 (gstpluginfeature.c): "name:rank" between commas, a rank it cannot read is left out in silence
        Map<String, Integer> named = new HashMap<>();
        named.put("MARGINAL", 64);
        named.put("SECONDARY", 128);
        named.put("PRIMARY", 256);
        Map<String, Integer> ranks = new HashMap<>();
        for (String one : AgvnWine10.WMA_RANKS.split(",")) ranks.put(one.split(":")[0], named.get(one.split(":")[1]));
        // FFmpeg's names for WMA 1, 2, Pro, Lossless and Voice; Steam's protonaudioconverterbin has rank 65, they 64
        for (String codec : Arrays.asList("wmav1", "wmav2", "wmapro", "wmalossless", "wmavoice")) {
            assertTrue(codec, ranks.get("avdec_" + codec) > 65);
        }
        assertEquals(5, ranks.size());
        String launcher = new String(Files.readAllBytes(Paths.get("src/main/java/com/winlator/cmod/xenvironment/components/"
                + "GuestProgramLauncherComponent.java")), StandardCharsets.UTF_8);
        int put = launcher.indexOf("execEnvVars.put(\"GST_PLUGIN_FEATURE_RANK\", \"ximagesink:3000,\" + ");
        assertTrue("the launcher hands them to every Wine", put > 0
                && launcher.startsWith("com.winlator.cmod.agvn.AgvnWine10.WMA_RANKS)", launcher.indexOf(" + ", put) + 3));
        assertTrue("the game's own variables, put later, still win",
                launcher.indexOf("execEnvVars.putAll(this.envVars)") > put);
    }
}
