/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** A log package over the relay's size was refused: its oldest and biggest files stay behind instead, and are named. */
public class AgvnLogFitTest {
    private static final int KB = 1024;
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private final Map<String, byte[]> files = new LinkedHashMap<>();

    /** A file of {@code kb} that does not get smaller in a zip, as a crash dump. */
    private void big(String name, int kb) {
        byte[] b = new byte[kb * KB];
        new Random(name.hashCode()).nextBytes(b);
        files.put(name, b);
    }

    private void small(String name, String text) {
        files.put(name, text.getBytes(StandardCharsets.UTF_8));
    }

    private File zip() throws Exception {
        File zip = tmp.newFile();
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip))) {
            for (Map.Entry<String, byte[]> f : files.entrySet()) {
                out.putNextEntry(new ZipEntry(f.getKey()));
                out.write(f.getValue());
                out.closeEntry();
            }
        }
        return zip;
    }

    /** Three sessions of a game that crashed with a dump each time, as "Gửi nhật ký" packs them, about 2 MB. */
    private void threeSessions() {
        for (String s : new String[]{"20261226-204146", "20261224-090000", "20261225-120000"}) {
            small(s + "/tom-tat.txt", "Cách kết thúc: " + s);
            small(s + "/su-kien.txt", "[10:00:00] Wine kết thúc, mã thoát 0");
        }
        big("20261224-090000/Player.log", 100);
        big("20261224-090000/crash.dmp", 300);
        big("20261225-120000/crash.dmp", 400);
        big("20261226-204146/crash.dmp", 900);
        big("app/logcat.txt", 300);
        small("app/thiet-bi.txt", "GPU: Adreno");
    }

    @Test
    public void theOldestSessionsBiggestFileGoesFirst() throws Exception {
        threeSessions();
        File out = new File(tmp.getRoot(), "small.zip");
        long max = 1900 * KB;
        List<String> left = AgvnLogFit.fit(zip(), out, max);
        assertEquals(Arrays.asList("20261224-090000/crash.dmp"), left);
        assertTrue(out.length() + " bytes", out.length() <= max);
        try (ZipFile z = new ZipFile(out)) {
            assertNull(z.getEntry("20261224-090000/crash.dmp"));
            for (Map.Entry<String, byte[]> f : files.entrySet()) {
                if (left.contains(f.getKey())) continue;
                assertArrayEquals(f.getKey(), f.getValue(), z.getInputStream(z.getEntry(f.getKey())).readAllBytes());
            }
            String note = new String(z.getInputStream(z.getEntry(AgvnLogFit.NOTE)).readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(note, note.contains("1 tệp") && note.contains("\n20261224-090000/crash.dmp\n"));
        }
    }

    @Test
    public void theNewestSessionAndTheAppsLogsGoLast() throws Exception {
        threeSessions();
        File out = new File(tmp.getRoot(), "small.zip");
        assertEquals(Arrays.asList("20261224-090000/crash.dmp", "20261224-090000/Player.log", "20261225-120000/crash.dmp"),
                AgvnLogFit.fit(zip(), out, 1400 * KB));
        assertEquals("then the biggest of what is left", Arrays.asList("20261224-090000/crash.dmp",
                "20261224-090000/Player.log", "20261225-120000/crash.dmp", "20261226-204146/crash.dmp"),
                AgvnLogFit.fit(zip(), out, 500 * KB));
        try (ZipFile z = new ZipFile(out)) { // each session still says how it ended
            for (String s : new String[]{"20261224-090000", "20261225-120000", "20261226-204146"})
                assertTrue(s, z.getEntry(s + "/tom-tat.txt") != null && z.getEntry(s + "/su-kien.txt") != null);
        }
    }

    /** What the relay takes, with the export's folders: "phien/&lt;game&gt;/&lt;session&gt;/". */
    @Test
    public void aRealPackageGetsUnderTheRelaysLimit() throws Exception {
        small("thiet-bi.txt", "Thiết bị: x");
        big("logcat.txt", 500);
        big("phien/Game B/20261220-100000/Player.log", 2000);
        big("phien/Game A/20261221-100000/Player.log", 5000);
        big("phien/Game A/20261222-100000/Player.log", 4000);
        File zip = zip(), out = new File(tmp.getRoot(), "small.zip");
        assertTrue(zip.length() > AgvnLogSend.MAX_BYTES);
        assertEquals(Arrays.asList("phien/Game B/20261220-100000/Player.log", "phien/Game A/20261221-100000/Player.log"),
                AgvnLogFit.fit(zip, out, AgvnLogSend.MAX_BYTES));
        assertTrue(out.length() <= AgvnLogSend.MAX_BYTES);
    }

    @Test
    public void whatCannotFitIsSaid() throws Exception {
        for (int i = 0; i < 40; i++) big("20261226-204146/" + i + ".txt", 10); // small files only: nothing to leave out
        File out = new File(tmp.getRoot(), "small.zip");
        assertNull(AgvnLogFit.fit(zip(), out, 100 * KB));
        assertNull("not a zip", AgvnLogFit.fit(tmp.newFile("broken.zip"), out, 100 * KB));
        assertNull("gone from the phone", AgvnLogFit.fit(new File(tmp.getRoot(), "gone.zip"), out, 100 * KB));
    }
}
