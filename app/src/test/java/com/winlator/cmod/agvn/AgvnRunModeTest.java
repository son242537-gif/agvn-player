/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

public class AgvnRunModeTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File rpgMakerMv() throws Exception {
        File dir = tmp.newFolder("MV Game");
        File www = new File(dir, "www");
        assertEquals(true, www.mkdirs());
        assertEquals(true, new File(www, "index.html").createNewFile());
        assertEquals(true, new File(dir, "Game.exe").createNewFile());
        return dir;
    }

    @Test
    public void aPageGameHasItsWayBackToLight() throws Exception {
        File dir = rpgMakerMv();
        AgvnRunMode.Light light = AgvnRunMode.lightFor(null, GameExeResolver.Engine.RPGMAKER_MV, dir, new File(dir, "Game.exe"));
        assertNotNull(light);
        assertEquals(AgvnHtmlGame.RUNNER_HTML, light.runner);
        assertEquals(new File(dir, "www/index.html").getAbsolutePath(), light.index);
    }

    @Test
    public void aWindowsOnlyGameHasNone() throws Exception {
        File dir = tmp.newFolder("Unity Game");
        assertNull(AgvnRunMode.lightFor(null, GameExeResolver.Engine.UNITY, dir, new File(dir, "Game.exe")));
        assertNull(AgvnRunMode.lightFor(null, GameExeResolver.Engine.UNITY, new File(dir, "gone"), null));
        assertNull(AgvnRunMode.lightFor(null, GameExeResolver.Engine.UNITY, null, null));
    }

    @Test
    public void aProfileThatSaysWindowsDecides() throws Exception {
        File dir = rpgMakerMv();
        AgvnProfile profile = AgvnProfile.defaultFor("MV Game");
        profile.runner = AgvnHtmlGame.RUNNER_WINE;
        assertNull(AgvnRunMode.lightFor(profile, GameExeResolver.Engine.RPGMAKER_MV, dir, new File(dir, "Game.exe")));
    }

    private File game(String folder, Object... files) throws Exception {
        File dir = tmp.newFolder(folder);
        for (int i = 0; i < files.length; i += 2) {
            File f = new File(dir, (String) files[i]);
            f.getParentFile().mkdirs();
            Object content = files[i + 1];
            java.nio.file.Files.write(f.toPath(), content instanceof byte[] ? (byte[]) content : ((String) content).getBytes());
        }
        return dir;
    }

    /** The runner "Thêm game" gives the game of {@code dir}, as its preview says it; null for Windows. */
    private static String added(File dir, String runnerNow) throws Exception {
        AgvnGameImporter.Candidate c = AgvnGameImporter.load(dir);
        AgvnRunMode.Light light = AgvnRunMode.atImport(c.profile, c.engine, dir, new File(dir, c.exe), runnerNow);
        return light != null ? light.runner : null;
    }

    /** The preview named four kinds of "Chạy nhẹ" game one by one and left RPG Maker 2000/2003 out. */
    @Test
    public void theImporterAndItsPreviewAskTheSameForEveryKindOfGame() throws Exception {
        File easyRpg = game("RM2k", "RPG_RT.exe", "MZ", "RPG_RT.ldb", "", "RPG_RT.lmt", "");
        assertEquals(AgvnHtmlGame.RUNNER_EASYRPG, added(easyRpg, null));
        assertEquals(AgvnHtmlGame.RUNNER_HTML, added(game("MV", "Game.exe", "MZ", "www/index.html", "", "www/js/rpg_core.js", ""), null));
        assertEquals(AgvnHtmlGame.RUNNER_HTML, added(game("Tyrano", "Game.exe", "MZ", "index.html", "", "tyrano/x", ""), null));
        assertEquals(AgvnHtmlGame.RUNNER_RGSS, added(game("Ace", "Game.exe", "MZ", "Game.ini",
                "[Game]\nLibrary=System\\RGSS301.dll\nRTP=RPGVXAce\n", "Game.rgss3a", ""), null));
        assertEquals(AgvnHtmlGame.RUNNER_GODOT, added(game("Godot", "Game.exe", "MZ", "Game.pck",
                AgvnGodotLightTest.game(2, 2, "main.gd", "extends Node".getBytes())), null));
        assertNull(added(game("Unity", "Game.exe", "MZ", "UnityPlayer.dll", ""), null));
        assertNull(added(game("Kiri", "Game.exe", "MZ", "data.xp3", ""), null));

        assertNull("the player's Windows stays", added(easyRpg, AgvnHtmlGame.RUNNER_WINE));
        assertEquals(AgvnHtmlGame.RUNNER_EASYRPG, added(easyRpg, ""));
        File phone = game("RM2k phone", "RPG_RT.ldb", "", "RPG_RT.lmt", "");
        assertEquals("no exe to run on Windows", AgvnHtmlGame.RUNNER_EASYRPG, added(phone, AgvnHtmlGame.RUNNER_WINE));

        File bat = new File(easyRpg, "start.bat");
        assertTrue(bat.createNewFile());
        AgvnGameImporter.Candidate picked = AgvnGameImporter.load(easyRpg, AgvnProfileCatalog.EMPTY, "start.bat");
        assertNull("a .bat the player picked, not the folder's game", AgvnRunMode.atImport(picked.profile, picked.engine, easyRpg, bat, null));
        assertTrue("and the next start does not look at the folder again", AgvnRunMode.keepsWindows(picked.profile, bat, null));
    }

    /** Another .exe picked by hand in such a folder still became "Chạy nhẹ": the folder's game ran, not what was picked. */
    @Test
    public void anotherExePickedByHandRunsItselfOnWindows() throws Exception {
        File ace = game("Ace", "Game.exe", "MZ", "Config.exe", "MZ", "Game.ini", "[Game]\nLibrary=System\\RGSS301.dll\n", "Game.rgss3a", "");
        assertEquals(AgvnHtmlGame.RUNNER_RGSS, added(ace, null));
        AgvnGameImporter.Candidate config = AgvnGameImporter.load(ace, AgvnProfileCatalog.EMPTY, "Config.exe");
        File exe = new File(ace, "Config.exe");
        assertTrue(config.profile.beside);
        assertNull(AgvnRunMode.atImport(config.profile, config.engine, ace, exe, null));
        assertTrue("and the next start does not look at the folder again", AgvnRunMode.keepsWindows(config.profile, exe, ""));
        assertEquals("one in the library stays as it runs", AgvnHtmlGame.RUNNER_RGSS,
                AgvnRunMode.atImport(config.profile, config.engine, ace, exe, AgvnHtmlGame.RUNNER_RGSS).runner);

        AgvnGameImporter.Candidate game = AgvnGameImporter.load(ace, AgvnProfileCatalog.EMPTY, "Game.exe"); // as from Download
        assertEquals("the folder's own game, picked", AgvnHtmlGame.RUNNER_RGSS,
                AgvnRunMode.atImport(game.profile, game.engine, ace, new File(ace, "Game.exe"), null).runner);

        File renpy = game("Rpy", "Rpy.exe", "MZ", "Rpy Save Editor.exe", "MZ", "renpy/x", "", "game/script.rpyc", "");
        assertTrue(AgvnGameImporter.load(renpy, AgvnProfileCatalog.EMPTY, "Rpy Save Editor.exe").profile.beside);
        File two = game("Two", "one.exe", "MZ", "two.exe", "MZ");
        assertEquals("each a game of the collection", false, AgvnGameImporter.load(two, AgvnProfileCatalog.EMPTY, "two.exe").profile.beside);
    }

    /**
     * A "Chạy nhẹ" the player picked in "Cách chạy", for a kind of game that gets none by itself: "Cập nhật" sent it to
     * Windows, and a Ren'Py game's saves made since then are not where Windows reads.
     */
    @Test
    public void addedAgainAGameStaysOnTheChayNheThePlayerPicked() throws Exception {
        File renpy7 = game("Renpy7", "Mau.exe", "MZ", "Mau.py", "", "lib/windows-i686/python.exe", "", "game/script.rpyc", "");
        assertEquals(AgvnHtmlGame.RUNNER_RENPY, added(renpy7, AgvnHtmlGame.RUNNER_RENPY));
        assertNull("a new one goes to Windows", added(renpy7, null));
        assertNull("one with no runner stays there", added(renpy7, ""));
        assertNull("so does the player's Windows", added(renpy7, AgvnHtmlGame.RUNNER_WINE));
        File krkr = game("Krkr", "Game.exe", "MZ", "data.xp3", Xp3Fixture.archive(true, true, true,
                new String[] {"startup.tjs"}, new byte[][] {"Scripts.execStorage(\"system/Initialize.tjs\");\n".getBytes()}));
        assertEquals(AgvnHtmlGame.RUNNER_KRKR2, added(krkr, AgvnHtmlGame.RUNNER_KRKR2));
        assertNull(added(krkr, null));
        AgvnProfile p = AgvnProfile.defaultFor("Renpy7");
        p.runner = AgvnHtmlGame.RUNNER_WINE;
        assertNull("the profile decides", AgvnRunMode.atImport(p, GameExeResolver.Engine.RENPY, renpy7,
                new File(renpy7, "Mau.exe"), AgvnHtmlGame.RUNNER_RENPY));
        assertNull("nothing here runs on Chạy nhẹ any more", added(game("Unity", "Game.exe", "MZ", "UnityPlayer.dll", ""),
                AgvnHtmlGame.RUNNER_RENPY));
    }

    @Test
    public void anUnknownEngineNameIsNoEngine() {
        assertEquals(GameExeResolver.Engine.UNKNOWN, AgvnRunMode.engine(""));
        assertEquals(GameExeResolver.Engine.RENPY, AgvnRunMode.engine("RENPY"));
    }

    /** A game that is on "Chạy nhẹ" and has its exe can always be sent back to Windows (18/12/2026). */
    @Test
    public void aGameOnLightRunAlwaysHasTheWayBackToWindows() {
        assertEquals("nothing offers Chạy nhẹ, and it is not on it: only Windows", 0, AgvnRunMode.ways(false, true, false));
        assertEquals("on Chạy nhẹ by an old offer, its profile says Windows: the choice, so it can go back",
                2, AgvnRunMode.ways(false, true, true));
        assertEquals(2, AgvnRunMode.ways(true, true, false));
        assertEquals(2, AgvnRunMode.ways(true, true, true));
        assertEquals("no exe to run in Windows", 1, AgvnRunMode.ways(true, false, true));
        assertEquals(1, AgvnRunMode.ways(false, false, true));
        assertEquals(0, AgvnRunMode.ways(false, false, false));
    }

    /**
     * A game added long ago has no runner in its file: "Cách chạy" marks Windows as its way, and its next start moves
     * it to "Chạy nhẹ". Windows picked there before that start was taken for no change and not kept.
     */
    @Test
    public void windowsPickedForAGameWithNoRunnerIsRemembered() throws Exception {
        File old = tmp.newFolder("Old");
        for (String name : new String[] {"Game.exe", "Game.rgss3a"})
            assertEquals(true, new File(old, name).createNewFile());
        java.nio.file.Files.write(new File(old, "Game.ini").toPath(), "[Game]\nLibrary=System\\RGSS301.dll\n".getBytes());
        String maker = GameExeResolver.Engine.RPGMAKER.name();
        assertEquals("rgss", AgvnLightRecheck.runner("", maker, null, old));
        assertEquals("what toWindows writes keeps it there", "wine",
                AgvnLightRecheck.runner(AgvnHtmlGame.RUNNER_WINE, maker, null, old));
        String dialog = new String(java.nio.file.Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/agvn/AgvnRunModeDialog.java").toPath()),
                java.nio.charset.StandardCharsets.UTF_8);
        int same = dialog.indexOf("if ((which == 0) == nowLight) {");
        int kept = dialog.indexOf(
                "if (shortcut.getExtra(AgvnHtmlGame.EXTRA_RUNNER).isEmpty()) AgvnRunMode.toWindows(shortcut);", same);
        org.junit.Assert.assertTrue(same > 0 && kept > same && kept < dialog.indexOf("return;", same));
    }

    @Test
    public void theProfilesWindowsIsOneRuleForCachChayAndTuSuaLoi() throws Exception {
        AgvnProfile wine = AgvnProfile.defaultFor("G");
        wine.runner = AgvnHtmlGame.RUNNER_WINE;
        org.junit.Assert.assertTrue(AgvnRunMode.saysWindows(wine));
        org.junit.Assert.assertFalse(AgvnRunMode.saysWindows(AgvnProfile.defaultFor("G")));
        org.junit.Assert.assertFalse(AgvnRunMode.saysWindows(null));
        String fixes = new String(java.nio.file.Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/agvn/AgvnRenpyWine.java").toPath()),
                java.nio.charset.StandardCharsets.UTF_8);
        org.junit.Assert.assertTrue(fixes.contains("!AgvnRunMode.saysWindows(profile) && AgvnRenpyPy2.canTry(gameDir)"));
        org.junit.Assert.assertTrue(fixes.contains("if (!offersLight(profile(s), dir)) return null;"));
        // and for every other "Chạy nhẹ" of "Tự sửa lỗi", which had offered it whatever the profile said (29/12/2026)
        String make = new String(java.nio.file.Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/agvn/AgvnFixes.java").toPath()),
                java.nio.charset.StandardCharsets.UTF_8);
        org.junit.Assert.assertTrue(make.contains(
                "TO_LIGHT.contains(id) && (light || AgvnRunMode.saysWindows(AgvnRenpyWine.profile(s)))) return null;"));
    }
}
