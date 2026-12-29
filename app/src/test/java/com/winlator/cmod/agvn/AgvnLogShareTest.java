/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** "Gửi nhật ký" while the game still runs: finished sessions, the running one as it is now, logcat and Ren'Py logs. */
public class AgvnLogShareTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void zipsSessionsAndWhatTheGameWritesNow() throws Exception {
        File game = tmp.newFolder("logs", "Game");
        File done = write(new File(game, "20261002-100000/tom-tat.txt"), "done").getParentFile();
        File running = write(new File(game, "20261002-120000/dang-chay.txt"), "start=1").getParentFile();
        File live = tmp.newFolder("live");
        write(new File(live, "20261002-120000/tom-tat.txt"), "running");
        write(new File(live, "20261002-120000/Player.log"), "unity");
        write(new File(live, "20261002-120000/dang-chay.txt"), "a second copy is skipped");
        write(new File(live, "app/logcat.txt"), "I mkxp: ...");
        write(new File(live, "renpy/log.txt"), "Ren'Py");
        write(new File(live, "renpy/traceback.txt"), ""); // empty: left out

        File zip = new File(tmp.getRoot(), "out.zip");
        assertEquals(6, AgvnLogShare.zip(new File[]{done, running}, live, zip));
        assertEquals(Arrays.asList("20261002-100000/tom-tat.txt", "20261002-120000/Player.log",
                "20261002-120000/dang-chay.txt", "20261002-120000/tom-tat.txt", "app/logcat.txt", "renpy/log.txt"), names(zip));
        try (ZipFile z = new ZipFile(zip)) {
            assertEquals("start=1", new String(z.getInputStream(z.getEntry("20261002-120000/dang-chay.txt")).readAllBytes(),
                    StandardCharsets.UTF_8));
        }
    }

    @Test
    public void aGameWithoutSessionsStillGetsTheLiveLogs() throws Exception {
        File live = tmp.newFolder("live");
        write(new File(live, "app/logcat.txt"), "I SDL: ...");
        File zip = new File(tmp.getRoot(), "out.zip");
        assertEquals(1, AgvnLogShare.zip(null, live, zip));
        assertEquals(Arrays.asList("app/logcat.txt"), names(zip));
    }

    /** The file lies in Download, where anyone who borrows the phone sees its name: when, not which game. */
    @Test
    public void theZipsNameSaysWhenAndNotWhichGame() throws Exception {
        Date at = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).parse("20261229-101500");
        assertEquals("AGVN-nhat-ky-20261229-101500.zip", AgvnLogShare.name(at));
    }

    /** "Xóa tệp" after a send takes that file alone, and one that is gone already is no failure. */
    @Test
    public void onlyTheFileThatWasSentIsDeleted() throws Exception {
        File download = tmp.newFolder("Download");
        File sent = write(new File(download, "AGVN-nhat-ky-20261229-101500.zip"), "x");
        write(new File(download, "AGVN-nhat-ky-20261228-090000.zip"), "y");
        assertTrue(AgvnLogSent.delete(sent));
        assertArrayEquals(new String[]{"AGVN-nhat-ky-20261228-090000.zip"}, download.list());
        assertTrue(AgvnLogSent.delete(sent));
    }

    private static File write(File f, String text) throws Exception {
        Files.createDirectories(f.getParentFile().toPath());
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    private static List<String> names(File zip) throws Exception {
        List<String> out = new ArrayList<>();
        try (ZipFile z = new ZipFile(zip)) {
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) out.add(e.nextElement().getName());
        }
        Collections.sort(out); // file order differs between Linux and Windows
        return out;
    }

    /** What Wine and the game printed last is kept with the session, also after a normal end. */
    @Test
    public void wineTailSavedWithTheSession() throws Exception {
        File dir = tmp.newFolder("session");
        AgvnWineTail tail = AgvnWineTail.get();
        tail.reset();
        tail.save(dir);
        assertEquals(0, dir.list().length); // nothing printed, no file
        tail.call("info:  DXVK: v1.10.3");
        tail.call("ERROR: Your video card drivers seem not to support the required OpenGL 3.3 version.");
        tail.save(dir);
        assertEquals("info:  DXVK: v1.10.3\nERROR: Your video card drivers seem not to support the required OpenGL 3.3 version.\n",
                new String(Files.readAllBytes(new File(dir, AgvnWineTail.FILE).toPath()), StandardCharsets.UTF_8));
        tail.reset();
    }
}
