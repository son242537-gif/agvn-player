/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.agvn.GameExeResolver.Engine;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** The engines of Japanese visual novels, told by their archives, and the Japanese locale by the exe's own language. */
public class AgvnNovelEngineTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private int games;

    private File game(String file, String data) throws Exception {
        File dir = new File(tmp.getRoot(), "g" + games++);
        write(dir, "Game.exe", "MZ");
        write(dir, file, data);
        return dir;
    }

    private static File write(File dir, String name, String data) throws Exception {
        return write(dir, name, data.getBytes(StandardCharsets.ISO_8859_1));
    }

    private static File write(File dir, String name, byte[] data) throws Exception {
        File f = new File(dir, name);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), data);
        return f;
    }

    private void known(Engine engine, String file, String data) throws Exception {
        File dir = game(file, data);
        assertEquals(file, engine, AgvnNovelEngine.of(dir));
        assertTrue("found without a DLL beside its exe", AgvnGameScanner.isGameDir(dir));
        assertEquals("a game the library has is not another's now", Engine.UNKNOWN, GameExeResolver.detectEngine(dir));
        write(dir, file, "of something else, with the same name");
        assertEquals(file + " by its name alone", Engine.UNKNOWN, AgvnNovelEngine.of(dir));
    }

    @Test
    public void eachByWhatItsArchivesStartWith() throws Exception {
        known(Engine.BGI, "data01000.arc", "PackFile    \1\0\0\0");
        known(Engine.BGI, "sysprg.arc", "BURIKO ARC20\1\0\0\0");
        known(Engine.MAJIRO, "data.arc", "MajiroArcV3.000\0");
        known(Engine.CATSYSTEM2, "scene.int", "KIF\0\1\0\0\0");
        known(Engine.YURIS, "data.ypf", "YPF\0\u00f4\1\0\0");
        known(Engine.YURIS, "pac/bn.ypf", "YPF\0\u00f4\1\0\0");
        known(Engine.ARTEMIS, "root.pfs", "pf8\1\0\0\0");
        known(Engine.ALICESOFT, "GameData.afa", "AFAH\u001c\0\0\0AlicArch");
        known(Engine.ALICESOFT, "GameGA.ald", "the files......." + "NL\1\0" + "\u0010\0\0\0" + "\1\1\0\0\0\0\0\0");
        known(Engine.LIVEMAKER, "game.ext", "vf\u0066\0\0\0\1\0\0\0");
        known(Engine.LIVEMAKER, "game.dat", "vf\u0065\0\0\0\1\0\0\0");
        known(Engine.LIVEMAKER, "Story.exe", "MZ..vf\u0066\0\0\0files\4\0\0\0lv");
    }

    @Test
    public void thoseWithFilesOfTheirOwnName() throws Exception {
        assertEquals(Engine.ALICESOFT, AgvnNovelEngine.of(game("System40.ini", "")));
        assertEquals(Engine.ALICESOFT, AgvnNovelEngine.of(game("AliceStart.ini", "")));
        File real = game("Gameexe.ini", "");
        assertEquals("a file many have", Engine.UNKNOWN, AgvnNovelEngine.of(real));
        write(real, "Seen.txt", "");
        assertEquals(Engine.REALLIVE, AgvnNovelEngine.of(real));
        File below = game("REALLIVEDATA/Gameexe.ini", "");
        write(below, "REALLIVEDATA/SEEN.TXT", "");
        assertEquals(Engine.REALLIVE, AgvnNovelEngine.of(below));
    }

    @Test
    public void whatIsKnownAlreadyStays() throws Exception {
        File kirikiri = game("data.xp3", "");
        write(kirikiri, "old.arc", "PackFile    ");
        assertEquals(Engine.KIRIKIRI, AgvnNovelEngine.of(kirikiri));
        File electron = game("resources/app.asar", "");
        write(electron, "scene.int", "KIF\0");
        assertEquals(Engine.UNKNOWN, AgvnNovelEngine.of(electron));
        assertEquals("no folder", Engine.UNKNOWN, AgvnNovelEngine.of(new File(tmp.getRoot(), "gone")));
        File broken = game("a.int", "KI");
        write(broken, "b.ald", "short");
        write(broken, "c.exe", "\u00ff\u00ff\u00ff\u00fflv");
        assertEquals(Engine.UNKNOWN, AgvnNovelEngine.of(broken));
    }

    @Test
    public void oneGameWithTheKeysOfAVisualNovel() throws Exception {
        File dir = game("data01000.arc", "PackFile    ");
        write(dir, "Reader.exe", "MZ");
        assertEquals("its tools are no games", 1, GameExeResolver.gameExes(dir, AgvnNovelEngine.of(dir)).size());
        assertTrue(AgvnExeChoice.oneGame(dir, false));
        for (Engine e : Engine.values()) if (AgvnNovelEngine.is(e)) {
            assertEquals(AgvnLayouts.VN, AgvnLayouts.kindFor(e));
            assertTrue(AgvnNovelEngine.is(e.name()));
        }
        assertFalse(AgvnNovelEngine.is(Engine.UNKNOWN) || AgvnNovelEngine.is("") || AgvnNovelEngine.is("UNITY"));
        assertNull("known games are not looked at again", AgvnEngineRecheck.engineNow("UNKNOWN", dir));
    }

    @Test
    public void savesOnceTheirFolderIsThere() throws Exception {
        File dir = game("data01000.arc", "PackFile    ");
        assertTrue(AgvnSaveLocations.inGameFolder(dir, "BGI").isEmpty());
        write(dir, "SaveData/save001.dat", "x");
        assertEquals("game/SaveData", AgvnSaveLocations.inGameFolder(dir, "BGI").get(0).zipPath);
        assertTrue("not of an engine nobody knows", AgvnSaveLocations.inGameFolder(dir, "UNKNOWN").isEmpty());
        File next = game("data01000.arc", "PackFile    ");
        List<AgvnSaveLocations.Location> old = new ArrayList<>(), now = new ArrayList<>();
        AgvnNovelEngine.addSaves(old, next, now, dir);
        assertTrue("the old one has none", old.isEmpty() && now.isEmpty());
        AgvnNovelEngine.addSaves(old, dir, now, next);
        assertEquals("a new version before its first save", 1, AgvnGameVersions.copyFolderSaves(old, now));
        assertTrue(new File(next, "SaveData/save001.dat").isFile());
    }

    @Test
    public void aNewVersionWithAFolderForSavesOfItsOwn() throws Exception {
        File dir = game("data.bin", ""); // of no known engine, or added before the app knew it
        write(dir, "savedata/save001.dat", "x");
        File empty = game("data.bin", ""), own = game("data.bin", ""), other = game("data.bin", "");
        assertTrue(new File(empty, "savedata").mkdirs());
        write(own, "savedata/save001.dat", "its own");
        write(other, "save/readme.txt", "x");
        assertEquals("put in the empty one", AgvnGameVersions.Saves.COPIED, versions(dir, empty));
        assertTrue(new File(empty, "savedata/save001.dat").isFile());
        assertEquals("the player is told", AgvnGameVersions.Saves.LEFT, versions(dir, own));
        assertEquals(7, new File(own, "savedata/save001.dat").length());
        assertEquals("the player is told", AgvnGameVersions.Saves.LEFT, versions(dir, other));
        assertFalse(new File(other, "savedata").exists());
    }

    private static AgvnGameVersions.Saves versions(File from, File to) throws Exception {
        List<AgvnSaveLocations.Location> old = new ArrayList<>(), now = new ArrayList<>();
        AgvnNovelEngine.addSaves(old, from, now, to);
        return AgvnGameVersions.saves(old, now, AgvnGameVersions.copyFolderSaves(old, now));
    }

    /** A 32-bit exe with one resource of {@code type} for each of {@code languages}. */
    private File exe(String name, int type, int... languages) throws Exception {
        int pe = 0x80, table = pe + 24 + 0xe0, raw = 0x200;
        ByteBuffer b = ByteBuffer.allocate(0x600).order(ByteOrder.LITTLE_ENDIAN);
        b.put(0, (byte) 'M').put(1, (byte) 'Z').putInt(0x3c, pe).put(pe, (byte) 'P').put(pe + 1, (byte) 'E');
        b.putShort(pe + 4, (short) 0x14c).putShort(pe + 6, (short) 1).putShort(pe + 20, (short) 0xe0).putShort(pe + 24, (short) 0x10b);
        b.putInt(pe + 24 + 96 + 16, 0x1000);
        b.putInt(table + 8, 0x400).putInt(table + 12, 0x1000).putInt(table + 16, 0x400).putInt(table + 20, raw);
        b.putShort(raw + 14, (short) 1).putInt(raw + 16, type).putInt(raw + 20, 0x80000020); // type > name > languages
        b.putShort(raw + 0x20 + 14, (short) 1).putInt(raw + 0x20 + 16, 1).putInt(raw + 0x20 + 20, 0x80000040);
        b.putShort(raw + 0x40 + 14, (short) languages.length);
        for (int i = 0; i < languages.length; i++) b.putInt(raw + 0x50 + i * 8, languages[i]);
        return write(tmp.getRoot(), name, b.array());
    }

    @Test
    public void theLanguageOfTheExe() throws Exception {
        assertEquals("ja", AgvnExeLanguage.of(exe("ja.exe", 16, 0x411)));
        assertEquals("English parts are in many", "ja", AgvnExeLanguage.of(exe("en-ja.exe", 5, 0x409, 0x411, 0)));
        assertEquals("", AgvnExeLanguage.of(exe("en.exe", 16, 0x409)));
        assertEquals("translated", "zh", AgvnExeLanguage.of(exe("zh.exe", 6, 0x411, 0x804)));
        assertEquals("ko", AgvnExeLanguage.of(exe("ko.exe", 6, 0x412)));
        assertEquals("a runtime in every language", "", AgvnExeLanguage.of(exe("all.exe", 6, 0x411, 0x412, 0x804, 0x407)));
        assertEquals("an icon's is its tool's", "", AgvnExeLanguage.of(exe("icon.exe", 3, 0x411)));
        assertEquals("", AgvnExeLanguage.of(write(tmp.getRoot(), "no.exe", "MZ")));
        assertEquals("", AgvnExeLanguage.of(new File(tmp.getRoot(), "gone.exe")));
    }

    @Test
    public void theLocaleOnlyWhenItIsCertain() {
        assertEquals(AgvnLocale.JAPANESE, locale(Engine.BGI, ""));
        assertEquals(AgvnLocale.JAPANESE, locale(Engine.LIVEMAKER, "ja"));
        assertNull("a Chinese copy", locale(Engine.CATSYSTEM2, "zh"));
        assertEquals(AgvnLocale.JAPANESE, locale(Engine.UNKNOWN, "ja"));
        assertNull(locale(Engine.UNKNOWN, ""));
        assertNull("RPG Maker's own exe is Japanese in every game", locale(Engine.RPGMAKER, "ja"));
        assertNull(locale(Engine.UNITY, "ja"));
        AgvnProfile own = AgvnProfile.defaultFor("Game");
        own.locale = "";
        assertNull("the profile's word is the last", AgvnLocale.forGame(own, Engine.BGI, "Game", "Game.exe", "ja"));
    }

    private static String locale(Engine engine, String language) {
        return AgvnLocale.forGame(null, engine, "Game", "Game.exe", language);
    }
}
