/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

/** "Trỏ lại thư mục": the game is found where the player says, and only its folder changes in its card. */
public class AgvnMovedGameTest {
    private static final String VX = "RPGMAKER";
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    private File game(String folder, String... files) throws Exception {
        File dir = new File(tmp.getRoot(), folder);
        for (String file : files) {
            int colon = file.indexOf(':');
            File f = new File(dir, file.substring(0, colon));
            f.getParentFile().mkdirs();
            Files.write(f.toPath(), new byte[Integer.parseInt(file.substring(colon + 1))]);
        }
        return dir;
    }

    private static AgvnMovedGame.Place find(File picked, String was) {
        return AgvnMovedGame.find(picked, "Game.exe", VX, was, false);
    }

    @Test
    public void amongTheGamesOfAFolderTheRightOneIsFound() throws Exception {
        String was = AgvnGameMark.of(game("Old", "Game.exe:100", "Game.rgss3a:900"), "Game.exe");
        File games = new File(tmp.getRoot(), "Games");
        game("Games/A", "Game.exe:100", "Game.rgss3a:500");
        File rina = game("Games/RPG/Rina Viet", "Game.exe:100", "Game.rgss3a:900");
        AgvnMovedGame.Place place = find(games, was);
        assertEquals("the folder above was opened", rina, place.dir);
        assertTrue(place.sure);
        assertEquals("its own folder", rina, find(rina, was).dir);
        assertEquals("its program was tapped", rina, find(new File(rina, "Game.exe"), was).dir);
        assertEquals("another file of it", rina, find(new File(rina, "Game.rgss3a"), was).dir);
    }

    @Test
    public void anotherGameIsAskedAboutOrRefused() throws Exception {
        String was = AgvnGameMark.of(game("Old", "Game.exe:100", "Game.rgss3a:900"), "Game.exe");
        File games = new File(tmp.getRoot(), "Games");
        File one = game("Games/A", "Game.exe:100", "Game.rgss3a:500");
        AgvnMovedGame.Place place = find(games, was);
        assertEquals("the only one there", one, place.dir);
        assertFalse(place.sure);
        File two = game("Games/B", "Game.exe:100", "Game.rgss3a:600");
        assertNull("which of the two?", find(games, was));
        assertEquals("the player opened it", two, find(two, was).dir);
        assertFalse(find(two, was).sure);
        assertNull("another program", find(game("Unity", "Game.exe:7", "Game_Data/globalgamemanagers:5"), was));
        assertNull("no such program", AgvnMovedGame.find(two, "Rina.exe", VX, "", false));
        assertNull(find(new File(game("Else", "Setup.exe:3"), "Setup.exe"), was));
    }

    @Test
    public void aGameWithoutAProgramIsFoundByItsEngine() throws Exception {
        File old = game("Old", "RPG_RT.ldb:300", "RPG_RT.lmt:9"), games = new File(tmp.getRoot(), "Games");
        File now = game("Games/Yume", "RPG_RT.ldb:300", "RPG_RT.lmt:9");
        game("Games/Mv", "www/index.html:5", "www/js/rpg_core.js:5", "www/data/System.json:300");
        AgvnMovedGame.Place place = AgvnMovedGame.find(games, "RPG_RT.exe", VX, AgvnGameMark.of(old, "RPG_RT.exe"), true);
        assertEquals("not the folder above, whose largest file of data is the same one", now, place.dir);
        assertTrue(place.sure);
        assertNull("on Windows it needs its program", AgvnMovedGame.find(games, "RPG_RT.exe", VX, "", false));
    }

    @Test
    public void anUnrealGameKeepsTheWayToItsProgram() throws Exception {
        String exe = "Clean/Binaries/Win64/Clean-Win64-Shipping.exe";
        File now = game("Games/Clean 2", "Clean.exe:2", "Engine/x:1", exe + ":900");
        for (File picked : Arrays.asList(now, new File(now, exe), new File(now, "Clean.exe"), now.getParentFile()))
            assertEquals(picked.getPath(), now, AgvnMovedGame.find(picked, exe, "UNREAL", "", false).dir);
    }

    @Test
    public void thePickerOpensNearTheOldFolder() throws Exception {
        File volume = tmp.newFolder("0"), games = new File(volume, "AGVN/Games");
        assertTrue(games.mkdirs());
        assertEquals(new File(games.getCanonicalPath()), AgvnMovedGame.near(new File(games, "Rina/Rina"), Collections.singletonList(new File(volume.getCanonicalPath()))));
        assertNull("its memory card is out", AgvnMovedGame.near(new File(tmp.getRoot(), "1A2B-3C4D/Games/Rina"), Collections.singletonList(volume)));
        assertNull(AgvnMovedGame.near(null, Collections.singletonList(volume)));
    }

    private static final String FROM = "/storage/emulated/0/AGVN/Rina", TO = "/storage/1A2B-3C4D/Games/Rina Viet";
    private static final String CARD = "[Desktop Entry]\nName=Rina\nExec=env WINEPREFIX=\"/home/xuser-1/.wine\" wine \"" + FROM + "/Game.exe\"\n"
            + "Type=Application\nIcon=Rina\n\n[Extra Data]\nuuid=1-2\nagvnGameDir=" + FROM + "\nagvnHtmlIndex=" + FROM + "/www/index.html\n"
            + "agvnProfilePath=/storage/emulated/0/AGVN-Player/profiles/Rina/agvn-profile.json\nenvVars=A=" + FROM + "x\n"
            + "screenSize=1280x720\nagvnControlsKind=rpg\ncustomCoverArtPath=" + FROM + "2/cover.png\n";

    @Test
    public void onlyTheFolderChangesInTheCard() {
        String now = AgvnMovedCard.moved(CARD, FROM, TO, "Game.exe");
        assertEquals(CARD.replace(FROM + "/Game.exe", TO + "/Game.exe").replace("agvnGameDir=" + FROM, "agvnGameDir=" + TO)
                .replace(FROM + "/www", TO + "/www"), now);
        assertEquals("and back", CARD, AgvnMovedCard.moved(now, TO, FROM, "Game.exe"));
        assertEquals("the same place", CARD, AgvnMovedCard.moved(CARD, FROM, FROM, "Game.exe"));
    }

    /** A card the file manager made names a Windows path; an old one has its arguments behind the program. */
    @Test
    public void theProgramIsNamedByItsNewPath() {
        String entry = "[Desktop Entry]\nExec=env WINEPREFIX=\"/home/xuser-1/.wine\" wine ";
        String now = entry + "\"" + TO + "/bin/Game.exe\"";
        assertEquals(now, AgvnMovedCard.moved(entry + "D:\\\\Rina\\\\bin\\\\Game.exe", FROM, TO, "bin/Game.exe"));
        assertEquals(now + " -window", AgvnMovedCard.moved(entry + "\"" + FROM + "/bin/Game.exe\" -window", FROM, TO, "bin/Game.exe"));
        String said = AgvnMovedCard.moved(CARD, FROM, TO, "Game.exe");
        String path = said.substring(said.indexOf("wine \"") + 4, said.indexOf("\nType"));
        assertEquals("as the app reads it", TO + "/Game.exe", AgvnExeRedirect.toUnixPath(path, Collections.emptyMap()));
    }

    /** A page game's saves, and a Ren'Py 6 or 7 one's on "Chạy nhẹ", go by a name: renamed, the game had none of them. */
    @Test
    public void aRenamedGameKeepsTheNameOfItsSaves() throws Exception {
        File player = tmp.newFolder("AGVN-Player"), from = game("Rina", "www/index.html:5"), page = new File(from, "www/index.html");
        assertEquals("Rina", AgvnGameIds.choose(player, from));
        String host = AgvnHtmlGame.hostFor(player, page);
        File saves = AgvnRenpyGame.publicDir(player, from), to = new File(tmp.getRoot(), "Games/Rina Viet");
        assertTrue(to.getParentFile().mkdirs() && from.renameTo(to)); // with another file manager
        assertFalse("before", host.equals(AgvnHtmlGame.hostFor(player, new File(to, "www/index.html"))));
        assertTrue(AgvnMovedCard.named(player, page, from, to));
        assertEquals(host, AgvnHtmlGame.hostFor(player, new File(to, "www/index.html")));
        assertEquals(saves, AgvnRenpyGame.publicDir(player, to));
        File next = game("Rina", "index.html:5"); // another game, where it was
        assertFalse(AgvnGameIds.choose(player, next).equals("Rina"));
        File gone = new File(tmp.getRoot(), "Nowhere/Lan"); // nothing can be written: the player is told
        assertFalse(AgvnMovedCard.named(player, new File(to, "www/index.html"), to, gone));
    }

    @Test
    public void addingAMovedGameOffersItsOldCard() throws Exception {
        String twin = AgvnGamePlaceTest.read("AgvnImportTwin");
        int own = twin.indexOf("found = AgvnMovedGame.cardOf("), other = twin.indexOf("found = AgvnGameVersions.older(");
        assertTrue("the very game before another version of it", own > 0 && other > own);
        assertTrue(twin.contains("AgvnMovedGame.point(a, twin, c.gameDir, onImported)"));
    }

    @Test
    public void itsLightKeysGoWithIt() throws Exception { // AgvnNewVersionTest: what carry does
        assertTrue(AgvnGamePlaceTest.read("AgvnMovedCard").contains(".carry(from.getPath(), dir.getPath())"));
    }
}
