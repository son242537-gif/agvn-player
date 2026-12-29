/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.EnvVars;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

/** What the library itself stops is checked on Linux: scripts/agvn/nonet/run-test.sh. */
public class AgvnNoNetworkTest {
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();
    private final EnvVars env = new EnvVars();

    @Test
    public void aGameKeepsItsNetworkUnlessThePlayerSaysSo() throws IOException {
        tmp.newFile(AgvnNoNetwork.LIB);
        for (String chosen : new String[]{null, "", "0"})
            assertEquals("a.so", AgvnNoNetwork.preload(chosen, "a.so", tmp.getRoot().getPath(), env));
        assertFalse(env.has("ANDROID_DNS_MODE"));
        assertFalse(env.has("WINE_OPEN_WITH_ANDROID_BROWSER"));
        assertNull(AgvnNoNetwork.takeNote());
    }

    @Test
    public void theLibraryStandsFirst() throws IOException {
        File lib = tmp.newFile(AgvnNoNetwork.LIB);
        env.put("WINE_OPEN_WITH_ANDROID_BROWSER", "1");
        assertEquals(lib.getPath() + ":a.so", AgvnNoNetwork.preload("1", "a.so", tmp.getRoot().getPath(), env));
        assertEquals(lib.getPath(), AgvnNoNetwork.preload("1", "", tmp.getRoot().getPath(), env));
        assertEquals("local", env.get("ANDROID_DNS_MODE"));
        assertFalse("no page opens in the phone's browser", new AgvnWinePort(env, null).wanted());
        assertTrue(AgvnNoNetwork.takeNote().contains("không kết nối ra ngoài máy được"));
        assertNull(AgvnNoNetwork.takeNote());
    }

    @Test
    public void theLogSaysWhenItCannot() {
        assertEquals("a.so", AgvnNoNetwork.preload("1", "a.so", tmp.getRoot().getPath(), env));
        assertTrue(AgvnNoNetwork.takeNote().contains("KHÔNG chặn được"));
    }
}
