/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.cmod.core.GameSaveManager;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** "Khôi phục", its way back, and "Nhập save" with the zips the app writes. */
public class AgvnSavePutBackTest {
    private static final String RENPY = "AppData/Roaming/RenPy/Vn-1";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File game, profile, saves;

    @Before
    public void aGameAndItsWindowsUserFolder() throws Exception {
        game = tmp.newFolder("vn");
        profile = tmp.newFolder("xuser");
        saves = tmp.newFolder("Saves");
    }

    private static File write(File f, String text) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private File user(String rel) {
        return new File(profile, rel);
    }

    /** A Ren'Py game on Wine: saves in its folder and in the Windows user folder. */
    private List<AgvnSaveLocations.Location> renpy() {
        List<AgvnSaveLocations.Location> places = new ArrayList<>(AgvnSaveLocations.inGameFolder(game, "RENPY"));
        places.add(new AgvnSaveLocations.Location(user(RENPY), "profile/" + RENPY, null));
        return places;
    }

    private AgvnSavePutBack game(List<AgvnSaveLocations.Location> places) {
        return new AgvnSavePutBack("Vn", places, alone("Vn"), profile, new File(tmp.getRoot(), "user.reg"), null);
    }

    /** A library with that game only. */
    private static AgvnSaveOwners alone(String title) {
        return new AgvnSaveOwners(new AgvnSaveOwners.Game(title, new File("Game.exe"), null, ""), Collections.emptyList());
    }

    private File backup(String name, String... roots) throws Exception {
        File zip = new File(saves, name);
        GameSaveManager.writeZip(profile, roots.length > 0 ? Arrays.asList(roots) : null, zip);
        return zip;
    }

    private static File zip(File zip, String... entries) throws Exception {
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip))) {
            for (String name : entries) {
                out.putNextEntry(new ZipEntry(name));
                out.write(name.getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        return zip;
    }

    @Test
    public void aRestoreCanBeUndone() throws Exception {
        write(user(RENPY + "/1-1-LT1.save"), "old");
        write(user(RENPY + "/persistent"), "p");
        File backup = backup("Vn_1700000000000.zip", RENPY);
        write(user(RENPY + "/1-1-LT1.save"), "played on");
        write(user(RENPY + "/1-2-LT1.save"), "a slot of its own");
        write(new File(game, "game/saves/1-1-LT1.save"), "played on");

        File kept = new File(saves, "Vn_truoc-khi-khoi-phuc_20261229-010203.zip");
        assertEquals(2, game(renpy()).restore(AgvnSaveBackups.latest(saves), kept));
        assertEquals("old", read(user(RENPY + "/1-1-LT1.save")));
        // the engine opens the newer of its two folders, and "Continue" the newest slot: the one put back
        assertTrue(user(RENPY + "/1-1-LT1.save").lastModified() >= new File(game, "game/saves/1-1-LT1.save").lastModified());
        assertTrue(user(RENPY + "/1-1-LT1.save").lastModified() >= user(RENPY + "/1-2-LT1.save").lastModified());
        assertEquals(backup, AgvnSaveBackups.latest(saves)); // "Khôi phục" does not offer what it replaced itself

        File again = new File(saves, "Vn_truoc-khi-khoi-phuc_20261229-010304.zip");
        assertEquals(kept, AgvnSaveBackups.latestKept(saves));
        assertEquals(4, game(renpy()).restore(kept, again));
        assertEquals("played on", read(user(RENPY + "/1-1-LT1.save")));
        assertEquals("a slot of its own", read(user(RENPY + "/1-2-LT1.save")));
        assertEquals("p", read(user(RENPY + "/persistent")));
        assertTrue(again.isFile()); // and that can be undone too
    }

    @Test
    public void anExportIsRestoredWhereItsFilesBelong() throws Exception {
        write(new File(game, "www/save/file1.rpgsave"), "slot 1");
        List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(game, "RPGMAKER_MV");
        File export = new File(saves, "Rpg_save_20261229-010203.zip");
        assertEquals(1, AgvnSaveTransfer.export(places, Collections.emptyList(), "Rpg", export));
        write(new File(game, "www/save/file1.rpgsave"), "changed");

        assertEquals(export, AgvnSaveBackups.latest(saves));
        assertEquals(1, game(places).restore(export, new File(saves, "kept.zip")));
        assertEquals("slot 1", read(new File(game, "www/save/file1.rpgsave")));
        assertEquals(0, profile.list().length); // it made a "game" folder here and said "restored"
    }

    @Test
    public void aBackupIsImportedWhereItsFilesBelong() throws Exception {
        write(user(RENPY + "/1-1-LT1.save"), "slot 1");
        AgvnSaveTransfer.Source backup = AgvnSaveTransfer.file(backup("Vn_1700000000000 (1).zip", RENPY));
        assertTrue(user(RENPY + "/1-1-LT1.save").delete());
        AgvnSavePutBack known = game(renpy());
        assertEquals(1, known.run(Collections.singletonList(backup), new File(saves, "kept.zip")));
        assertFalse(known.plain);
        assertEquals("slot 1", read(user(RENPY + "/1-1-LT1.save")));
        assertFalse(new File(game, "game").exists()); // unpacked as a plain zip it went to the first place
        assertFalse(new File(saves, "kept.zip").exists()); // there was nothing to keep

        // on a new phone the game has not saved yet, and its place is not known
        assertTrue(user(RENPY + "/1-1-LT1.save").delete());
        assertEquals(1, game(Collections.emptyList()).run(Collections.singletonList(backup), new File(saves, "kept.zip")));
        assertEquals("slot 1", read(user(RENPY + "/1-1-LT1.save")));
    }

    @Test
    public void anExportOfAnotherGameIsNotTakenForThisOnes() throws Exception {
        write(user("AppData/LocalLow/Studio/Other/save.dat"), "the other game's");
        File export = new File(saves, "Other_save_20261229-010203.zip");
        List<AgvnSaveLocations.Location> others = Collections.singletonList(new AgvnSaveLocations.Location(
                user("AppData/LocalLow/Studio/Other"), "profile/AppData/LocalLow/Studio/Other", null));
        AgvnSaveTransfer.export(others, Collections.emptyList(), "Other", export);
        write(user("AppData/LocalLow/Studio/Other/save.dat"), "played on");
        List<AgvnSaveTransfer.Source> picked = Collections.singletonList(AgvnSaveTransfer.file(export));
        assertEquals(0, game(renpy()).run(picked, new File(saves, "kept.zip")));
        assertEquals("played on", read(user("AppData/LocalLow/Studio/Other/save.dat")));
        // the same game on a new phone, where its place is not known before it saves
        AgvnSavePutBack other = new AgvnSavePutBack("Other v1.2", Collections.emptyList(), alone("Other v1.2"), profile, null, null);
        assertEquals(1, other.run(picked, new File(saves, "kept.zip")));
        assertEquals("the other game's", read(user("AppData/LocalLow/Studio/Other/save.dat")));
    }

    @Test
    public void filesOutsideTheKnownPlacesAreKeptToo() throws Exception {
        // no folder found by the game's name: "Sao lưu" took the whole Windows user folder
        write(user("Documents/Studio/slot.sav"), "old");
        write(user("AppData/Local/Other/a.sav"), "same");
        write(user("Desktop/Vn.lnk"), "link");
        File backup = backup("auto-latest.zip");
        write(user("Documents/Studio/slot.sav"), "played on");
        assertTrue(user("AppData/Local/Other/a.sav").delete());
        File kept = new File(saves, "kept.zip");
        assertEquals(2, game(Collections.emptyList()).restore(backup, kept));
        assertEquals("old", read(user("Documents/Studio/slot.sav")));
        assertEquals(Arrays.asList(AgvnSaveTransfer.MARKER, "profile/Documents/Studio/slot.sav"),
                AgvnSaveTransfer.names(AgvnSaveTransfer.file(kept)));
        assertEquals(1, game(Collections.emptyList()).restore(kept, new File(saves, "again.zip")));
        assertEquals("played on", read(user("Documents/Studio/slot.sav")));
    }

    @Test
    public void theOtherGamesInABackupOfTheWholeFolderAreLeftAlone() throws Exception {
        write(user("AppData/Local/Vn/1.sav"), "old");
        write(user("Documents/My Games/Red Moon/1.sav"), "old, of the other game");
        write(user("Documents/Studio/1.sav"), "old, whose is not known");
        File backup = backup("Vn_1700000000000.zip");
        for (String save : Arrays.asList("AppData/Local/Vn/1.sav", "Documents/My Games/Red Moon/1.sav", "Documents/Studio/1.sav"))
            write(user(save), "played on");
        AgvnSaveOwners owners = new AgvnSaveOwners(new AgvnSaveOwners.Game("Vn", new File("Game.exe"), null, ""),
                Collections.singletonList(new AgvnSaveOwners.Game("Red Moon", new File("Game.exe"), null, "")));
        AgvnSavePutBack game = new AgvnSavePutBack("Vn", Collections.emptyList(), owners, profile, null, null);
        assertEquals(2, game.restore(backup, new File(saves, "kept.zip")));
        assertEquals("old", read(user("AppData/Local/Vn/1.sav")));
        assertEquals("old, whose is not known", read(user("Documents/Studio/1.sav")));
        assertEquals("played on", read(user("Documents/My Games/Red Moon/1.sav"))); // it went back to the old one
    }

    @Test
    public void aRestoreThatFailsLeavesTheSavesAsTheyWere() throws Exception {
        write(user(RENPY + "/1-1-LT1.save"), "old, and long enough to be cut short in the zip");
        write(user(RENPY + "/1-2-LT1.save"), "the second one, which the zip has no longer in full");
        File backup = backup("auto-latest.zip", RENPY), cut = new File(saves, "Vn_1700000000000.zip");
        byte[] whole = Files.readAllBytes(backup.toPath());
        Files.write(cut.toPath(), Arrays.copyOf(whole, whole.length / 2));
        write(user(RENPY + "/1-1-LT1.save"), "mine");
        write(user(RENPY + "/1-2-LT1.save"), "mine too");
        try {
            game(renpy()).restore(cut, new File(saves, "kept.zip"));
            fail("the zip is broken");
        } catch (IOException expected) {
            // said, not swallowed
        }
        try { // no room for the copy of the saves there are: they are not replaced either
            game(renpy()).restore(backup, new File(saves, "no/such/folder/kept.zip"));
            fail("the saves cannot be kept");
        } catch (IOException expected) {
            // said, not swallowed
        }
        assertEquals("mine", read(user(RENPY + "/1-1-LT1.save")));
        assertEquals("mine too", read(user(RENPY + "/1-2-LT1.save")));
        assertEquals(2, user(RENPY).list().length);
        assertFalse(new File(saves, "kept.zip").exists());
    }

    @Test
    public void onlyZipsOfTheAppAreOffered() throws Exception {
        assertNull(AgvnSaveBackups.latest(saves));
        String[] names = {"auto-latest.zip", "Vn_1700000000000.zip", "Vn_save_20261229-010203.zip",
                "Vn_truoc-khi-nhap_20261229-010204.zip", "saves from my pc.zip", "Vn_1700000000001.zip.tmp"};
        for (int i = 0; i < names.length; i++)
            assertTrue(write(new File(saves, names[i]), "").setLastModified(1_700_000_000_000L + i * 60_000));
        assertEquals(names[2], AgvnSaveBackups.latest(saves).getName());
        assertEquals(names[3], AgvnSaveBackups.latestKept(saves).getName());
        assertTrue(new File(saves, names[2]).delete());
        assertEquals(names[1], AgvnSaveBackups.latest(saves).getName());
        // a file that only has the name of one is left alone, not unpacked as a plain zip
        File fake = zip(new File(saves, "Vn_1700000000002.zip"), "saves/1-1-LT1.save");
        assertEquals(0, game(renpy()).restore(fake, new File(saves, "kept.zip")));
        assertFalse(new File(game, "game").exists());
    }

    @Test
    public void onlyFoldersOfSavesAreWritten() throws Exception {
        write(user("AppData/Roaming/FLT/account"), "mine");
        File backup = zip(new File(saves, "Vn_1700000000000.zip"), "Documents/Studio/slot.sav", "../evil.sav",
                "AppData/Roaming/../../../evil.sav", "Desktop/Vn.lnk", "Music/a.mp3", "AppData/Local/Temp/x.tmp",
                "AppData/Roaming/Microsoft/Windows/Start Menu/Programs/Startup/x.exe", "AppData/Roaming/FLT/account");
        assertEquals(1, game(Collections.emptyList()).restore(backup, new File(saves, "kept.zip")));
        assertTrue(user("Documents/Studio/slot.sav").isFile());
        assertEquals("mine", read(user("AppData/Roaming/FLT/account")));
        assertFalse(new File(tmp.getRoot(), "evil.sav").exists());
        assertFalse(user("Desktop").exists() || user("Music").exists() || user("AppData/Local").exists()
                || user("AppData/Roaming/Microsoft").exists());
    }

    @Test
    public void aBackupWhoseNamesLostTheirFirstLetter() throws Exception {
        // written on Android 9 or 10, where /data/user/0 is a link to /data/data
        File backup = zip(new File(saves, "auto-latest.zip"), "ppData/Roaming/RenPy/Vn-1/1-1-LT1.save",
                "ocuments/Studio/slot.sav", "aved Games/Studio/slot.sav");
        assertEquals(3, game(renpy()).restore(backup, new File(saves, "kept.zip")));
        assertTrue(user(RENPY + "/1-1-LT1.save").isFile() && user("Documents/Studio/slot.sav").isFile()
                && user("Saved Games/Studio/slot.sav").isFile());
        assertEquals(3, profile.list().length);
    }

    @Test
    public void aBackupNamesItsFilesFromAFolderBehindALink() throws Exception {
        write(user(RENPY + "/1-1-LT1.save"), "a");
        File link = new File(tmp.getRoot(), "a-longer-way-to-the-same-folder");
        try {
            Files.createSymbolicLink(link.toPath(), profile.toPath());
        } catch (IOException | UnsupportedOperationException e) {
            org.junit.Assume.assumeNoException("links need a right on Windows", e);
        }
        File backup = new File(saves, "auto-latest.zip");
        assertEquals(1, GameSaveManager.writeZip(link, Collections.singletonList(RENPY), backup));
        assertEquals(Collections.singletonList(RENPY + "/1-1-LT1.save"), AgvnSaveTransfer.names(AgvnSaveTransfer.file(backup)));
    }

    @Test
    public void aZipOfThePlayersOwnIsNoBackup() {
        assertTrue(AgvnSaveBackups.is("from my pc.zip", Arrays.asList("AppData/LocalLow/Studio/Game/s.dat", "Documents/Game/a.sav")));
        assertTrue(AgvnSaveBackups.is("Vn_1700000000000.zip", Arrays.asList("AppData/LocalLow/Studio/Game/s.dat", "Desktop/a.txt")));
        assertTrue(AgvnSaveBackups.is("old.zip", Collections.singletonList("drive_c/users/steamuser/Saved Games/Game/a.sav")));
        assertFalse(AgvnSaveBackups.is("saves.zip", Arrays.asList("Documents/file1.rpgsave", "Documents/global.rpgsave")));
        assertFalse(AgvnSaveBackups.is("saves.zip", Arrays.asList("save/file1.rpgsave", "AppData/Roaming/x/y.dat")));
        assertFalse(AgvnSaveBackups.is("auto-latest.zip", Collections.emptyList()));
    }

    @Test
    public void whenTheSavesThatWouldGoWereWritten() throws Exception {
        assertTrue(write(user(RENPY + "/1-1-LT1.save"), "a").setLastModified(1_700_000_000_000L));
        File backup = backup("auto-latest.zip", RENPY);
        assertEquals(1_700_000_000_000L, game(Collections.emptyList()).lastPlayed(backup));
        assertTrue(write(new File(game, "game/saves/1-1-LT1.save"), "b").setLastModified(1_700_000_500_000L));
        assertEquals(1_700_000_500_000L, game(renpy()).lastPlayed(backup));
        assertTrue(user(RENPY + "/1-1-LT1.save").delete());
        assertEquals(0, game(Collections.emptyList()).lastPlayed(backup));
    }
}
