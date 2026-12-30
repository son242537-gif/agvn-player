/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;

/** A game whose files did not all arrive is said so as it is added, and a whole one never is. */
public class AgvnGameMissingTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();
    private int made;

    /** A folder of {@code files}: "a/b" holds a letter, "a/b=0" nothing, "a/b=z" only zero bytes, "a/" is a folder. */
    private File game(String... files) throws IOException {
        File dir = tmp.newFolder("Game " + ++made);
        for (String name : files) put(dir, name);
        return dir;
    }

    private static void put(File dir, String name) throws IOException {
        File f = new File(dir, name.replaceFirst("=.$", ""));
        if (name.endsWith("/")) {
            assertTrue(f.mkdirs());
            return;
        }
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), name.endsWith("=0") ? new byte[0] : name.endsWith("=z") ? new byte[5000] : new byte[]{'x'});
    }

    private static String missing(File dir) throws Exception {
        return String.join(" ", AgvnGameMissing.find(AgvnGameImporter.load(dir), null));
    }

    private String missing(String... files) throws Exception {
        return missing(game(files));
    }

    @Test
    public void unity() throws Exception {
        assertEquals("", missing("An.exe", "UnityPlayer.dll", "An_Data/globalgamemanagers", "An_Data/level0", "An_Data/boot.config=0",
                "An_Data/sharedassets0.assets", "An_Data/sharedassets0.assets.resS=z", "An_Data/app.info=0"));
        assertEquals("one packed file", "", missing("An.exe", "UnityPlayer.dll", "An_Data/data.unity3d"));
        assertEquals("Unity 4", "", missing("An.exe", "UnityPlayer.dll", "An_Data/mainData", "An_Data/level0"));
        assertEquals("An_Data", missing("An.exe", "UnityPlayer.dll"));
        assertEquals("An_Data/globalgamemanagers An_Data/level0", missing("An.exe", "UnityPlayer.dll", "An_Data/app.info"));
        String[] broken = missing("An.exe", "UnityPlayer.dll", "An_Data/globalgamemanagers",
                "An_Data/level0", "An_Data/level1=0", "An_Data/sharedassets0.assets=z").split(" ");
        Arrays.sort(broken); // the files of a folder come in any order on Linux
        assertEquals("An_Data/level1 An_Data/sharedassets0.assets", String.join(" ", broken));
        assertEquals("GameAssembly.dll", missing("An.exe", "UnityPlayer.dll", "An_Data/globalgamemanagers", "An_Data/level0",
                "An_Data/il2cpp_data/Metadata/global-metadata.dat"));
        assertEquals("a DLL cut short, as a start checks it", "GameAssembly.dll", missing("An.exe", "UnityPlayer.dll", "GameAssembly.dll=0",
                "An_Data/globalgamemanagers", "An_Data/level0", "An_Data/il2cpp_data/x"));
    }

    @Test
    public void unreal() throws Exception {
        String exe = "Hoa/Binaries/Win64/Hoa-Win64-Shipping.exe";
        assertEquals("", missing("Hoa.exe", "Engine/x", exe, "Hoa/Content/Paks/a.pak", "Hoa/Content/Paks/a.utoc", "Hoa/Content/Paks/a.ucas=0"));
        assertEquals("files not packed", "", missing("Hoa.exe", exe, "Hoa/Content/Maps/a.umap"));
        assertEquals("Hoa/Content", missing("Hoa.exe", exe));
        assertEquals("Hoa/Content/Paks/a.pak Hoa/Content/Paks/a.ucas", missing(exe, "Hoa/Content/Paks/a.pak=0", "Hoa/Content/Paks/a.utoc"));
        assertEquals("Hoa/Content/Paks/a.utoc", missing(exe, "Hoa/Content/Paks/a.pak", "Hoa/Content/Paks/a.ucas"));
    }

    @Test
    public void rpgMaker() throws Exception {
        File ace = game("Game.exe", "Game.ini", "Data/Map001.rvdata2");
        Files.write(new File(ace, "Game.ini").toPath(), "[Game]\r\nLibrary=RGSS301.dll\r\nScripts=Data\\Scripts.rvdata2\r\n".getBytes("UTF-8"));
        assertEquals("Data/Scripts.rvdata2", missing(ace));
        put(ace, "Data/Scripts.rvdata2");
        assertEquals("", missing(ace));
        put(ace, "Game.rgss3a=0");
        assertEquals("Game.rgss3a", missing(ace));
        assertEquals("", missing("RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.lmt"));
        assertEquals("RPG_RT.lmt", missing("RPG_RT.exe", "RPG_RT.ldb"));
        assertEquals("a fan's own names for them", "", missing("RPG_RT.exe", "RPG_RT.ini", "RPG_RT.dat"));
        String[] mv = {"www/index.html", "www/js/rpg_core.js", "www/data/System.json"};
        assertEquals("a phone copy without an exe", "", missing(mv));
        assertEquals("www/data/System.json", missing(mv[0], mv[1], mv[2] + "=0"));
    }

    @Test
    public void novels() throws Exception {
        assertEquals("", missing("Hoa.exe", "renpy/x", "lib/windows-i686/x", "game/script.rpa"));
        assertEquals("game/script.rpa lib", missing("Hoa.exe", "renpy/x", "game/script.rpa=z"));
        assertEquals("game", missing("Hoa.exe", "renpy/x", "lib/windows-i686/x"));
        assertEquals("", missing("index.html", "tyrano/x", "data/scenario/first.ks"));
        assertEquals("data/scenario/first.ks", missing("index.html", "tyrano/x"));
        assertEquals("", missing("Siglus.exe", "SceneVN.pck", "Gameexe.dat"));
        assertEquals("Scene.pck", missing("Siglus.exe", "Gameexe.dat"));
        assertEquals("data.xp3", missing("Hoa.exe", "data.xp3=0", "patch.xp3"));
        assertEquals("arc.nsa", missing("Hoa.exe", "arc.nsa=0", "nscript.dat"));
    }

    @Test
    public void otherEngines() throws Exception {
        assertEquals("", missing("Game.exe", "Data.wolf"));
        assertEquals("", missing("Game.exe", "GuruGuruSMF4.dll", "Data/BasicData/Game.dat"));
        assertEquals("Data", missing("Game.exe", "GuruGuruSMF4.dll"));
        assertEquals("Data/BasicData.wolf", missing("Game.exe", "Data/BasicData.wolf=z"));
        assertEquals("data.win", missing("Hoa.exe", "data.win=0"));
        assertEquals("Hoa.pck", missing("Hoa.exe", "Hoa.pck=0"));
        assertEquals("runtime.rts", missing("game.exe", "data.dts", "runtime.rts=0"));
        assertEquals("nothing is known of it", "", missing("Hoa.exe", "x.dll", "save=0", "data.bin=z"));
        assertEquals("but an exe with nothing in it runs nowhere", "Hoa.exe", missing("Hoa.exe=0", "x.dll"));
    }

    @Test
    public void anotherProgramBesideTheGameNeedsNoneOfIt() throws Exception {
        File dir = game("Game.exe", "Tool.exe", "Data.wolf=0");
        AgvnGameImporter.Candidate tool = AgvnGameImporter.load(dir, AgvnProfileCatalog.EMPTY, "Tool.exe");
        assertTrue(tool.profile.beside);
        assertTrue(AgvnGameMissing.find(tool, null).isEmpty());
        assertEquals("Data.wolf", missing(dir));
    }

    @Test
    public void theHintBlocksNothing() throws Exception {
        String dialog = AgvnGamePlaceTest.read("AgvnImportDialog");
        int preview = dialog.indexOf("int turn = ++asked;"), away = dialog.indexOf("IO.execute(", preview);
        assertTrue("the game's files are not read on the main thread", preview > 0 && away > preview && away < dialog.indexOf("AgvnGameImporter.load("));
        assertTrue("after the box is open", dialog.indexOf("AgvnGameMissing.tell(") > dialog.indexOf(".show();\n        AgvnImportDetails"));
        assertTrue(AgvnGamePlaceTest.read("AgvnGameMissing").contains("AgvnImportDialog.add(shown, "));
    }
}
