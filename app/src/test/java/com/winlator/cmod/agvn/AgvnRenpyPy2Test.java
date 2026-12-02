/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

/**
 * A Ren'Py 7 game (Python 2) on "Chạy nhẹ", on trial: who picks it, where its saves go, and what "Tự sửa lỗi" offers a
 * Ren'Py game on Windows (a Ren'Py 7.3.5 game, POCO F8 Pro, 07/11/2026).
 */
public class AgvnRenpyPy2Test {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File game(String name, String... paths) throws Exception {
        File dir = tmp.newFolder(name);
        for (String rel : new String[]{"game/script.rpyc", "MyGame.py", "MyGame.exe"}) write(dir, rel, "");
        for (String rel : paths) {
            if (rel.endsWith("/")) new File(dir, rel).mkdirs();
            else write(dir, rel, rel);
        }
        return dir;
    }

    private static void write(File dir, String rel, String text) throws Exception {
        File f = new File(dir, rel);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void onlyThePlayerOrTheProfileTakesARenpy7GameToChayNhe() throws Exception {
        File r7 = game("r735", "lib/windows-i686/", "lib/pythonlib2.7/");
        assertTrue(AgvnRenpyPy2.canTry(r7));
        assertFalse(AgvnRenpyGame.canRun(r7));
        assertFalse("not by itself: games that run well in Wine stay there",
                AgvnRenpyGame.useRenpy(null, GameExeResolver.Engine.RENPY, r7));
        AgvnProfile p = AgvnProfile.defaultFor("r735");
        p.runner = "renpy";
        assertTrue("the profile asks for it", AgvnRenpyGame.useRenpy(p, GameExeResolver.Engine.RENPY, r7));
        assertEquals(AgvnHtmlGame.RUNNER_RENPY,
                AgvnLightRecheck.runner(null, GameExeResolver.Engine.RENPY.name(), p, r7));
        assertNull("no runner of its own stays Wine's", AgvnLightRecheck.runner(null, GameExeResolver.Engine.RENPY.name(), null, r7));
        assertFalse("no game/ folder", AgvnRenpyPy2.canTry(tmp.newFolder("empty")));
        assertFalse(AgvnRenpyPy2.canTry(game("r8", "lib/py3-windows-x86_64/")));
    }

    @Test
    public void theTrialKeepsItsOwnSavesWithACopyOfTheGames() throws Exception {
        File r7 = game("saves", "lib/py2-windows-x86_64/", "game/saves/1-1-LT1.save", "game/saves/persistent");
        File logs = new File(tmp.getRoot(), "AGVN-Player/renpy/saves");
        assertEquals(2, AgvnRenpyPy2.prepareSaves(r7, logs));
        File own = AgvnRenpyPy2.savesDir(logs);
        assertTrue(new File(own, "persistent").isFile());
        Files.write(new File(own, "persistent").toPath(), "Ren'Py 8".getBytes(StandardCharsets.UTF_8));
        assertEquals("copied once, never over the trial's own", 0, AgvnRenpyPy2.prepareSaves(r7, logs));
        assertEquals("game/saves/persistent", new String(Files.readAllBytes(new File(r7, "game/saves/persistent").toPath()),
                StandardCharsets.UTF_8));
        File q = new File("/q");
        Map<String, String> env = AgvnRenpyGame.environment(new File("/data/renpy8"), r7, logs, "/base.apk", q, true);
        assertEquals("Ren'Py's first save folder is ANDROID_OLD_PUBLIC/game/saves", logs.getPath(), env.get("ANDROID_OLD_PUBLIC"));
        assertEquals("1", env.get("AGVN_RENPY_PY2"));
        Map<String, String> r8 = AgvnRenpyGame.environment(new File("/data/renpy8"), game("r85", "lib/py3-windows-x86_64/"),
                logs, "/base.apk", q, false);
        assertFalse(r8.containsKey("AGVN_RENPY_PY2"));
        // on Ren'Py 7 itself the game's saves are its own: in the game's folder, where its Windows version reads them
        File engine7 = new File("/data/renpy7");
        Map<String, String> seven = AgvnRenpyGame.environment(engine7, r7, logs, "/base.apk", q, false);
        assertEquals(r7.getPath(), seven.get("ANDROID_OLD_PUBLIC"));
        // spelled as the machine running the tests spells paths: a Windows PC writes it with backslashes
        assertEquals(engine7.getPath(), seven.get("ANDROID_PRIVATE"));
        assertFalse(seven.containsKey("AGVN_RENPY_PY2"));
    }

    @Test
    public void aRenpy7GameGoesToRenpy7UnlessItsTrialHasSaves() throws Exception {
        assertTrue(AgvnRenpy7.wanted(true, 2, false));
        assertFalse("its trial's saves are Ren'Py 8's, which Ren'Py 7 cannot read", AgvnRenpy7.wanted(true, 2, true));
        assertFalse("a Ren'Py 8 game", AgvnRenpy7.wanted(true, 3, false));
        assertFalse("a folder that is no Ren'Py game", AgvnRenpy7.wanted(true, 0, false));
        assertFalse("an APK without Ren'Py 7", AgvnRenpy7.wanted(false, 2, false));
        File saves = new File(tmp.getRoot(), "AGVN-Player/renpy/seven/game/saves");
        assertFalse("no folder yet", AgvnRenpy7.hasFiles(saves));
        assertTrue(saves.mkdirs());
        assertFalse("an empty folder", AgvnRenpy7.hasFiles(saves));
        assertTrue(new File(saves, "persistent").createNewFile());
        assertFalse("a file with nothing in it", AgvnRenpy7.hasFiles(saves));
        Files.write(new File(saves, "persistent").toPath(), "x".getBytes(StandardCharsets.UTF_8));
        assertTrue(AgvnRenpy7.hasFiles(saves));
        assertFalse(AgvnRenpy7.hasFiles(null));
        assertEquals("renpy7", AgvnRenpyFiles.dir(7));
        assertEquals("renpy8", AgvnRenpyFiles.dir(8));
        assertEquals("agvn/renpy7.zip", AgvnRenpyFiles.zip(7));
    }

    @Test
    public void angleIsTheOldRendererUpToRenpy73() throws Exception {
        assertArrayEquals(new int[]{7, 3}, AgvnRenpyWine.version("(7, 3, 5)\n"));
        assertNull(AgvnRenpyWine.version(""));
        File v735 = game("v735");
        write(v735, "game/script_version.txt", "(7, 3, 5)");
        assertEquals("angle", AgvnRenpyWine.renderer(v735));
        File v74 = game("v74");
        write(v74, "game/script_version.txt", "(7, 4, 11)");
        assertEquals("angle2", AgvnRenpyWine.renderer(v74));
        assertEquals("no version: lib/windows-i686 is Ren'Py up to 7.3", "angle",
                AgvnRenpyWine.renderer(game("old", "lib/windows-i686/")));
        assertEquals("angle2", AgvnRenpyWine.renderer(game("new", "lib/py2-windows-x86_64/")));
    }

    @Test
    public void aRenpyGamesLogsAreItsOwn() throws Exception {
        File dir = game("logs");
        File exe = new File(dir, "MyGame.exe");
        // names as written, case and all: on Windows File.equals ignores case, so "Log.txt" equalled Ren'Py's "log.txt"
        List<String> renpy = names(dir, AgvnEngineLogs.candidates(exe, dir, "RENPY", tmp.getRoot()));
        assertTrue(renpy.toString(), renpy.contains("log.txt"));
        for (String other : new String[]{"BepInEx/LogOutput.log", "MelonLoader/Latest.log", "ue4ss/UE4SS.log", "Log.txt"})
            assertFalse(other + " in " + renpy, renpy.contains(other));
        List<String> unknown = names(dir, AgvnEngineLogs.candidates(exe, dir, "", tmp.getRoot()));
        assertTrue(unknown.contains("BepInEx/LogOutput.log"));
        assertTrue(unknown.contains("ue4ss/UE4SS.log"));
        assertFalse(names(dir, AgvnEngineLogs.candidates(exe, dir, "UNITY", tmp.getRoot())).contains("ue4ss/UE4SS.log"));
    }

    /** {@code files} as paths under {@code dir} with "/", spelled as given. */
    private static List<String> names(File dir, List<File> files) {
        List<String> out = new java.util.ArrayList<>();
        String root = dir.getPath() + File.separator;
        for (File f : files) {
            String path = f.getPath();
            if (path.startsWith(root)) out.add(path.substring(root.length()).replace(File.separatorChar, '/'));
        }
        return out;
    }
}
