/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Deflater;

/** Ren'Py games of a later Ren'Py than "Chạy nhẹ" has. The folders are those Ren'Py 8.6.2's own launcher packed. */
public class AgvnRenpyNewerTest {
    private static final GameExeResolver.Engine RENPY = GameExeResolver.Engine.RENPY;
    /** Later than any Ren'Py of the app, also once the part of 8.6 is published ({@link AgvnRenpy86Test}). */
    private static final String LATER = "(8, 7, 1)";
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** What a build has besides its scripts, then {@code files}. */
    private File game(String name, String version, String... files) throws Exception {
        File dir = tmp.newFolder(name);
        for (String f : new String[]{"Mau.exe", "Mau.py", "lib/py3-windows-x86_64/python312.dll", "lib/python3.12/os.pyc",
                "renpy/__pycache__/ast.cpython-312.pyc", "game/cache/bytecode-312.rpyb", "game/images/bg.png"}) write(dir, f, "");
        write(dir, "game/script_version.txt", version);
        for (String f : files) write(dir, f, "");
        return dir;
    }

    private static void write(File dir, String path, String text) throws Exception {
        File f = new File(dir, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    /** An archive of {@code files} as Ren'Py indexes one; what they hold does not matter here. */
    private static void archive(File dir, String path, String... files) throws Exception {
        ByteArrayOutputStream index = new ByteArrayOutputStream();
        index.write(new byte[]{(byte) 0x80, 2, '}', '('});
        for (String f : files) {
            byte[] name = f.getBytes(StandardCharsets.UTF_8);
            index.write(new byte[]{'X', (byte) name.length, 0, 0, 0});
            index.write(name);
            index.write(new byte[]{']', '(', 'K', 25, 'K', 0, 'U', 0, 't', 'a'});
        }
        index.write(new byte[]{'u', '.'});
        Deflater deflater = new Deflater();
        deflater.setInput(index.toByteArray());
        deflater.finish();
        byte[] packed = new byte[4096];
        int size = deflater.deflate(packed);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write("RPA-2.0 0000000000000019\n".getBytes(StandardCharsets.US_ASCII));
        out.write(packed, 0, size);
        Files.write(new File(dir, path).toPath(), out.toByteArray());
    }

    @Test
    public void aGameOfALaterRenpyWithoutItsSourcesGoesToWindows() throws Exception {
        File dir = game("compiled", LATER, "game/options.rpyc", "game/script.rpyc");
        assertTrue(AgvnRenpyNewer.needsWindows(dir));
        assertFalse(AgvnRenpyGame.canRun(dir));
        assertFalse("as it is added", AgvnRenpyGame.useRenpy(null, RENPY, dir));
        AgvnProfile asks = AgvnProfile.defaultFor("compiled");
        asks.runner = AgvnHtmlGame.RUNNER_RENPY;
        assertFalse("a profile cannot make it readable", AgvnRenpyGame.useRenpy(asks, RENPY, dir));
        assertNull("no Chạy nhẹ to choose in \"Cách chạy\"", AgvnRunMode.lightFor(null, RENPY, dir, null));
        for (String version : new String[]{"(8, 6, 0)", "(8, 6, 2)", "(8, 10, 1)", "(9, 0, 0)\n"}) {
            write(dir, "game/script_version.txt", version);
            assertTrue(version, AgvnRenpyNewer.needsWindows(dir, AgvnRenpyNewer.NEWEST));
        }
    }

    @Test
    public void itsSourcesKeepItOnChayNhe() throws Exception {
        File dir = game("sources", LATER, "game/options.rpy", "game/options.rpyc", "game/script.rpy", "game/script.rpyc",
                "game/tools_ren.py", "game/tools.rpyc", "game/tl/vi/script.rpy", "game/tl/vi/script.rpyc");
        archive(dir, "game/images.rpa", "images/bg.png", "gui/main_menu.png");
        assertFalse(AgvnRenpyNewer.tooNew(dir, AgvnRenpyNewer.NEWEST));
        assertTrue(AgvnRenpyGame.useRenpy(null, RENPY, dir));
        write(dir, "game/tl/vi/screens.rpyc", "");
        assertTrue("one script it cannot make again, in a folder below", AgvnRenpyNewer.needsWindows(dir));
    }

    @Test
    public void scriptsInAnArchiveCountUnlessALooseFileTakesTheirPlace() throws Exception {
        File dir = game("packed", LATER, "game/vietnamese.rpy");
        archive(dir, "game/scripts.rpa", "options.rpyc", "script.rpyc");
        assertTrue(AgvnRenpyNewer.needsWindows(dir));
        for (String loose : new String[]{"options.rpyc", "options.rpy", "script.rpyc", "script.rpy"}) write(dir, "game/" + loose, "");
        assertFalse(AgvnRenpyNewer.needsWindows(dir));
        write(dir, "game/other.rpa", "an archive of the game's own kind");
        assertTrue("Chạy nhẹ cannot read it either", AgvnRenpyNewer.needsWindows(dir));
    }

    @Test
    public void gamesChayNheReadsStay() throws Exception {
        for (String version : new String[]{"(8, 5, 3)", "(8, 0, 3)", ""}) {
            File dir = game("r" + version.replaceAll("\\D", ""), version, "game/options.rpyc", "game/script.rpyc");
            assertFalse(version, AgvnRenpyNewer.tooNew(dir, AgvnRenpyNewer.NEWEST));
            assertTrue(version, AgvnRenpyGame.useRenpy(null, RENPY, dir));
        }
        assertFalse(AgvnRenpyNewer.needsWindows(null));
    }

    /** Nothing else runs it: it is added all the same, and its failure box says why ({@link AgvnLightFailure}). */
    @Test
    public void aCopyWindowsCannotRunStaysOnChayNhe() throws Exception {
        File dir = game("phone", LATER, "game/options.rpyc");
        assertTrue(new File(dir, "Mau.exe").delete());
        assertTrue(AgvnRenpyNewer.tooNew(dir, AgvnRenpyNewer.NEWEST));
        assertFalse(AgvnRenpyNewer.needsWindows(dir));
        assertTrue(AgvnLightGame.canRun(dir, RENPY));
        File noLib = game("nolib", LATER, "game/options.rpyc");
        assertTrue(new File(noLib, "lib/py3-windows-x86_64").renameTo(new File(noLib, "lib/py3-linux-x86_64")));
        assertFalse("its launcher has no Python", AgvnRenpyNewer.needsWindows(noLib));
    }

    @Test
    public void aGameAddedBeforeMovesAtItsNextStart() throws Exception {
        File dir = game("before", LATER, "game/options.rpyc");
        assertNull(AgvnLightRecheck.runner("renpy", RENPY.name(), null, dir));
        assertEquals("a game added now has no runner of its own", "", AgvnLightRecheck.runner("", RENPY.name(), null, dir));
        assertEquals("wine", AgvnLightRecheck.runner("wine", RENPY.name(), null, dir));
        write(dir, "game/options.rpy", ""); // or once Chạy nhẹ has a later Ren'Py
        assertEquals("renpy", AgvnLightRecheck.runner("", RENPY.name(), null, dir));
        assertEquals("renpy", AgvnLightRecheck.runner("renpy", RENPY.name(), null, dir));
    }

    /** A later Ren'Py in the app has to lift this: the test asks for it. */
    @Test
    public void newestIsTheAppsOwnRenpy() throws Exception {
        String gradle = new String(Files.readAllBytes(new File("agvn-renpy.gradle").toPath()), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("def renpyVersion = \"(\\d+\\.\\d+)\\.").matcher(gradle);
        assertTrue(m.find());
        assertEquals(m.group(1), AgvnRenpyNewer.NEWEST[0] + "." + AgvnRenpyNewer.NEWEST[1]);
    }
}
