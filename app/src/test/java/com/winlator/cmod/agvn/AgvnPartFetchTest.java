/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.cmod.R;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Properties;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/** A part downloaded when a game needs it, against a host on this computer: whole, cut off and gone on, refused. */
public class AgvnPartFetchTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private AgvnPartHost host;
    private File part;
    private long waitBefore;
    private final AtomicBoolean go = new AtomicBoolean();

    @Before
    public void setUp() throws IOException {
        byte[] file = new byte[700_000];
        new Random(7).nextBytes(file);
        host = new AgvnPartHost(file);
        part = new File(tmp.newFolder(), "part.wcp.part");
        waitBefore = AgvnPartFetch.waitMs;
        AgvnPartFetch.waitMs = 5;
    }

    @After
    public void tearDown() throws IOException {
        AgvnPartFetch.waitMs = waitBefore;
        host.close();
    }

    private void download() throws IOException {
        AgvnPartFetch.download(host.url(), host.file.length, part, (have, size) -> { }, go);
    }

    @Test
    public void aWholeDownloadIsTheFile() throws Exception {
        long[] last = {0};
        AgvnPartFetch.download(host.url(), host.file.length, part, (have, size) -> last[0] = have, go);
        assertArrayEquals(host.file, Files.readAllBytes(part.toPath()));
        assertEquals(host.file.length, last[0]);
        assertTrue(AgvnPartFetch.verify(part, host.file.length, host.sha256(), go));
        assertFalse("another file's SHA-256", AgvnPartFetch.verify(part, host.file.length, sha('x'), go));
        assertFalse("another size", AgvnPartFetch.verify(part, host.file.length + 1, host.sha256(), go));
    }

    private static String sha(char c) {
        char[] hex = new char[64];
        Arrays.fill(hex, c);
        return new String(hex);
    }

    @Test
    public void aDownloadThatIsCutOffGoesOnFromWhereItWas() throws Exception {
        host.cutAfter = 200_000;
        host.cuts = 2;
        download();
        assertArrayEquals(host.file, Files.readAllBytes(part.toPath()));
        assertEquals("[GET /f, GET /f Range=bytes=200000-, GET /f Range=bytes=400000-]", host.asked.toString());
    }

    @Test
    public void theNextTryGoesOnWithWhatIsThere() throws Exception {
        Files.write(part.toPath(), Arrays.copyOf(host.file, 300_000));
        download();
        assertArrayEquals(host.file, Files.readAllBytes(part.toPath()));
        assertEquals("[GET /f Range=bytes=300000-]", host.asked.toString());
        host.asked.clear();
        download();
        assertTrue("whole already: nothing is asked", host.asked.isEmpty());
    }

    @Test
    public void aHostThatKeepsFailingEndsItAndWhatCameStays() throws Exception {
        host.cutAfter = 1000;
        host.cuts = 1;
        Thread closer = new Thread(() -> {
            while (part.length() < 1000) Thread.yield();
            try {
                host.close();
            } catch (IOException e) {
                // closed already
            }
        });
        closer.start();
        try {
            download();
            fail();
        } catch (AgvnPartFetch.Refused | AgvnPartFetch.Stopped e) {
            throw e;
        } catch (IOException e) {
            assertEquals(R.string.agvn_part_network, AgvnPartDialog.why(e));
        }
        closer.join();
        assertEquals(1000, part.length());
    }

    @Test
    public void aRefusalIsNotTriedAgain() throws Exception {
        host.refuse = 404;
        try {
            download();
            fail();
        } catch (AgvnPartFetch.Refused e) {
            assertEquals(404, e.status);
            assertEquals(R.string.agvn_part_server, AgvnPartDialog.why(e));
        }
        assertEquals("asked once", 1, host.asked.size());
    }

    @Test
    public void aPartLongerThanTheFileStartsOver() throws Exception {
        Files.write(part.toPath(), new byte[host.file.length + 10]);
        download();
        assertArrayEquals(host.file, Files.readAllBytes(part.toPath()));
    }

    @Test
    public void stoppingKeepsWhatCame() throws Exception {
        try {
            AgvnPartFetch.download(host.url(), host.file.length, part, (have, size) -> {
                if (have >= 256 * 1024) go.set(true);
            }, go);
            fail();
        } catch (AgvnPartFetch.Stopped expected) {
            assertTrue(part.length() > 0 && part.length() < host.file.length);
        }
    }

    @Test
    public void theAnswerMustBeginWhereThePartEnds() {
        assertTrue(AgvnPartFetch.startsAt("bytes 1000-4999/5000", 1000));
        assertFalse(AgvnPartFetch.startsAt("bytes 0-4999/5000", 1000));
        assertFalse(AgvnPartFetch.startsAt("bytes 10000-49999/50000", 1000));
        assertFalse(AgvnPartFetch.startsAt(null, 0));
    }

    @Test
    public void whyAPartDidNotComeIsSaid() {
        assertEquals(R.string.agvn_part_damaged, AgvnPartDialog.why(new AgvnPartFetch.Refused(0)));
        assertEquals(R.string.agvn_part_server, AgvnPartDialog.why(new AgvnPartFetch.Refused(503)));
        assertEquals(R.string.agvn_part_write, AgvnPartDialog.why(new FileNotFoundException("open failed: EACCES")));
        assertEquals(R.string.agvn_part_write, AgvnPartDialog.why(new IOException("write failed: ENOSPC")));
        assertEquals(R.string.agvn_part_network, AgvnPartDialog.why(new java.net.UnknownHostException("github.com")));
        assertEquals(R.string.agvn_part_network, AgvnPartDialog.why(new IOException("cut off at 5 of 9")));
    }

    /** The app's sizes and SHA-256 are the build's pins and the files the build fetched. */
    @Test
    public void thePartsAreTheOnesTheBuildPins() throws Exception {
        Properties pins = new Properties();
        try (java.io.Reader in = Files.newBufferedReader(new File("../scripts/agvn/pins.txt").toPath())) {
            pins.load(in);
        }
        assertEquals(pins.getProperty("proton10_wcp_sha256"), AgvnParts.PROTON10.sha256);
        assertEquals(pins.getProperty("wine_mono_sha256"), AgvnParts.MONO.sha256);
        assertEquals(pins.getProperty("proton11_wcp_sha256"), AgvnParts.PROTON11.sha256);
        // Proton 11 is never in the APK; app/agvn-wine.gradle's downloadWine11 leaves it here for the upload
        File eleven = new File("agvn-downloads/" + AgvnParts.PROTON11.file);
        if (eleven.isFile()) assertEquals(AgvnParts.PROTON11.size, eleven.length());
        assertFalse(new File("src/main/assets/" + AgvnParts.PROTON11.asset).exists());
        assertEquals("proton-11.0-3-arm64ec.wcp", AgvnParts.PROTON11.file);
        for (AgvnParts.Part p : AgvnParts.ALL) {
            File asset = new File("src/main/assets/" + p.asset);
            if (asset.isFile()) assertEquals(p.file, p.size, asset.length());
            String releases = "https://github.com/son242537-gif/agvn-player/releases/download/";
            assertEquals(releases + AgvnParts.TAG + "/" + p.file, p.url());
        }
        assertEquals("proton-10.0-4-arm64ec.wcp", AgvnParts.PROTON10.file);
        assertEquals("wine-mono-9.3.1-x86.tar.xz", AgvnParts.MONO.file);
        // the two small ones are kept in this repository: their files are what the app will accept
        for (AgvnParts.Part p : new AgvnParts.Part[]{AgvnParts.MUSIC, AgvnParts.PREFIX_X86_64}) {
            assertTrue(p.file, AgvnPartFetch.verify(new File("src/main/assets/" + p.asset), p.size, p.sha256, go));
        }
    }
}
