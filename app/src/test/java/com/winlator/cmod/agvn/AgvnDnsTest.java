/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

/** A network with no DNS server no longer closes the app as a game starts (upstream Ludashi 3b05b1e). */
public class AgvnDnsTest {
    @Test
    public void noServerIsTheFallbackNotACrash() throws Exception {
        assertEquals("8.8.4.4", AgvnDns.pick(null, "8.8.4.4"));
        assertEquals("8.8.4.4", AgvnDns.pick(Collections.emptyList(), "8.8.4.4"));
        assertEquals("8.8.4.4", AgvnDns.pick(Collections.singletonList(null), "8.8.4.4"));
        assertEquals("8.8.4.4", AgvnDns.first(null, "8.8.4.4"));
        InetAddress one = InetAddress.getByAddress(new byte[]{10, 0, 0, 1});
        InetAddress two = InetAddress.getByAddress("dns.example", new byte[]{9, 9, 9, 9});
        assertEquals("10.0.0.1", AgvnDns.pick(Arrays.asList(one, two), "8.8.4.4"));
        assertEquals("the address, never the name before it", "9.9.9.9", AgvnDns.pick(Arrays.asList(two), "8.8.4.4"));
    }

    @Test
    public void theLauncherAsksThroughIt() throws Exception {
        File f = new File("src/main/java/com/winlator/cmod/xenvironment/components/GuestProgramLauncherComponent.java");
        String launcher = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        assertTrue(launcher.contains("AgvnDns.first(connectivityManager, primaryDNS)"));
        assertTrue(!launcher.contains("dnsServers.get(0)"));
    }
}
