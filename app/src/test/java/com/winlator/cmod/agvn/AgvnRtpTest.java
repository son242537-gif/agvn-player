/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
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
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicBoolean;

/** An RTP a game misses: which the app knows, and its download, check and unpacking against a host here. */
public class AgvnRtpTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private AgvnRtpMade made;
    private AgvnPartHost host;
    private File whole, target;
    private long waitBefore;
    private final AtomicBoolean go = new AtomicBoolean();

    @Before
    public void setUp() throws Exception {
        made = new AgvnRtpMade("RTP/Setup.exe");
        host = new AgvnPartHost(made.download);
        whole = new File(tmp.newFolder(), "agvn-rtp/made_rtp.bin");
        target = new File(tmp.newFolder(), "RTP/Standard");
        waitBefore = AgvnPartFetch.waitMs;
        AgvnPartFetch.waitMs = 5;
    }

    @After
    public void tearDown() throws IOException {
        AgvnPartFetch.waitMs = waitBefore;
        host.close();
    }

    private void install(AgvnRtpRecipe r, File into) throws IOException {
        AgvnRtp.install(host.url(), r, whole, into, (have, size) -> { }, (done, total) -> { }, go);
    }

    @Test
    public void onlyTheThreeDefaultRtpsAreKnown() {
        assertEquals("xp", AgvnRtp.idFor(1, "Standard"));
        assertEquals("xp", AgvnRtp.idFor(1, " standard "));
        assertEquals("vx", AgvnRtp.idFor(2, "RPGVX"));
        assertEquals("ace", AgvnRtp.idFor(3, "RPGVXAce"));
        assertEquals("ace", AgvnRtp.idFor(3, "rpgvxace"));
        assertNull("VX Ace's RTP is not VX's", AgvnRtp.idFor(2, "RPGVXAce"));
        assertNull("a Japanese XP's RTP is another file", AgvnRtp.idFor(1, "標準"));
        assertNull(AgvnRtp.idFor(1, "RPGVX"));
        assertNull(AgvnRtp.idFor(3, ""));
        assertNull(AgvnRtp.idFor(3, null));
    }

    @Test
    public void theRtpIsDownloadedCheckedUnpackedAndTheDownloadGoes() throws Exception {
        host.cutAfter = 5000;
        host.cuts = 2; // the network drops twice: the download goes on from its part file
        install(made.parsed(), target);
        assertArrayEquals(made.files.get("Graphics/Titles/001-Title01.jpg"),
                Files.readAllBytes(new File(target, "Graphics/Titles/001-Title01.jpg").toPath()));
        assertTrue(new File(target, "Audio/BGM/001-Battle01.mid").isFile());
        assertFalse(whole.exists());
        assertFalse(new File(whole.getPath() + ".part").exists());
        assertEquals(3, host.asked.size());
    }

    @Test
    public void aFileThatIsNotTheOneTheRecipeKnowsIsNotUnpacked() throws Exception {
        String other = made.recipe(AgvnRtpMade.CHUNK).replaceFirst("sha256=[0-9a-f]{4}", "sha256=0000");
        try {
            install(AgvnRtpRecipe.parse(other), target);
            fail("unpacked");
        } catch (AgvnPartFetch.Refused e) {
            assertEquals(0, e.status);
        }
        assertFalse(target.exists());
        assertFalse(whole.exists());
        assertFalse(new File(whole.getPath() + ".part").exists());

        host.refuse = 404; // the maker took the file away
        try {
            install(made.parsed(), target);
            fail("unpacked");
        } catch (AgvnPartFetch.Refused e) {
            assertEquals(404, e.status);
        }
        assertFalse(target.exists());
    }

    @Test
    public void aDownloadThatCouldNotBeUnpackedIsKeptForTheNextTry() throws Exception {
        File inTheWay = tmp.newFile("a-file"); // no folder can be made under a file
        try {
            install(made.parsed(), new File(inTheWay, "RTP/Standard"));
            fail("unpacked");
        } catch (AgvnRtp.NotUnpacked e) {
            assertEquals(R.string.agvn_rtp_write, AgvnRtpDialog.why(e));
        }
        assertEquals(made.download.length, whole.length());
        assertEquals(1, host.asked.size());
        install(made.parsed(), target);
        assertEquals("not downloaded again", 1, host.asked.size());
        assertTrue(new File(target, "Graphics").isDirectory());
        assertFalse(whole.exists());

        Files.write(whole.toPath(), new byte[made.download.length]); // a download left there that went bad
        install(made.parsed(), new File(tmp.newFolder(), "Standard"));
        assertEquals("downloaded again", 2, host.asked.size());
    }

    @Test
    public void stoppingLeavesWhatCameForTheNextTry() throws Exception {
        AtomicBoolean stop = new AtomicBoolean();
        try {
            AgvnRtp.install(host.url(), made.parsed(), whole, target, (have, size) -> stop.set(true),
                    (done, total) -> { }, stop);
            fail("went on");
        } catch (AgvnPartFetch.Stopped expected) {
            assertFalse(target.exists());
        }
        install(made.parsed(), target);
        assertTrue(new File(target, "Graphics").isDirectory());
    }

    @Test
    public void whyAnRtpDidNotComeIsSaid() {
        assertEquals(R.string.agvn_rtp_changed, AgvnRtpDialog.why(new AgvnPartFetch.Refused(0)));
        assertEquals(R.string.agvn_rtp_server, AgvnRtpDialog.why(new AgvnPartFetch.Refused(403)));
        assertEquals(R.string.agvn_rtp_network, AgvnRtpDialog.why(new UnknownHostException("assets.rpgmakerweb.com")));
        assertEquals(R.string.agvn_rtp_network, AgvnRtpDialog.why(new IOException("cut off at 5 of 9")));
        assertEquals(R.string.agvn_rtp_network, AgvnRtpDialog.why(new IOException()));
        assertEquals(R.string.agvn_rtp_write, AgvnRtpDialog.why(new FileNotFoundException("x (Permission denied)")));
        assertEquals(R.string.agvn_rtp_write, AgvnRtpDialog.why(new IOException("write failed: ENOSPC")));
        assertEquals(R.string.agvn_rtp_write, AgvnRtpDialog.why(new IOException("no folder for the part")));
    }
}
