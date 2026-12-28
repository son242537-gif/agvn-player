/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.GameSaveManager;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

/** Which folders of the Windows user folder are a game's, with those of other games beside them. */
public class AgvnSaveOwnersTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File profile;

    @Before
    public void aWindowsUserFolder() throws Exception {
        profile = tmp.newFolder("xuser");
    }

    private void folders(String... rels) {
        for (String rel : rels) assertTrue(new File(profile, rel).mkdirs());
    }

    private static AgvnSaveOwners.Game game(String title, String program) {
        return new AgvnSaveOwners.Game(title, new File(program), null, "");
    }

    /** A Unity game: its app.info names its folder in AppData/LocalLow. */
    private AgvnSaveOwners.Game unity(String title, String company, String product) throws Exception {
        File dir = tmp.newFolder(), data = new File(dir, "Run_Data");
        assertTrue(data.mkdir());
        Files.write(new File(data, "app.info").toPath(), (company + "\n" + product + "\n").getBytes(StandardCharsets.UTF_8));
        return new AgvnSaveOwners.Game(title, new File(dir, "Run.exe"), null, "UNITY");
    }

    private List<String> found(AgvnSaveOwners.Game game, AgvnSaveOwners.Game... others) {
        return GameSaveManager.discover(profile, new AgvnSaveOwners(game, Arrays.asList(others)));
    }

    private static List<String> list(String... rels) {
        return Arrays.asList(rels);
    }

    @Test
    public void aProgramNameThatManyGamesHaveFindsNothing() {
        folders("Documents/My Games/Red Moon", "AppData/Local/Game", "AppData/Local/rmmz-game/User Data", "Saved Games/Red Moon",
                "AppData/Roaming/GameMaker Studio 2", "AppData/Local/nwjs", "AppData/Roaming/RenPy/RedMoon-1623456789",
                "AppData/Roaming/The Player", "Documents/My Games/Save", "AppData/LocalLow/Gameloft/Launcher");
        for (String program : list("Game.exe", "GAME.exe", "nw.exe", "player.exe", "Launcher.exe", "RPG_RT.exe", "renpy.exe"))
            assertEquals(program, list(), found(game("Thorn Sin", "/g/" + program)));
        assertEquals(list(), found(game("Game", "/g/Game.exe"))); // unpacked to a folder "Game"
    }

    @Test
    public void aGameFindsItsFolderByItsWholeName() {
        for (String folder : list("Documents/My Games/Thorn Sin", "Saved Games/ThornSin", "AppData/Local/thorn_sin",
                "AppData/Roaming/RenPy/ThornSin-1623456789", "AppData/LocalLow/Studio/Thorn Sin v0.7")) {
            folders(folder, "AppData/Local/Thorn", "AppData/Roaming/Sin", "Documents/Thorn Sins", "Documents/My Thorn Sin");
            assertEquals(folder, list(folder), found(game("Thorn Sin v0.7.6", "/g/Game.exe")));
            assertEquals(folder, list(folder), found(game("Tội Lỗi", "/g/ThornSin-Win64-Shipping.exe")));
            assertEquals(folder, list(folder), found(game("Tội Lỗi", "D:\\Games\\ThornSin.exe")));
            assertEquals(folder, list(folder), found(new AgvnSaveOwners.Game("Tội Lỗi", new File("/g/Game.exe"),
                    new File("/g/THORN-SIN-V0.7.6-VIET-HOA-CHEAT-AGVN-PLAYER"), "")));
            assertTrue(com.winlator.cmod.core.FileUtils.delete(profile) && profile.mkdir());
        }
        folders("Documents/Duong Ve Nha", "Documents/孕ませナンパ");
        assertEquals(list("Documents/Duong Ve Nha"), found(game("Đường Về Nhà (siêu nhẹ)", "/g/Game.exe")));
        assertEquals(list("Documents/孕ませナンパ"), found(game("Tan Gai", "/g/孕ませナンパ.exe")));
    }

    @Test
    public void gamesSideBySideKeepTheirOwn() {
        String[] titles = {"Summer", "Summer Days", "Summer 2", "Summertime Saga", "Midsummer"};
        for (String title : titles) folders("AppData/Roaming/RenPy/" + title.replace(" ", "") + "-1600000000");
        for (String title : titles) {
            List<AgvnSaveOwners.Game> others = new ArrayList<>();
            for (String other : titles) if (!other.equals(title)) others.add(game(other, "/g/" + other + "/Game.exe"));
            assertEquals(title, list("AppData/Roaming/RenPy/" + title.replace(" ", "") + "-1600000000"),
                    found(game(title, "/g/Game.exe"), others.toArray(new AgvnSaveOwners.Game[0])));
        }
    }

    @Test
    public void theGameOfThatNameHasTheBetterClaim() {
        folders("AppData/Local/ThornSin");
        AgvnSaveOwners.Game first = game("Thorn Sin", "/a/ThornSin.exe"), remake = game("Thorn Sin Remake", "/b/ThornSin.exe");
        assertEquals(list(), found(remake, first)); // its program has the name, the other game is called so
        assertEquals(list("AppData/Local/ThornSin"), found(first, remake));
        // a new version beside the old one goes on with its saves
        AgvnSaveOwners.Game newer = game("Thorn Sin v0.8", "/c/ThornSin.exe");
        assertEquals(list("AppData/Local/ThornSin"), found(newer, first));
        assertEquals(list("AppData/Local/ThornSin"), found(first, newer));
    }

    @Test
    public void theFolderOfAnEngineIsKnownExactly() throws Exception {
        folders("AppData/LocalLow/Studio/Thorn Sin", "AppData/LocalLow/Studio/Red Moon", "AppData/Local/Thorn Sin");
        AgvnSaveOwners.Game sin = unity("Tội Lỗi", "Studio", "Thorn Sin"), moon = unity("Trăng Đỏ", "studio", "Red Moon");
        assertEquals(list("AppData/LocalLow/Studio/Thorn Sin"), found(sin, moon));
        assertEquals(list("AppData/LocalLow/Studio/Red Moon"), found(moon, sin)); // Windows does not tell case apart
        // another game of that title: the folder is the Unity game's, whatever this one is called
        assertEquals(list("AppData/Local/Thorn Sin"), found(game("Thorn Sin", "/g/Game.exe"), sin));
        // and a game called as the maker is not given the maker's folder, with the saves of all its games
        assertEquals(list(), found(game("Studio", "/g/Game.exe"), sin, moon));
        assertEquals(list("AppData/LocalLow/Studio/Thorn Sin"), found(sin, unity("Tội Lỗi v2", "Studio", "Thorn Sin")));
    }

    @Test
    public void anEnginesFolderDeeperThanTheSearch() throws Exception {
        File dir = tmp.newFolder("Project9");
        AgvnSaveOwners.Game unreal = new AgvnSaveOwners.Game("Tội Lỗi", new File(dir, "Run.exe"), dir, "UNREAL");
        AgvnSaveOwners owners = new AgvnSaveOwners(unreal, Collections.emptyList());
        String place = "AppData/Local/Project9/Saved/SaveGames";
        assertEquals(list(), owners.withEngine(profile, new ArrayList<>())); // not played yet
        folders(place, "AppData/Local/Project9/Saved/Config");
        assertEquals(list(place), owners.withEngine(profile, new ArrayList<>()));
        assertEquals(list("AppData/Local/Project9"), found(unreal)); // all of it, by the name, as before
    }

    @Test
    public void foldersRememberedFromTheOldSearch() {
        AgvnSaveOwners owners = new AgvnSaveOwners(game("Thorn Sin", "/g/Game.exe"), Collections.singletonList(game("Red Moon", "/m/Game.exe")));
        // taken for "Game"
        assertEquals(list(), owners.keep(list("Documents/My Games", "AppData/Local/rmmz-game", "Saved Games/Red Moon")));
        assertEquals(list("Documents/ThornSin"), owners.keep(list("Documents/My Games", "Documents/ThornSin", "Documents/Thorn Sin Fan Disc")));
        assertEquals(list(), owners.keep(list("Documents/ThornSinCh1"))); // for lack of a better one: looked for again
        assertEquals(list(), owners.keep(list()));
    }

    @Test
    public void aFolderOnlyCalledMuchLikeTheGameWillDoWhileThereIsNoBetter() {
        AgvnSaveOwners.Game gta = game("GTA San Andreas", "/g/gta_sa.exe"), sky = game("The Elder Scrolls V Skyrim", "/s/TESV.exe"),
                payne = game("Max Payne 2", "/m/MaxPayne2.exe"), first = game("Max Payne", "/o/MaxPayne.exe");
        folders("Documents/GTA San Andreas User Files", "Documents/My Games/Skyrim", "Documents/Max Payne 2 Savegames", "Documents/My Games/Oblivion");
        assertEquals(list("Documents/GTA San Andreas User Files"), found(gta, sky, payne));
        assertEquals(list("Documents/My Games/Skyrim"), found(sky, gta, payne));
        assertEquals(list("Documents/Max Payne 2 Savegames"), found(payne, first));
        assertEquals(list(), found(first)); // the next game of a series, in the library or not
        // the game it is more like has it, two that are as much like it share it
        assertEquals(list(), found(game("GTA San", "/h/Game.exe"), gta));
        assertEquals(list(), found(sky, game("Tội Lỗi", "/l/Skyrim.exe")));
        assertEquals(list("Documents/GTA San Andreas User Files"), found(gta, game("GTA San Andreas v2", "/n/gta_sa.exe")));
        // and once the game has one of its name, that is it
        folders("Saved Games/GTA San Andreas");
        assertEquals(list("Saved Games/GTA San Andreas"), found(gta));
    }

    @Test
    public void filesOfOtherGames() throws Exception {
        File unreal = tmp.newFolder("Project9");
        AgvnSaveOwners owners = new AgvnSaveOwners(game("Thorn Sin", "/g/Game.exe"), Arrays.asList(game("Red Moon", "/m/Moon.exe"),
                game("Saved", "/s/Game.exe"), unity("Trăng", "Studio", "Blue Moon"), game("GTA San Andreas", "/a/gta_sa.exe"),
                game("Thorn", "/t/Game.exe"), new AgvnSaveOwners.Game("Nine", new File(unreal, "Run.exe"), unreal, "UNREAL")));
        for (String anothers : list("Documents/My Games/Red Moon/save/1.sav", "AppData/LocalLow/Studio/Blue Moon/s.dat",
                "AppData/LocalLow/studio/blue moon/deep/er/s.dat", "AppData/Local/Project9/Saved/SaveGames/1.sav",
                "AppData/Local/Moon/1.sav", "Documents/GTA San Andreas User Files/GTASAsf1.b", "Red Moon/1.sav", "Thorn/1.sav"))
            assertEquals(anothers, -1, owners.whose(anothers));
        for (String own : list("AppData/Local/ThornSin/Saved/1.sav", "Documents/Thorn Sins/1.sav", "ThornSin/deep/er/Red Moon/1.sav"))
            assertEquals(own, 1, owners.whose(own));
        for (String unknown : list("AppData/LocalLow/Studio/Green Moon/s.dat", // of that maker, but whose is not known
                "AppData/Roaming/Studio X/1.sav", "Saved Games/Studio X/1.sav", "Documents/Red Moon", "1.sav")) // two files
            assertEquals(unknown, 0, owners.whose(unknown));
    }

    @Test
    public void aLibraryEntryIsReadFromItsFile() throws Exception {
        File entry = tmp.newFile("Thorn Sin v0.7.desktop");
        Files.write(entry.toPath(), ("[Desktop Entry]\nName=x\nExec=env WINEPREFIX=\"/x/.wine\" wine \"/g/sin/Bao.exe\"\n\n[Extra Data]\n"
                + "agvnGameDir=/g/Red-Moon\n").getBytes(StandardCharsets.UTF_8));
        folders("AppData/Local/ThornSin", "AppData/Local/Red Moon", "AppData/Local/Bao", "AppData/Local/sin");
        assertEquals(new TreeSet<>(list("AppData/Local/ThornSin", "AppData/Local/Red Moon", "AppData/Local/Bao")),
                new TreeSet<>(found(AgvnSaveOwners.read(entry))));
        Files.write(entry.toPath(), new byte[0]); // cut short by a full phone
        assertEquals(list("AppData/Local/ThornSin"), found(AgvnSaveOwners.read(entry)));
    }
}
