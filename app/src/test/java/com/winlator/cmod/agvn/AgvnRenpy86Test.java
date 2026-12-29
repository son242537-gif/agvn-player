/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.Arrays;
import java.util.Properties;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Ren'Py 8.6.2, the part for games of a later Ren'Py than the APK's: which games, what it is made of, its switch. */
public class AgvnRenpy86Test {
    private static final int[] OWN = AgvnRenpyNewer.NEWEST, PART = AgvnRenpy86.NEWEST;
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File game(String version, String... files) throws Exception {
        File dir = tmp.newFolder();
        for (String f : new String[]{"Mau.exe", "Mau.py", "lib/py3-windows-x86_64/python312.dll"}) write(dir, f, "");
        write(dir, "game/script_version.txt", version);
        for (String f : files) write(dir, f, "");
        return dir;
    }

    private static void write(File dir, String path, String text) throws IOException {
        File f = new File(dir, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    private static String text(String path) throws IOException {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test
    public void eachGameHasTheRenpyThatReadsIt() throws Exception {
        String[] compiled = {"game/options.rpyc", "game/script.rpyc"};
        File dir = game("(8, 6, 2)", compiled);
        assertTrue("8.5.3 cannot read it", AgvnRenpyNewer.needsWindows(dir, OWN));
        assertFalse("the part can", AgvnRenpyNewer.needsWindows(dir, PART));
        assertTrue(AgvnRenpyNewer.later(dir, OWN));
        File next = game("(8, 7, 0)", compiled);
        assertTrue("neither can", AgvnRenpyNewer.needsWindows(next, PART));
        for (String version : new String[]{"(8, 5, 3)", "(8, 3, 7)", "(7, 8, 7)", ""}) {
            File old = game(version, compiled);
            assertFalse("an older game stays on 8.5.3, and is asked nothing: " + version, AgvnRenpyNewer.later(old, OWN));
            assertFalse(version, AgvnRenpy86.asks(old));
        }
        assertEquals("until the part is published nothing is asked", AgvnRenpy86.published(), AgvnRenpy86.asks(dir));
        assertEquals("and such a game goes to Windows", AgvnRenpy86.published(), AgvnRenpyGame.canRun(dir));
    }

    @Test
    public void aGameThatRunsWellOn85StaysThere() throws Exception {
        File dir = game("(8, 6, 2)", "game/script.rpy", "game/script.rpyc"), said = tmp.newFolder("said");
        assertTrue("new here", AgvnRenpy86.wanted(dir, said));
        String log = "2026-12-29 07:08:13 UTC\nLinux-5.15.123-aarch64-with-libc\n%s\n\nEarly init took 82 ms\n";
        long began = Instant.parse("2026-12-29T07:08:13Z").toEpochMilli();
        write(said, "log.txt", String.format(log, "Ren'Py 8.6.2.26112614"));
        assertTrue("it ran on 8.6.2", AgvnRenpy86.wanted(dir, said));
        write(said, "log.txt", String.format(log, "Ren'Py 8.5.3.26051504"));
        assertFalse("it ran on 8.5.3", AgvnRenpy86.wanted(dir, said));
        for (String name : new String[]{"traceback.txt", "errors.txt"}) {
            File error = new File(said, name);
            write(said, name, "While running game code:");
            assertTrue(error.setLastModified(began + 60_000));
            assertTrue("not without an error: " + name, AgvnRenpy86.wanted(dir, said));
            assertTrue(error.setLastModified(began - 60_000));
            assertFalse("that was a run before: " + name, AgvnRenpy86.wanted(dir, said));
        }
        write(said, "log.txt", "");
        assertTrue("a log cut off", AgvnRenpy86.wanted(dir, said));
        write(said, "log.txt", String.format(log, "Ren'Py 8.5.3.26051504").replace("2026-12-29", "a day"));
        assertTrue("no date in it", AgvnRenpy86.wanted(dir, said));
        write(said, "log.txt", String.format(log, "Ren'Py 8.5.3.26051504"));
        assertFalse(AgvnRenpy86.wanted(dir, said));
        assertTrue(new File(dir, "game/script.rpy").delete());
        assertTrue("an update of the game that 8.5.3 cannot read", AgvnRenpy86.wanted(dir, said));
        assertTrue("no folder yet", AgvnRenpy86.wanted(dir, new File(said, "none")));
    }

    /** A game with an error the player skips at each run asked for the download at each start, "Để sau" or not. */
    @Test
    public void laterIsAskedAgainOnlyForAnotherAppOrGame() throws Exception {
        File dir = game("(8, 6, 2)", "game/script.rpy", "game/script.rpyc");
        File version = new File(dir, "game/script_version.txt");
        assertTrue(version.setLastModified(1_790_000_000_000L));
        String said = AgvnRenpy86.answer(dir, 145);
        write(dir, "game/script.rpyc", "compiled again by 8.5.3");
        write(dir, "game/saves/1-1-LT1.save", "");
        assertEquals("playing changes nothing", said, AgvnRenpy86.answer(dir, 145));
        assertNotEquals("a later app", said, AgvnRenpy86.answer(dir, 146));
        assertTrue(version.setLastModified(1_790_000_600_000L));
        assertNotEquals("the game's next build", said, AgvnRenpy86.answer(dir, 145));
        assertTrue(new File(dir, "game/script.rpy").delete());
        assertNull("8.5.3 cannot read it: Windows, or the question", AgvnRenpy86.answer(dir, 145));
        String gate = text("src/main/java/com/winlator/cmod/agvn/AgvnRenpy86Gate.java");
        int kept = gate.indexOf("answer.equals(s.getExtra(AgvnRenpy86.EXTRA_LATER))) return false;");
        assertTrue(kept > 0 && kept < gate.indexOf("AgvnPartDialog.await("));
    }

    /** Its entry would say that "Chạy nhẹ" failed when the light game before it had stopped on an error. */
    @Test
    public void aGameSentToWindowsLeavesTheErrorOfTheOneBefore() throws Exception {
        String gate = text("src/main/java/com/winlator/cmod/agvn/AgvnRenpy86Gate.java");
        int cleared = gate.indexOf("AgvnLightSession.clear(this);");
        assertTrue(cleared > 0 && cleared < gate.indexOf("AgvnHtmlGame.toWindows(this"));
    }

    private static InputStream zip(String... namesAndTexts) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (int i = 0; i < namesAndTexts.length; i += 2) {
                zip.putNextEntry(new ZipEntry(namesAndTexts[i]));
                zip.write(namesAndTexts[i + 1].getBytes(StandardCharsets.UTF_8));
            }
        }
        return new ByteArrayInputStream(out.toByteArray());
    }

    @Test
    public void theStartFilesAreTheAppsOwnAndFollowItsUpdates() throws Exception {
        File dir = new File(tmp.getRoot(), "renpy86");
        AgvnRenpyFiles.unpack(zip("librenpython.so", "so", "renpy.py", "8.6", "renpy/main.pyc", "8.6"), dir, "part");
        assertTrue(AgvnRenpyFiles.marked(dir, AgvnRenpyFiles.STAMP, "part"));
        assertFalse("a new part is unpacked anew", AgvnRenpyFiles.marked(dir, AgvnRenpyFiles.STAMP, "other"));
        AgvnRenpy86.startFiles(zip("agvn_mobile.py", "1", "lib/python3.12/agvn_x.py", "8.5", "main.py", "1",
                "renpy.py", "8.5", "renpy/main.pyc", "8.5"), dir, "one");
        assertEquals("[.agvn-start, .agvn-version, agvn_mobile.py, librenpython.so, main.py, renpy, renpy.py]",
                new TreeSet<>(Arrays.asList(dir.list())).toString());
        assertEquals("the part's", "8.6", text(dir + "/renpy.py"));
        assertEquals("8.6", text(dir + "/renpy/main.pyc"));
        AgvnRenpy86.startFiles(zip("agvn_mobile.py", "2", "agvn_new.py", "2", "main.py", "2"), dir, "two");
        assertEquals("222", text(dir + "/agvn_mobile.py") + text(dir + "/agvn_new.py") + text(dir + "/main.py"));
        assertTrue(AgvnRenpyFiles.marked(dir, ".agvn-start", "two"));
        for (File f : new File("src/main/renpy").listFiles()) {
            if (f.isFile()) assertTrue(f.getName(), AgvnRenpy86.isStart(f.getName()));
        }
    }

    /** One switch in two places: pins.txt for the build, AgvnParts for the app. Off, both have nothing. */
    @Test
    public void theAppAndTheBuildHaveTheSamePart() throws Exception {
        Properties pins = new Properties();
        pins.load(new ByteArrayInputStream(text("../scripts/agvn/pins.txt").getBytes(StandardCharsets.UTF_8)));
        AgvnParts.Part part = AgvnParts.RENPY86;
        assertEquals(pins.getProperty("renpy86_part_sha256", ""), part.sha256);
        assertEquals("its size and its SHA-256 come together", part.sha256.length() == 64, AgvnRenpy86.published());
        Matcher m = Pattern.compile("def renpy86Version = \"((\\d+)\\.(\\d+)\\.\\d+)\"").matcher(text("agvn-renpy86.gradle"));
        assertTrue(m.find());
        assertEquals("renpy-" + m.group(1) + "-arm64.zip", part.file);
        assertEquals("Ren'Py " + m.group(1), part.name(null));
        assertEquals(m.group(2) + "." + m.group(3), PART[0] + "." + PART[1]);
        File made = new File("agvn-downloads/" + part.file);
        if (AgvnRenpy86.published() && made.isFile()) assertEquals(part.size, made.length());
        assertTrue(Arrays.asList(AgvnParts.ALL).contains(part));
        // no build that offers it is published before the release it is downloaded from holds it
        String publish = text("../tools/agvn/dang-ban-cap-nhat.ps1");
        assertTrue(publish.contains("-Pattern '^renpy86_part_sha256=' -Quiet) -and $parts -notmatch '"
                + part.file.replace(".", "\\.") + "'"));
    }

    /** What app/agvn-renpy86.gradle changes in the app's classes to make the ones on SDL 3 is still in them. */
    @Test
    public void theScreenOnSdl3CanBeWrittenFromTheAppsOwn() throws Exception {
        String gradle = text("agvn-renpy86.gradle"), main = "src/main/java/";
        String[][] changed = {
                {"org/renpy/android/PythonSDLActivity.java", "package org.renpy.android;", "org.libsdl.app.",
                        "public native void nativeSetEnv(String variable, String value);"},
                {"com/winlator/cmod/agvn/AgvnRenpyActivity.java", "org.renpy.android.", "AgvnRenpyActivity", "AgvnRenpyHost"},
                {"com/winlator/cmod/agvn/AgvnRenpyHost.java", "org.libsdl.app.", "AgvnRenpyActivity", "AgvnRenpyHost",
                        "showTextInput(0, 0, 1, 1)"}};
        for (String[] file : changed) {
            for (int i = 0; i < file.length; i++) {
                assertTrue(file[i], gradle.contains('"' + (i == 0 ? file[0].substring(file[0].lastIndexOf('/') + 1) : file[i]) + '"')
                        || gradle.contains('"' + file[i] + '"'));
                if (i > 0) assertTrue(file[0] + ": " + file[i], text(main + file[0]).contains(file[i]));
            }
        }
        String screen = AgvnRenpy86Gate.SCREEN.replace('.', '/') + ".java";
        assertTrue(text("src/renpy86/java/" + screen).contains("class AgvnRenpy86Activity extends AgvnRenpySdl3Activity"));
        String manifest = text("src/renpy86/AndroidManifest.xml");
        for (String name : new String[]{AgvnRenpy86Gate.SCREEN, AgvnRenpy86Gate.SCREEN + "$KeepAlive",
                AgvnRenpy86Gate.class.getName()}) {
            assertTrue(name, manifest.contains("android:name=\"" + name + "\""));
            assertFalse("only in a build with the part", text("src/main/AndroidManifest.xml").contains(name));
        }
        // the names Ren'Py's Python code gets the classes by (agvn_sdl3.py) are the ones they are given
        String python = text("src/main/renpy/agvn_sdl3.py");
        for (String name : new String[]{"org.libsd3.app.", "org.renpy.sdl3."}) {
            assertTrue(name, python.contains('"' + name + '"') && gradle.contains('"' + name + '"'));
        }
    }
}
