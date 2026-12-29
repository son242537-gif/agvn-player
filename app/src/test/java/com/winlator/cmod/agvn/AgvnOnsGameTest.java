/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

/** NScripter on "Chạy nhẹ": which game, how its script is written, its command line, and nothing of it before the engine is published. */
public class AgvnOnsGameTest {
    private static final GameExeResolver.Engine NSCRIPTER = GameExeResolver.Engine.NSCRIPTER;
    private static final String JAPANESE = ";mode800\r\n*define\r\n「おはよう、今日はいい天気ですね」\\\r\nカタカナも漢字も。@\r\n";
    private static final String CHINESE = ";mode800\r\n*define\r\n“你好，今天天气真不错。”\\\r\n我们一起去学校吧！@\r\n";
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File put(File dir, String name, byte[] bytes) throws Exception {
        File file = new File(dir, name);
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), bytes);
        return file;
    }

    private String encodingOf(String name, byte[] text, int[] key, int add) throws Exception {
        byte[] kept = text.clone();
        for (int i = 0; i < kept.length; i++) kept[i] = (byte) (kept[i] + add ^ key[i % key.length]);
        return AgvnOnsGame.encoding(put(tmp.getRoot(), name, kept));
    }

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void whichGame() throws Exception {
        for (String script : new String[]{"0.txt", "00.txt", "nscript.dat", "NSCRIPT.DAT", "nscr_sec.dat", "onscript.nt2", "onscript.nt3"}) {
            File dir = tmp.newFolder();
            put(dir, script, new byte[1]);
            assertTrue(script, AgvnOnsGame.canRun(dir));
        }
        File keyed = tmp.newFolder("keyed");
        put(keyed, "nscript.___", new byte[1]);
        assertFalse("its key is in the exe", AgvnOnsGame.canRun(keyed));
        put(keyed, "game.exe", new byte[1]);
        assertTrue(AgvnOnsGame.canRun(keyed));
        assertFalse("archives alone", AgvnOnsGame.canRun(tmp.newFolder("empty")));
        assertFalse(AgvnOnsGame.canRun(null));
    }

    @Test
    public void howTheScriptIsWritten() throws Exception {
        int[] plain = {0}, dat = {0x84}, sec = {0x79, 0x57, 0x0D, 0x80, 0x04}, nt2 = {0x85};
        byte[] sjis = JAPANESE.getBytes("windows-31j"), gbk = CHINESE.getBytes("GBK"), utf8 = JAPANESE.getBytes(StandardCharsets.UTF_8);
        for (Object[] c : new Object[][]{{"0.txt", plain, 0}, {"nscript.dat", dat, 0}, {"nscr_sec.dat", sec, 0}, {"onscript.nt2", nt2, 1}}) {
            String name = (String) c[0];
            assertEquals(name, "sjis", encodingOf(name, sjis, (int[]) c[1], (int) c[2]));
            assertEquals(name, "gbk", encodingOf(name, gbk, (int[]) c[1], (int) c[2]));
            assertEquals(name, "utf8", encodingOf(name, utf8, (int[]) c[1], (int) c[2]));
        }
        assertEquals("sjis", encodingOf("0.txt", "*start\r\n`Hello.\\\r\n".getBytes(StandardCharsets.US_ASCII), plain, 0));
        assertEquals("sjis", AgvnOnsGame.encoding(put(tmp.getRoot(), "onscript.nt3", new byte[]{-1, -2, -3})));
        assertEquals("sjis", AgvnOnsGame.encoding(null));
        // the part that is looked at ends in the middle of a letter
        byte[] large = new byte[300 << 10];
        for (int i = 0; i < large.length; i++) large[i] = utf8[i % utf8.length];
        assertEquals("utf8", encodingOf("0.txt", large, plain, 0));
    }

    @Test
    public void theCommandLine() throws Exception {
        File dir = tmp.newFolder("game"), font = new File(tmp.getRoot(), "app.ttf");
        put(dir, "0.txt", JAPANESE.getBytes("windows-31j"));
        String saves = new File(dir, AgvnOnsGame.SAVES).getPath();
        assertEquals(Arrays.asList("--root", dir.getPath(), "--save-dir", saves, "--font", font.getPath(), "--enc:sjis"), AgvnOnsGame.args(dir, font));
        File own = put(dir, "Default.TTF", new byte[1]);
        put(dir, "ons_args", "--sharpness 1 --enc:utf8".getBytes(StandardCharsets.US_ASCII));
        List<String> args = AgvnOnsGame.args(dir, font);
        assertTrue("the game's own font", args.get(args.indexOf("--font") + 1).equalsIgnoreCase(own.getPath()));
        assertFalse("the game says itself how it is written: " + args, args.toString().contains("--enc:"));
        File keyed = tmp.newFolder("keyed"), exe = put(keyed, "game.exe", new byte[1]);
        put(keyed, "nscript.___", new byte[1]);
        args = AgvnOnsGame.args(keyed, font);
        assertEquals(exe.getPath(), args.get(args.indexOf("--key-exe") + 1));
    }

    @Test
    public void nothingChangesBeforeTheEngineIsPublished() throws Exception {
        assertTrue("a build that deletes no download of it", Arrays.asList(AgvnParts.ALL).contains(AgvnOnsGame.PART));
        boolean on = AgvnOnsGame.PART.published();
        assertEquals("size and SHA-256 come together", on, AgvnOnsGame.PART.sha256.length() == 64);
        File dir = tmp.newFolder("game"), exe = put(dir, "nscr.exe", new byte[1]);
        put(dir, "nscript.dat", new byte[1]);
        AgvnRunMode.Light light = AgvnRunMode.lightFor(null, NSCRIPTER, dir, exe);
        assertEquals("Cách chạy", on ? AgvnHtmlGame.RUNNER_ONS : null, light != null ? light.runner : null);
        assertNull("never the importer's", AgvnRunMode.atImport(new AgvnProfile(), NSCRIPTER, dir, exe, null));
        assertFalse(source("src/main/java/com/winlator/cmod/agvn/AgvnFixes.java").contains("RUNNER_ONS"));
    }

    @Test
    public void aRunnerLikeTheOthers() throws Exception {
        String runner = AgvnHtmlGame.RUNNER_ONS;
        assertTrue(AgvnHtmlGame.isLight(runner) && AgvnHtmlGame.isValidRunner(runner) && AgvnRunMode.savesApart(runner, null));
        assertEquals("OnscripterYuri (NScripter)", AgvnLightDoctor.runnerName(runner));
        assertEquals("the engine hears no mouse", KeyEvent.KEYCODE_ESCAPE, AgvnOnsHost.key("MOUSE_RIGHT_BUTTON"));
        assertEquals(KeyEvent.KEYCODE_ENTER, AgvnOnsHost.key("MOUSE_LEFT_BUTTON"));
        assertEquals(KeyEvent.KEYCODE_SPACE, AgvnOnsHost.key("KEY_SPACE"));
        assertEquals(0, AgvnOnsHost.key("GAMEPAD_BUTTON_A"));
        List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(tmp.getRoot(), "NSCRIPTER");
        assertEquals(new File(tmp.getRoot(), AgvnOnsGame.SAVES), places.get(1).dir);
        String manifest = source("src/main/AndroidManifest.xml");
        for (String name : new String[]{"AgvnOnsActivity", "AgvnKeepAlive$Ons"}) {
            String entry = manifest.substring(manifest.indexOf("agvn." + name + "\""));
            assertTrue(name, entry.substring(0, entry.indexOf("/>")).contains("android:process=\":onscripter\""));
        }
    }

    /** The names the library is built with (scripts/agvn/onscripter) and calls are the ones the app has. */
    @Test
    public void theLibraryFindsTheApp() throws Exception {
        String cmake = source("../scripts/agvn/onscripter/CMakeLists.txt"), script = source("../scripts/agvn/onscripter/build-onsyuri.sh");
        assertTrue(cmake.contains("SDL_JAVA_PACKAGE_PATH=" + ONScripter.class.getPackage().getName().replace('.', '_')));
        assertEquals(int.class, ONScripter.class.getDeclaredMethod("nativeInitJavaCallbacks").getReturnType());
        assertEquals(void.class, ONScripter.class.getMethod("playVideo", byte[].class).getReturnType());
        assertEquals(int.class, ONScripter.class.getMethod("getFD", byte[].class, int.class).getReturnType());
        assertEquals(int.class, ONScripter.class.getMethod("mkdir", byte[].class).getReturnType());
        assertTrue(script.contains(AgvnOnsGame.LIBRARY) && script.contains(AgvnOnsGame.PART.file));
    }
}
