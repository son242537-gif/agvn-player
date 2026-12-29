/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.Collections;
import java.util.Map;

/**
 * A game in a folder named "Game " (Lifeguard Holic, 14/10/2026) starts through a link Windows can hold; an old game in
 * a folder its code page cannot write, through one of plain letters.
 */
public class AgvnPathLinkTest {
    /** What an old Japanese game reads its path in. */
    private static final Charset JAPANESE = AgvnAnsiPath.codePage(AgvnLocale.JAPANESE);

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void findsTheLastFolderWindowsCannotHold() {
        assertEquals("/storage/emulated/0/Game ".length(), AgvnPathLink.lastBadFolderEnd("/storage/emulated/0/Game /LG/a.exe", null));
        assertEquals("/s/Game /v1.".length(), AgvnPathLink.lastBadFolderEnd("/s/Game /v1./a.exe", null));
        assertEquals("the exe's own name does not count", -1, AgvnPathLink.lastBadFolderEnd("/s/Game/a .exe", null));
        assertEquals(-1, AgvnPathLink.lastBadFolderEnd("/s/./Game/../x/a.exe", null));
        assertEquals(-1, AgvnPathLink.lastBadFolderEnd("/storage/emulated/0/Download/AGVN/Game/a.exe", null));
        assertEquals("any other game reads these", -1, AgvnPathLink.lastBadFolderEnd("/s/Trò chơi/游戏/a.exe", null));
    }

    @Test
    public void findsTheLastFolderAnOldGameCannotRead() {
        assertEquals("/s/Trò chơi".length(), AgvnPathLink.lastBadFolderEnd("/s/Trò chơi/ゲーム/a.exe", JAPANESE));
        assertEquals("/s/Trò chơi/游戏".length(), AgvnPathLink.lastBadFolderEnd("/s/Trò chơi/游戏/bin/a.exe", JAPANESE));
        assertEquals("/s/Trò chơi/Game ".length(), AgvnPathLink.lastBadFolderEnd("/s/Trò chơi/Game /a.exe", JAPANESE));
        assertEquals("written the same in Japanese", -1, AgvnPathLink.lastBadFolderEnd("/s/遊戯/ゲーム/a.exe", JAPANESE));
        assertEquals("the game finds its folder all the same", -1, AgvnPathLink.lastBadFolderEnd("/s/Game/Trò chơi.exe", JAPANESE));
    }

    @Test
    public void namesTheLinkWithoutTheSpace() {
        String name = AgvnPathLink.linkName(new File("/storage/emulated/0/Game "), null);
        assertTrue(name, name.matches("Game-[0-9a-f]{8}"));
        assertTrue(AgvnPathLink.linkName(new File("/s/ . "), null).startsWith("game-"));
        assertTrue("another folder of the same name gets its own link",
                !name.equals(AgvnPathLink.linkName(new File("/storage/emulated/0/Download/Game "), null)));
        assertEquals("the same link for an old game", name, AgvnPathLink.linkName(new File("/storage/emulated/0/Game "), JAPANESE));
    }

    @Test
    public void namesTheLinkOfAnOldGameInPlainLetters() {
        String viet = AgvnPathLink.linkName(new File("/s/Trò chơi"), JAPANESE);
        assertTrue(viet, viet.matches("Tr_ ch_i-[0-9a-f]{8}"));
        String chinese = AgvnPathLink.linkName(new File("/s/游戏"), JAPANESE), other = AgvnPathLink.linkName(new File("/s/汉化"), JAPANESE);
        assertTrue(chinese, chinese.matches("_-[0-9a-f]{8}"));
        assertTrue("two such folders do not share one", !chinese.equals(other));
        assertTrue("a link made before keeps its name", AgvnPathLink.linkName(new File("/s/Trò chơi "), null).startsWith("Trò chơi-"));
    }

    @Test
    public void startsTheGameThroughALinkToItsOwnFolder() throws Exception {
        // Windows, where the release is built, trims "Game " itself and links need rights: this runs on a phone-like disk
        assumeTrue(File.separatorChar == '/');
        File storage = tmp.newFolder("storage"), driveC = tmp.newFolder("drive_c");
        File game = new File(storage, "Game /LifeguardHolic-GAMEHUB-AGVN");
        assertTrue(new File(game, "Lifeguard Holic_Data/StreamingAssets/aa").mkdirs());
        Files.write(new File(game, "Lifeguard Holic_Data/StreamingAssets/aa/settings.json").toPath(), new byte[]{'{', '}'});
        Map<String, String> drives = Collections.singletonMap("F", storage.getPath());

        String launch = "F:\\Game \\LifeguardHolic-GAMEHUB-AGVN\\Lifeguard Holic.exe -screen-fullscreen 1";
        String to = AgvnPathLink.apply(launch, drives, driveC, null);
        String name = AgvnPathLink.linkName(new File(storage, "Game "), null);
        assertEquals("\"C:\\agvn-links\\" + name + "\\LifeguardHolic-GAMEHUB-AGVN\\Lifeguard Holic.exe\" -screen-fullscreen 1", to);
        File through = new File(driveC, "agvn-links/" + name + "/LifeguardHolic-GAMEHUB-AGVN/Lifeguard Holic_Data/StreamingAssets/aa/settings.json");
        assertTrue("the game's own file, through the link", through.isFile());
        assertTrue(AgvnPathLink.takeNote().contains("\"Game \""));

        assertEquals("the link already there is used again", to, AgvnPathLink.apply(launch, drives, driveC, null));
        String unix = "\"" + game.getPath() + "/Lifeguard Holic.exe\"";
        assertEquals("a launch written as a phone path", to.replace(" -screen-fullscreen 1", ""),
                AgvnPathLink.apply(unix, drives, driveC, null));
    }

    @Test
    public void startsAnOldGameByAPlainName() throws Exception {
        assumeTrue(File.separatorChar == '/'); // links, as above
        File storage = tmp.newFolder("storage"), driveC = tmp.newFolder("drive_c");
        for (String folder : new String[]{"Trò chơi", "游戏"}) {
            File game = new File(storage, folder + "/ゲーム");
            assertTrue(game.mkdirs());
            Files.write(new File(game, "data.xp3").toPath(), new byte[]{'X'});
            String to = AgvnPathLink.apply("\"" + game.getPath() + "/game.exe\" -a", Collections.emptyMap(), driveC, JAPANESE);
            String name = AgvnPathLink.linkName(new File(storage, folder), JAPANESE);
            assertEquals("\"C:\\agvn-links\\" + name + "\\ゲーム\\game.exe\" -a", to);
            assertTrue("the game's own file", new File(driveC, "agvn-links/" + name + "/ゲーム/data.xp3").isFile());
            String told = AgvnPathLink.takeNote();
            assertTrue(told, told.contains("\"" + folder + "\" có chữ ngoài bảng mã " + JAPANESE.name()));
        }
    }

    @Test
    public void otherGamesStartAsBefore() throws Exception {
        File driveC = tmp.newFolder("drive_c");
        Map<String, String> drives = Collections.singletonMap("D", tmp.newFolder("Download").getPath());
        String launch = "\"D:\\AGVN\\Game\\Game.exe\"";
        assertSame(launch, AgvnPathLink.apply(launch, drives, driveC, null));
        String unmapped = "E:\\Game \\a.exe";
        assertSame("a drive the app does not know", unmapped, AgvnPathLink.apply(unmapped, drives, driveC, null));
        String accents = "D:\\Trò chơi\\游戏\\Game.exe";
        assertSame("a game that reads any name", accents, AgvnPathLink.apply(accents, drives, driveC, null));
        String plain = "D:\\遊戯\\Game.exe";
        assertSame("an old game in a folder it can read", plain, AgvnPathLink.apply(plain, drives, driveC, JAPANESE));
        assertEquals(null, AgvnPathLink.takeNote());
    }
}
