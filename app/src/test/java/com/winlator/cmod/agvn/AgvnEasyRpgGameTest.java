/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/** Which RPG Maker games "Chạy nhẹ" with EasyRPG Player takes (2000, 2003), and how it starts them. */
public class AgvnEasyRpgGameTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private static final GameExeResolver.Engine RPGMAKER = GameExeResolver.Engine.RPGMAKER;

    private File game(String name, String... files) throws Exception {
        File dir = tmp.newFolder(name);
        for (String rel : files) {
            File f = new File(dir, rel);
            f.getParentFile().mkdirs();
            Files.write(f.toPath(), new byte[0]);
        }
        return dir;
    }

    @Test
    public void aFolderWithTheDatabaseAndTheMapTreeIsA2000Or2003Game() throws Exception {
        assertTrue(AgvnEasyRpgGame.canRun(game("a", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "RPG_RT.ini")));
        assertTrue("in small letters", AgvnEasyRpgGame.canRun(game("b", "rpg_rt.ldb", "rpg_rt.lmt")));
        assertTrue("a copy without the exe", AgvnEasyRpgGame.canRun(game("c", "RPG_RT.ldb", "RPG_RT.lmt")));
        assertFalse("half copied", AgvnEasyRpgGame.canRun(game("d", "RPG_RT.exe", "RPG_RT.ldb")));
        assertFalse(AgvnEasyRpgGame.canRun(game("e", "RPG_RT.exe", "RPG_RT.ini")));
        assertFalse("a folder of that name", AgvnEasyRpgGame.canRun(game("f", "RPG_RT.ldb/x", "RPG_RT.lmt")));
        assertFalse(AgvnEasyRpgGame.canRun(null));
        assertFalse(AgvnEasyRpgGame.canRun(new File(tmp.getRoot(), "gone")));
    }

    @Test
    public void eachRpgMakerGoesToItsOwnEngine() throws Exception {
        File old = game("old", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt");
        File ace = game("ace", "Game.exe", "Game.rgss3a", "Game.ini");
        Files.write(new File(ace, "Game.ini").toPath(), "[Game]\nLibrary=System\\RGSS301.dll\n".getBytes());
        assertTrue(AgvnEasyRpgGame.useEasyRpg(null, RPGMAKER, old));
        assertFalse(AgvnRgssGame.useRgss(null, RPGMAKER, old));
        assertFalse(AgvnEasyRpgGame.useEasyRpg(null, RPGMAKER, ace));
        assertTrue(AgvnRgssGame.useRgss(null, RPGMAKER, ace));
        assertEquals(RPGMAKER, GameExeResolver.detectEngine(old));

        AgvnProfile wine = new AgvnProfile();
        wine.runner = AgvnHtmlGame.RUNNER_WINE;
        assertFalse("the profile says Windows", AgvnEasyRpgGame.useEasyRpg(wine, RPGMAKER, old));
        AgvnProfile own = new AgvnProfile();
        own.runner = AgvnHtmlGame.RUNNER_EASYRPG;
        assertTrue(AgvnEasyRpgGame.useEasyRpg(own, RPGMAKER, old));
        assertFalse(AgvnEasyRpgGame.useEasyRpg(null, GameExeResolver.Engine.WOLFRPG, old));

        AgvnRunMode.Light light = AgvnRunMode.lightFor(null, RPGMAKER, old, new File(old, "RPG_RT.exe"));
        assertNotNull("the library's \"Cách chạy\" offers it", light);
        assertEquals(AgvnHtmlGame.RUNNER_EASYRPG, light.runner);
        File aceExe = new File(ace, "Game.exe");
        assertEquals(AgvnHtmlGame.RUNNER_RGSS, AgvnRunMode.lightFor(null, RPGMAKER, ace, aceExe).runner);
        assertNull(AgvnRunMode.lightFor(wine, RPGMAKER, old, new File(old, "RPG_RT.exe")));
    }

    /** A game added before EasyRPG Player was in the app (0.1.118) stayed on Windows, however slow it was there. */
    @Test
    public void aGameAddedBeforeEasyRpgPlayerGetsItAtItsNextStart() throws Exception {
        File old = game("old", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt");
        String easyRpg = AgvnHtmlGame.RUNNER_EASYRPG, wine = AgvnHtmlGame.RUNNER_WINE;
        assertEquals(easyRpg, AgvnLightRecheck.runner(null, RPGMAKER.name(), null, old));
        assertEquals(easyRpg, AgvnLightRecheck.runner("", RPGMAKER.name(), null, old));
        assertEquals("the player's \"Chạy bằng Windows\" stays", wine,
                AgvnLightRecheck.runner(wine, RPGMAKER.name(), null, old));
        AgvnProfile profile = new AgvnProfile();
        profile.runner = wine;
        assertEquals("the profile says Windows", "", AgvnLightRecheck.runner("", RPGMAKER.name(), profile, old));
        assertEquals("half copied", "", AgvnLightRecheck.runner("", RPGMAKER.name(), null, game("half", "RPG_RT.ldb")));
    }

    /** DynRPG's plugins are Windows DLLs, which EasyRPG Player warns about: only the player moves such a game. */
    @Test
    public void aGameWithDynRpgsPluginsIsNotMovedByItself() throws Exception {
        File patched = game("patched", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "DynLoader.dll", "DynPlugins/a.dll");
        assertTrue(AgvnEasyRpgGame.dynRpg(patched));
        assertEquals("", AgvnLightRecheck.runner("", RPGMAKER.name(), null, patched));
        assertTrue("\"Cách chạy\" and \"Tự sửa lỗi\" still offer it", AgvnEasyRpgGame.canRun(patched));
        assertFalse(AgvnEasyRpgGame.dynRpg(game("plain", "RPG_RT.exe", "RPG_RT.ldb", "ultimate_rt_eb.dll")));
        assertFalse(AgvnEasyRpgGame.dynRpg(null));
    }

    /** EasyRPG Player plays no movie, so a game that may show its own on Windows is moved by the player only. */
    @Test
    public void aGameWithMoviesIsNotMovedByItself() throws Exception {
        File avi = game("avi", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "Movie/op.avi");
        assertEquals("", AgvnLightRecheck.runner("", RPGMAKER.name(), null, avi));
        File mpg = game("mpg", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "movie/ED.MPG");
        assertEquals("", AgvnLightRecheck.runner("", RPGMAKER.name(), null, mpg));
        assertTrue("\"Cách chạy\" and \"Tự sửa lỗi\" still offer it", AgvnEasyRpgGame.canRun(avi));
        // a folder "Movie" with no movie in it is no reason to stay on Windows
        File none = game("none", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "Movie/Thumbs.db", "Movie/op.avi/x");
        assertEquals(AgvnHtmlGame.RUNNER_EASYRPG, AgvnLightRecheck.runner("", RPGMAKER.name(), null, none));
        assertFalse(AgvnEasyRpgGame.hasMovies(game("plain", "RPG_RT.ldb", "op.avi")));
        assertFalse(AgvnEasyRpgGame.hasMovies(null));
    }

    @Test
    public void theNewRunnerIsOneOfChayNhe() {
        assertTrue(AgvnHtmlGame.isValidRunner(AgvnHtmlGame.RUNNER_EASYRPG));
        assertTrue(AgvnHtmlGame.isLight(AgvnHtmlGame.RUNNER_EASYRPG));
        assertTrue(AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_EASYRPG, "KEY_Z"));
        assertTrue(AgvnLightActions.sendable(AgvnHtmlGame.RUNNER_EASYRPG, "KEY_SHIFT_L"));
        String runner = AgvnHtmlGame.RUNNER_EASYRPG;
        assertFalse("EasyRPG Player takes no mouse", AgvnLightActions.sendable(runner, "MOUSE_LEFT_BUTTON"));
        assertEquals("Z is its confirm key already", "KEY_Z", AgvnLightActions.defaultBinding(runner, "KEY_Z"));
        assertNull("it draws the game itself: no X server", AgvnSurfaceFormat.defaultFor("RPGMAKER", runner));
        assertEquals("EasyRPG Player (RPG Maker 2000/2003)", AgvnLightDoctor.runnerName(runner));
    }

    @Test
    public void aGameWithoutItsExeIsStillAGame() throws Exception {
        File copy = game("copy", "RPG_RT.ldb", "RPG_RT.lmt", "Title/title.png");
        assertTrue(AgvnLightGame.canRun(copy, RPGMAKER));
        assertEquals("RPG_RT.exe", AgvnLightGame.placeholderExe(copy, RPGMAKER));
        assertTrue(AgvnLightGame.isGameFile("RPG_RT.ldb"));
        assertTrue(AgvnLightGame.isGameFile("rpg_rt.ldb"));
        assertFalse(AgvnLightGame.isGameFile("RPG_RT.lmt"));
        assertFalse(AgvnLightGame.canRun(game("half", "RPG_RT.ldb"), RPGMAKER));
    }

    @Test
    public void theCommandLineKeepsSavesInTheGameFolder() throws Exception {
        File dir = game("g", "RPG_RT.ldb", "RPG_RT.lmt"), run = tmp.newFolder("easyrpg");
        File font = new File(run, "wt_210k_G.sf2"), log = new File(tmp.getRoot(), "log/easyrpg-player.log");
        List<String> args = AgvnEasyRpgGame.args(dir, run, font, log, false);
        assertEquals(Arrays.asList("--project-path", dir.getAbsolutePath(), "--config-path", run.getAbsolutePath(),
                "--font-path", "/system/fonts", "--log-file", log.getAbsolutePath(), "--soundfont", font.getAbsolutePath(),
                "--fullscreen", "--scaling", "bilinear", "--no-stretch"), args);
        assertFalse("the game saves beside its files, where RPG_RT.exe saves too", args.contains("--save-path"));
        List<String> bare = AgvnEasyRpgGame.args(dir, run, null, null, true);
        assertEquals(Arrays.asList("--project-path", dir.getAbsolutePath(), "--config-path", run.getAbsolutePath(),
                "--font-path", "/system/fonts", "--fullscreen", "--scaling", "bilinear", "--stretch"), bare);
        assertEquals(new File("/sdcard/AGVN-Player/easyrpg/g"),
                AgvnEasyRpgGame.publicDir(new File("/sdcard/AGVN-Player"), new File("/sdcard/Download/g")));
    }

    /** The library in the app is the one scripts/agvn/easyrpg/build-easyrpg.sh pinned; its license text is there. */
    @Test
    public void theEngineIsTheBuildThePinsName() throws Exception {
        Properties pins = new Properties();
        try (java.io.Reader in = Files.newBufferedReader(new File("../scripts/agvn/pins.txt").toPath())) {
            pins.load(in);
        }
        File lib = new File("src/main/jniLibs/arm64-v8a/libeasyrpg.so");
        assertTrue(lib.isFile());
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        StringBuilder hex = new StringBuilder();
        for (byte b : md.digest(Files.readAllBytes(lib.toPath()))) hex.append(String.format("%02x", b));
        assertEquals(pins.getProperty("easyrpg_so_sha256"), hex.toString());
        String license = new String(Files.readAllBytes(new File("src/main/assets/agvn/easyrpg-license.txt").toPath()),
                java.nio.charset.StandardCharsets.UTF_8);
        for (String part : new String[]{"EasyRPG Player 0.8.1.1", "liblcf", "ICU 77.1", "SDL 2.28.1", "mpg123",
                "FluidLite", "GNU GENERAL PUBLIC LICENSE", "GNU LESSER GENERAL PUBLIC LICENSE"}) {
            assertTrue(part, license.contains(part));
        }
    }
}
