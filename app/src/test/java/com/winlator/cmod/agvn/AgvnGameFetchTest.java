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
import java.io.IOException;
import java.nio.file.Files;
import java.util.Random;

/** "Tải game từ đường dẫn" against a host on this computer: whole, cut off and gone on, refused, damaged. */
public class AgvnGameFetchTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private AgvnGameHost host;
    private File folder;
    private long waitBefore;

    @Before
    public void setUp() throws IOException {
        byte[] file = new byte[700_000];
        new Random(7).nextBytes(file);
        host = new AgvnGameHost(file);
        folder = tmp.newFolder();
        waitBefore = AgvnGameFetch.waitMs;
        AgvnGameFetch.waitMs = 5;
    }

    @After
    public void tearDown() throws IOException {
        AgvnGameFetch.waitMs = waitBefore;
        host.close();
    }

    private AgvnGameJob job() throws Exception {
        return new AgvnGameJob(AgvnGameLink.find("https://pixeldrain.com/u/AbCd1234"), host.info("Game.zip"), folder);
    }

    @Test
    public void theHostIsAskedAboutTheFile() throws Exception {
        AgvnGameLink.Info info = AgvnGameFetch.info(host.api());
        assertEquals(host.file.length, info.size);
        assertEquals(host.sha256(), info.sha256);
        host.refuse = 404;
        host.refusal = "{\"success\":false,\"value\":\"not_found\"}";
        try {
            AgvnGameFetch.info(host.api());
            fail();
        } catch (AgvnGameFetch.Refused e) {
            assertEquals(R.string.agvn_link_err_not_found, AgvnGameWhy.of(e));
        }
    }

    @Test
    public void aWholeDownloadBecomesTheArchive() throws Exception {
        AgvnGameJob job = job();
        long[] last = {0};
        job.run(host.api(), (have, size) -> last[0] = have);
        assertEquals(AgvnGameJob.Stage.DONE, job.stage);
        assertEquals("Game.zip", job.file.getName());
        assertArrayEquals(host.file, Files.readAllBytes(job.file.toPath()));
        assertFalse("the part file became the archive", job.part.exists());
        assertEquals(host.file.length, last[0]);
        assertEquals(host.file.length, job.checked);
    }

    @Test
    public void aDownloadThatIsCutOffGoesOnFromWhereItWas() throws Exception {
        host.cutAfter = 200_000;
        host.cuts = 2;
        AgvnGameJob job = job();
        job.run(host.api(), (have, size) -> { });
        assertEquals(AgvnGameJob.Stage.DONE, job.stage);
        assertArrayEquals(host.file, Files.readAllBytes(job.file.toPath()));
        assertEquals("[GET /f, GET /f Range=bytes=200000-, GET /f Range=bytes=400000-]", host.asked.toString());
    }

    @Test
    public void theNextRunGoesOnWithThePartThatIsThere() throws Exception {
        AgvnGameJob first = job();
        Files.write(first.part.toPath(), java.util.Arrays.copyOf(host.file, 300_000));
        AgvnGameJob job = job();
        assertEquals(300_000, job.have);
        job.run(host.api(), (have, size) -> { });
        assertEquals(AgvnGameJob.Stage.DONE, job.stage);
        assertArrayEquals(host.file, Files.readAllBytes(job.file.toPath()));
        assertEquals("[GET /f Range=bytes=300000-]", host.asked.toString());
    }

    @Test
    public void aHostThatKeepsFailingEndsTheDownloadAndKeepsThePart() throws Exception {
        host.cutAfter = 1000;
        host.cuts = 1;
        AgvnGameJob job = job();
        Thread closer = new Thread(() -> {
            while (host.asked.isEmpty() || job.have < 1000) Thread.yield();
            try {
                host.close();
            } catch (IOException e) {
                // closed already
            }
        });
        closer.start();
        job.run(host.api(), (have, size) -> { });
        closer.join();
        assertEquals(AgvnGameJob.Stage.FAILED, job.stage);
        assertEquals(R.string.agvn_link_err_network, AgvnGameWhy.of(job.error));
        assertEquals("what came stays, to go on with", 1000, job.part.length());
        assertFalse(job.file.exists());
    }

    @Test
    public void aCaptchaIsARefusalNotARetry() throws Exception {
        host.refuse = 403;
        host.refusal = "{\"success\":false,\"value\":\"file_rate_limited_captcha_required\"}";
        AgvnGameJob job = job();
        job.run(host.api(), (have, size) -> { });
        assertEquals(AgvnGameJob.Stage.FAILED, job.stage);
        assertEquals(R.string.agvn_link_err_captcha, AgvnGameWhy.of(job.error));
        assertEquals("asked once", 1, host.asked.size());
    }

    @Test
    public void bytesThatAreNotTheHostsFileAreDeleted() throws Exception {
        AgvnGameLink.Info info = host.info("Game.zip");
        info.sha256 = info.sha256.replace(info.sha256.charAt(0), info.sha256.charAt(0) == '0' ? '1' : '0');
        AgvnGameJob job = new AgvnGameJob(AgvnGameLink.find("https://pixeldrain.com/u/AbCd1234"), info, folder);
        job.run(host.api(), (have, size) -> { });
        assertEquals(AgvnGameJob.Stage.FAILED, job.stage);
        assertEquals(R.string.agvn_link_err_damaged, AgvnGameWhy.of(job.error));
        assertFalse(job.part.exists());
        assertFalse(job.file.exists());
    }

    @Test
    public void aPartLongerThanTheFileStartsOver() throws Exception {
        AgvnGameJob job = job();
        Files.write(job.part.toPath(), new byte[host.file.length + 10]);
        job.run(host.api(), (have, size) -> { });
        assertEquals(AgvnGameJob.Stage.DONE, job.stage);
        assertArrayEquals(host.file, Files.readAllBytes(job.file.toPath()));
    }

    @Test
    public void anArchiveThatIsThereAlreadyIsNotDownloadedTwice() throws Exception {
        Files.write(new File(folder, "Game.zip").toPath(), host.file);
        AgvnGameJob job = job();
        job.run(host.api(), (have, size) -> { });
        assertEquals(AgvnGameJob.Stage.DONE, job.stage);
        assertEquals("Game.zip", job.file.getName());
        assertTrue("nothing was asked of the host", host.asked.isEmpty());
    }

    @Test
    public void anotherFileOfThatNameAndSizeIsLeftAlone() throws Exception {
        byte[] other = new byte[host.file.length];
        Files.write(new File(folder, "Game.zip").toPath(), other);
        AgvnGameJob job = job();
        job.run(host.api(), (have, size) -> { });
        assertEquals(AgvnGameJob.Stage.DONE, job.stage);
        assertEquals("Game (1).zip", job.file.getName());
        assertArrayEquals(other, Files.readAllBytes(new File(folder, "Game.zip").toPath()));
        assertArrayEquals(host.file, Files.readAllBytes(job.file.toPath()));
    }

    @Test
    public void stoppingKeepsThePart() throws Exception {
        AgvnGameJob job = job();
        job.run(host.api(), (have, size) -> {
            if (have >= 256 * 1024) job.cancel.set(true);
        });
        assertEquals(AgvnGameJob.Stage.STOPPED, job.stage);
        assertTrue(job.part.length() > 0 && job.part.length() < host.file.length);
        assertFalse(job.file.exists());
    }

    @Test
    public void theAnswerMustBeginWhereThePartEnds() {
        assertTrue(AgvnGameFetch.startsAt("bytes 1000-4999/5000", 1000));
        assertTrue(AgvnGameFetch.startsAt(" Bytes 0-9/10", 0));
        assertFalse(AgvnGameFetch.startsAt("bytes 0-4999/5000", 1000));
        assertFalse(AgvnGameFetch.startsAt("bytes 10000-49999/50000", 1000));
        assertFalse(AgvnGameFetch.startsAt(null, 0));
    }
}
