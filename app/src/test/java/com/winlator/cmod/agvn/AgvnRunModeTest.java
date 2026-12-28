/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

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
        for (String name : new String[] {"RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt"})
            assertEquals(true, new File(old, name).createNewFile());
        String maker = GameExeResolver.Engine.RPGMAKER.name();
        assertEquals("easyrpg", AgvnLightRecheck.runner("", maker, null, old));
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
