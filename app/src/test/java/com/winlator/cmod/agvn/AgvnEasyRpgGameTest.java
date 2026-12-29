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
import java.util.Collections;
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

    /** A game added before EasyRPG Player was in the app runs well on Windows: no start moves it by itself. */
    @Test
    public void aGameAlreadyInTheLibraryStaysOnWindows() throws Exception {
        File old = game("old", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt");
        assertNull(AgvnLightRecheck.runner(null, RPGMAKER.name(), null, old));
        assertEquals("", AgvnLightRecheck.runner("", RPGMAKER.name(), null, old));
        String wine = AgvnHtmlGame.RUNNER_WINE;
        assertEquals(wine, AgvnLightRecheck.runner(wine, RPGMAKER.name(), null, old));
    }

    /** EasyRPG Player plays no movie: "Thêm game" says so and lets the player pick the way the game runs. */
    @Test
    public void aGameWithMoviesAsksHowItRunsAsItIsAdded() throws Exception {
        assertTrue("asked", asked(game("avi", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "Movie/op.avi"), null, null));
        File mpg = game("mpg", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "movie/ED.MPG");
        assertTrue("in the library, on Windows until now", asked(mpg, null, ""));
        assertFalse("on \"Chạy nhẹ\" already", asked(mpg, null, AgvnHtmlGame.RUNNER_EASYRPG));
        assertFalse("its profile has picked", asked(mpg, AgvnHtmlGame.RUNNER_EASYRPG, null));
        assertFalse("no exe for Windows", asked(game("copy", "RPG_RT.ldb", "RPG_RT.lmt", "Movie/op.avi"), null, null));

        // these games' previews say that the movies are skipped, others' do not
        assertTrue(skipped(mpg, AgvnHtmlGame.RUNNER_EASYRPG));
        assertFalse("on Windows by the player's choice", skipped(mpg, AgvnHtmlGame.RUNNER_WINE));
        assertFalse(skipped(game("none", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "Movie/Thumbs.db", "Movie/op.avi/x"), null));
        assertFalse(skipped(game("plain", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt", "op.avi"), null));
        assertFalse(AgvnEasyRpgGame.hasMovies(null));
    }

    private static boolean skipped(File dir, String runnerNow) throws Exception {
        AgvnGameImporter.Candidate c = AgvnGameImporter.load(dir);
        return AgvnImportFilms.skipped(AgvnRunMode.atImport(c.profile, c.engine, dir, new File(dir, c.exe), runnerNow), dir);
    }

    private static boolean asked(File dir, String profileRunner, String runnerNow) throws Exception {
        AgvnGameImporter.Candidate c = AgvnGameImporter.load(dir);
        c.profile.runner = profileRunner;
        assertTrue(skipped(dir, runnerNow));
        return AgvnImportFilms.asks(c, runnerNow);
    }

    /** Since EasyRPG Player 0.8.2 battles of the English RPG Maker 2003 wait; a game in the library keeps them running. */
    @Test
    public void onlyAGameAddedNowGetsTheNewBattles() throws Exception {
        File dir = game("g", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt"), card = new File(tmp.getRoot(), "g.desktop");
        assertTrue(AgvnEasyRpgGame.addedNow(card, dir));
        assertFalse("another maker's game", AgvnEasyRpgGame.addedNow(card, game("vx", "Game.exe", "Game.rgss2a")));
        Files.write(card.toPath(), "[Desktop Entry]\n".getBytes());
        assertFalse("in the library already, added again", AgvnEasyRpgGame.addedNow(card, dir));
        String mark = AgvnEasyRpgGame.EXTRA_OWN_BATTLES;
        assertTrue("and what it was added with stays", Arrays.asList(AgvnGameImporter.KEPT_EXTRAS).contains(mark));

        assertTrue("a card without the mark", AgvnEasyRpgGame.battlesAsBefore(Collections.emptyMap()));
        assertFalse(AgvnEasyRpgGame.battlesAsBefore(Collections.singletonMap(mark, "1")));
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

    @Test
    public void aThaiGameGetsThePhonesThaiFont() throws Exception {
        File thai = game("thai", "RPG_RT.ldb", "RPG_RT.lmt", "rpg_rt.ini"), other = game("other", "RPG_RT.ini");
        Files.write(new File(thai, "rpg_rt.ini").toPath(), "[RPG_RT]\r\nGameTitle=x\r\n[EasyRPG]\r\nEncoding=874\r\n".getBytes());
        Files.write(new File(other, "RPG_RT.ini").toPath(), "[EasyRPG]\r\nEncoding=932\r\n".getBytes());
        File config = tmp.newFolder("config"), fonts = game("fonts", "NotoSansCJK-Regular.ttc", "NotoSansThai-Bold.ttf",
                "NotoSansThai-Regular.ttf", "NotoSerifThai-Regular.ttf", "NotoSansThaiUI-Regular.ttf", "NotoSansThaiUI-Bold.ttf");
        String font = new File(fonts, "NotoSansThaiUI-Regular.ttf").getPath();
        assertEquals(Arrays.asList("--font1", font, "--font2", font), AgvnEasyRpgThai.args(thai, config, fonts));
        File newer = game("newer", "NotoSansThai-VF.ttf");
        assertEquals(new File(newer, "NotoSansThai-VF.ttf").getPath(), AgvnEasyRpgThai.args(thai, config, newer).get(1));
        assertTrue("a phone without one", AgvnEasyRpgThai.args(thai, config, config).isEmpty());
        assertTrue("a Japanese game", AgvnEasyRpgThai.args(other, config, fonts).isEmpty());
        assertTrue("no RPG_RT.ini", AgvnEasyRpgThai.args(config, config, fonts).isEmpty());
        Files.write(new File(config, "config.ini").toPath(), "[Player]\nFont1=\nFont1Size=12\n".getBytes());
        assertFalse(AgvnEasyRpgThai.args(thai, config, fonts).isEmpty());
        Files.write(new File(config, "config.ini").toPath(), "[Player]\nFont1=/system/fonts/Roboto-Regular.ttf\n".getBytes());
        assertTrue("the player's own pick", AgvnEasyRpgThai.args(thai, config, fonts).isEmpty());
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
        byte[] code = Files.readAllBytes(lib.toPath());
        for (byte b : md.digest(code)) hex.append(String.format("%02x", b));
        assertEquals(pins.getProperty("easyrpg_so_sha256"), hex.toString());
        String words = new String(code, java.nio.charset.StandardCharsets.ISO_8859_1);
        for (String set : new String[]{"AGVN_EASYRPG_ERROR_FILE", "AGVN_EASYRPG_ATB_ACTIVE"}) {
            assertTrue("AgvnEasyRpgActivity sets it, the library reads it: " + set, words.contains(set));
        }
        String license = new String(Files.readAllBytes(new File("src/main/assets/agvn/easyrpg-license.txt").toPath()),
                java.nio.charset.StandardCharsets.UTF_8);
        for (String part : new String[]{"EasyRPG Player 0.8.2", "liblcf 0.8.2", "ICU 77.1", "SDL 2.28.1", "mpg123",
                "FluidLite", "GNU GENERAL PUBLIC LICENSE", "GNU LESSER GENERAL PUBLIC LICENSE"}) {
            assertTrue(part, license.contains(part));
        }
    }
}
