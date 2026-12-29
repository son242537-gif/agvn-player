/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.EnvVars;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;

/** PUKEY GODDESS SHOT TRICK (UE 5.8, Electra Player): black movies, then green (09/12/2026). */
public class AgvnElectraTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File exe(byte[] middle, int at) throws Exception {
        byte[] all = new byte[3 * (1 << 20)];
        System.arraycopy(middle, 0, all, at, middle.length);
        File f = tmp.newFile();
        Files.write(f.toPath(), all);
        return f;
    }

    @Test
    public void electraIsFoundByItsNameInTheExeAsAsciiOrUtf16() throws Exception {
        assertTrue(AgvnElectra.names(exe("ElectraPlayerRuntime".getBytes(StandardCharsets.US_ASCII), 5000)));
        assertTrue("TEXT(\"...\") of a Windows build", AgvnElectra.names(exe("ElectraPlayer".getBytes(StandardCharsets.UTF_16LE), 7)));
        // across the edge of a read block
        assertTrue(AgvnElectra.names(exe("ElectraPlayer".getBytes(StandardCharsets.UTF_16LE), (1 << 20) - 9)));
        assertTrue(AgvnElectra.names(exe("ElectraPlayer".getBytes(StandardCharsets.US_ASCII), (1 << 20) - 4)));
        assertFalse(AgvnElectra.names(exe("WmfMediaPlayer".getBytes(StandardCharsets.US_ASCII), 100)));
        assertFalse(AgvnElectra.names(new File(tmp.getRoot(), "gone.exe")));
    }

    @Test
    public void anElectraGameGetsTheDxgiManagerOthersKeepTheSwitch() {
        EnvVars env = new EnvVars();
        AgvnAvPro.apply(env, Collections.emptySet(), true);
        assertFalse(env.has(AgvnMediaFoundation.NO_DXGI_MANAGER));
        EnvVars other = new EnvVars();
        AgvnAvPro.apply(other, Collections.emptySet(), false);
        assertEquals("1", other.get(AgvnMediaFoundation.NO_DXGI_MANAGER));
        EnvVars chosen = new EnvVars("WINE_DO_NOT_CREATE_DXGI_DEVICE_MANAGER=1"); // the player's own choice stays
        AgvnAvPro.apply(chosen, Collections.emptySet(), true);
        assertEquals("1", chosen.get(AgvnMediaFoundation.NO_DXGI_MANAGER));
    }

    @Test
    public void electrasOlderOutputGoesIntoEngineIni() {
        String ini = UeIniWriter.merge("[SystemSettings]\nr.Streaming.PoolSize=768\n",
                Collections.singletonMap(UeIniWriter.POOL_SECTION, AgvnElectra.CVARS));
        assertTrue(ini, ini.contains("r.Streaming.PoolSize=768"));
        assertTrue(ini, ini.contains("Electra.Win.H264UseOldOutputPath=1"));
        assertTrue(ini, ini.contains("Electra.Win.H265UseOldOutputPath=1"));
    }

    /** Turnip refused the exportable memory too (Xiaomi 25053RT47C, 0.1.123, 10/12/2026): the next start tells why. */
    @Test
    public void afterARefusalTheNextStartHasTheDriverWriteAllItDoes() throws Exception {
        String dir = "src/main/java/com/winlator/cmod/";
        String watch = new String(Files.readAllBytes(new File(dir + "agvn/AgvnGpuAllocWatch.java").toPath()),
                StandardCharsets.UTF_8);
        String electra = new String(Files.readAllBytes(new File(dir + "agvn/AgvnElectra.java").toPath()),
                StandardCharsets.UTF_8);
        String start = new String(Files.readAllBytes(new File(dir + "XServerDisplayActivity.java").toPath()),
                StandardCharsets.UTF_8);
        assertTrue(watch.contains("else if (s != null) AgvnElectra.refused(s);"));
        // one start only: the mark goes as it is read
        assertTrue(electra.indexOf("s.putExtra(EXTRA_DRIVER_LOG, null);") < electra.indexOf("driverLog = true;"));
        assertTrue(start.contains("envVars.put(\"WRAPPER_LOG_LEVEL\", all ? \"debug\" : \"error\");"));
        assertTrue("a player's own level still wins", start.contains("if (!envVars.has(\"WRAPPER_LOG_LEVEL\"))"));
        assertTrue(start.indexOf("AgvnElectra.prepare(") < start.indexOf("extractGraphicsDriverFiles();"));
        // what the driver wrote before it refused goes into the session's events, the newest kept
        assertEquals(null, AgvnGpuAllocWatch.said(Collections.<String>emptyList()));
        assertEquals("a | b", AgvnGpuAllocWatch.said(java.util.Arrays.asList("a", "b")));
        char[] many = new char[AgvnGpuAllocWatch.SAID_CHARS + 50];
        java.util.Arrays.fill(many, 'x');
        String cut = AgvnGpuAllocWatch.said(java.util.Arrays.asList(new String(many), "last"));
        assertTrue(cut.startsWith("\u2026") && cut.endsWith(" | last"));
        assertEquals(AgvnGpuAllocWatch.SAID_CHARS + 1, cut.length());
    }

    /** A game whose own setting hides the export never has the driver refuse again (POCO F8 Pro, 0.1.124). */
    @Test
    public void aGameThatHidesTheExportAsksTheDriverOnceMoreWithItsLogOn() throws Exception {
        assertEquals("", AgvnElectra.without("VK_KHR_external_memory_fd", AgvnGpuAlloc.EXTENSION));
        String three = "VK_a, VK_KHR_external_memory_fd ,VK_b";
        assertEquals("VK_a,VK_b", AgvnElectra.without(three, AgvnGpuAlloc.EXTENSION));
        assertEquals("VK_a", AgvnElectra.without("VK_a", AgvnGpuAlloc.EXTENSION));
        String electra = new String(Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/agvn/AgvnElectra.java").toPath()), StandardCharsets.UTF_8);
        // lifted for the session while Wine's driver is there and nothing was refused since; never written
        assertTrue(electra.contains("AgvnGpuAlloc.hidden(hid) && shared && !\"1\".equals(s.getExtra(EXTRA_REFUSED))"));
        assertTrue(electra.contains("if (driver.isFile()) s.putExtra(EXTRA_REFUSED, \"1\");"));
        assertFalse(electra.contains("putExtra(\"graphicsDriverConfig\""));
    }

    /** 0.1.126 hid the driver's exportable semaphores: the game stopped at vkAcquireNextImageKHR as it started. */
    @Test
    public void theDriversSemaphoresAreNeverHidden() throws Exception {
        String electra = new String(Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/agvn/AgvnElectra.java").toPath()), StandardCharsets.UTF_8);
        assertEquals("VK_KHR_external_semaphore_fd", AgvnElectra.SEMAPHORE);
        assertFalse(electra.contains("+ SEMAPHORE") || electra.contains("? SEMAPHORE"));
        assertFalse(electra.contains("driverConfig.put(AgvnGpuAlloc.KEY, left"));
    }

    /** Lines across the picture, a fixed 15% further along each row (0.1.128, 0.1.129): UE's own way out. */
    @Test
    public void theLockFreeStartLeavesTheOldOutputPath() throws Exception {
        assertEquals("1", AgvnElectra.cvars(true).get("Electra.Win.H264UseOldOutputPath"));
        assertEquals("0", AgvnElectra.cvars(false).get("Electra.Win.H264UseOldOutputPath"));
        assertEquals("0", AgvnElectra.cvars(false).get("Electra.Win.H265UseOldOutputPath"));
        // "0" takes the place of the "1" an earlier start wrote
        String was = UeIniWriter.merge("", Collections.singletonMap(UeIniWriter.POOL_SECTION, AgvnElectra.CVARS));
        String now = UeIniWriter.merge(was,
                Collections.singletonMap(UeIniWriter.POOL_SECTION, AgvnElectra.cvars(false)));
        assertTrue(now, now.contains("Electra.Win.H264UseOldOutputPath=0"));
        assertFalse(now, now.contains("UseOldOutputPath=1"));
        File source = new File("src/main/java/com/winlator/cmod/agvn/AgvnElectra.java");
        String code = new String(Files.readAllBytes(source.toPath()), StandardCharsets.UTF_8);
        assertTrue(code.contains("cvars(!noLock)"));
        // Turnip without its compression changed nothing (0.1.129): not set again
        File activity = new File("src/main/java/com/winlator/cmod/XServerDisplayActivity.java");
        assertFalse(new String(Files.readAllBytes(activity.toPath()), StandardCharsets.UTF_8).contains("noubwc"));
    }

    /** The lines {@link AgvnMovieFacts} reads, log on only, and not each step of each frame: they cut the log. */
    @Test
    public void theDecoderTellsItsFramesOnlyWithTheDetailedLogOn() throws Exception {
        assertTrue(AgvnElectra.DECODER_LOG.contains("WINE:4") && AgvnElectra.DECODER_LOG.contains("videodecoder:5"));
        File activity = new File("src/main/java/com/winlator/cmod/XServerDisplayActivity.java");
        String start = new String(Files.readAllBytes(activity.toPath()), StandardCharsets.UTF_8);
        int gate = start.indexOf("if (enableWineDebug && com.winlator.cmod.agvn.AgvnElectra.noLock())");
        assertTrue(gate > start.indexOf("envVars.putAll(overrideEnvVars);"));
        assertTrue(start.indexOf("AgvnElectra.DECODER_LOG", gate) - gate < 200);
    }
}
