/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.net.NetworkCapabilities;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/** The update's download when the network goes and comes, against a host on this computer. */
public class AgvnUpdateFetchTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private AgvnPartHost host;
    private File apk;
    private long waitBefore, patienceBefore, lookBefore;
    private final AtomicBoolean usable = new AtomicBoolean(true);
    private final AgvnUpdateFetch fetch = new AgvnUpdateFetch(usable::get);

    @Before
    public void setUp() throws IOException {
        byte[] file = new byte[3_000_000];
        new Random(7).nextBytes(file);
        host = new AgvnPartHost(file);
        apk = new File(tmp.getRoot(), "AGVN-Player-9.apk");
        waitBefore = AgvnPartFetch.waitMs;
        patienceBefore = AgvnUpdateFetch.patienceMs;
        lookBefore = AgvnUpdateFetch.lookMs;
        AgvnPartFetch.waitMs = 1;
        AgvnUpdateFetch.patienceMs = 5000;
        AgvnUpdateFetch.lookMs = 0;
    }

    @After
    public void tearDown() throws IOException {
        AgvnPartFetch.waitMs = waitBefore;
        AgvnUpdateFetch.patienceMs = patienceBefore;
        AgvnUpdateFetch.lookMs = lookBefore;
        host.close();
    }

    private void download(AgvnPartFetch.Progress progress) throws IOException {
        fetch.download(host.url(), host.file.length, apk, progress);
    }

    /** Wi-Fi is lost halfway: nothing more is asked of the host until it is back, and then only the rest. */
    @Test
    public void itWaitsForTheNetworkAndGoesOn() throws Exception {
        long[] stopped = {0};
        int[] waited = {0};
        download((have, size) -> {
            if (usable.get() && stopped[0] == 0) {
                stopped[0] = have;
                usable.set(false);
            } else if (!usable.get()) {
                assertEquals("nothing comes over a network it may not use", 1, host.asked.size());
                if (++waited[0] > 5) usable.set(true);
            }
        });
        assertArrayEquals(host.file, Files.readAllBytes(apk.toPath()));
        assertTrue(waited[0] > 5);
        assertEquals("[GET /f, GET /f Range=bytes=", host.asked.toString().substring(0, 28));
        assertTrue(fetch.verify(apk, host.file.length, host.sha256()));
        assertFalse(fetch.verify(apk, host.file.length, host.sha256().replace('a', 'b')));
    }

    /** More breaks than {@link AgvnPartFetch#TRIES}: once some of it came, it is worth going on. */
    @Test
    public void aHostThatWasReachedIsTriedForLonger() throws Exception {
        host.cutAfter = 1_000_000;
        host.cuts = 1;
        host.hangUps = 4 * AgvnPartFetch.TRIES;
        download((have, size) -> { });
        assertEquals(0, host.hangUps);
        assertArrayEquals(host.file, Files.readAllBytes(apk.toPath()));
    }

    @Test
    public void itGivesUpWithoutTheNetworkAndKeepsWhatCame() throws Exception {
        AgvnUpdateFetch.patienceMs = 50;
        try {
            download((have, size) -> usable.set(false));
            fail();
        } catch (AgvnUpdateFetch.WaitedOut expected) { // the player hears that no network came, not that one broke off
            assertTrue(apk.length() > 0 && apk.length() < host.file.length);
        }
    }

    @Test
    public void aServerNeverReachedIsSaidAtOnce() throws Exception {
        host.close();
        AgvnUpdateFetch.patienceMs = 60_000;
        long began = System.nanoTime();
        try {
            download((have, size) -> { });
            fail();
        } catch (IOException expected) {
            assertTrue("not after the patience", System.nanoTime() - began < 50_000_000_000L);
        }
    }

    @Test
    public void cancellingEndsItAlsoWhileItWaits() throws Exception {
        for (boolean waiting : new boolean[]{false, true}) {
            AgvnUpdateFetch one = new AgvnUpdateFetch(() -> !waiting);
            try {
                one.download(host.url(), host.file.length, apk, (have, size) -> one.cancel());
                fail();
            } catch (AgvnPartFetch.Stopped expected) {
                assertTrue(one.isCancelled());
            }
            try {
                one.verify(apk, apk.length(), host.sha256());
                fail();
            } catch (AgvnPartFetch.Stopped expected) {
                // the check of hundreds of MB ends too
            }
        }
    }

    /** What only a phone runs: the player's yes comes before mobile data, and the app's own service keeps it going. */
    @Test
    public void mobileDataNeedsAYesAndTheServiceIsDeclared() throws Exception {
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        String start = source(dir + "AgvnUpdateInstall.java");
        assertTrue(start.contains("AgvnPartDialog.metered(activity)") && start.contains("begin(activity, info, patch, apk, false, hidden)"));
        assertTrue(source("src/main/AndroidManifest.xml").contains("com.winlator.cmod.agvn.AgvnUpdateService"));
        assertTrue(source("src/main/java/com/winlator/cmod/MainActivity.java").contains("AgvnUpdateEnd.onResume(this)"));
    }

    /** Hotspots and Wi-Fi under a VPN are paid by the byte for Android: not mobile data, so no Wi-Fi was lost. */
    @Test
    public void wifiPaidByTheByteIsNotMobileData() {
        int cellular = NetworkCapabilities.TRANSPORT_CELLULAR, wifi = NetworkCapabilities.TRANSPORT_WIFI;
        int vpn = NetworkCapabilities.TRANSPORT_VPN;
        assertTrue(AgvnUpdateDownload.overWifi(t -> t == wifi));
        assertTrue(AgvnUpdateDownload.overWifi(t -> t == wifi || t == vpn));
        assertFalse(AgvnUpdateDownload.overWifi(t -> t == cellular));
        assertFalse(AgvnUpdateDownload.overWifi(t -> t == cellular || t == vpn));
        assertFalse("both at once: some of it may be mobile data", AgvnUpdateDownload.overWifi(t -> t != vpn));
    }

    private static String source(String path) throws IOException {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }
}
