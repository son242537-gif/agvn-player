/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Which zips "Khôi phục" takes for the app's, and which of their files it puts back. */
public class AgvnSaveBackupsTest {
    private static final String SAVE = "AppData/Roaming/RenPy/Vn-1/1-1-LT1.save";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File profile, saves;

    @Before
    public void aWindowsUserFolderAndTheGamesBackups() throws Exception {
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

    /** Restores {@code backup} to a game that saves in {@code game}. */
    private int restore(File backup, File game) throws Exception {
        return game(Collections.singletonList(new AgvnSaveLocations.Location(game, "game/saves", null)))
                .restore(backup, new File(saves, "kept.zip"));
    }

    private AgvnSavePutBack game(List<AgvnSaveLocations.Location> places) {
        AgvnSaveOwners owners = new AgvnSaveOwners(new AgvnSaveOwners.Game("Vn", new File("Game.exe"), null, ""), Collections.emptyList());
        return new AgvnSavePutBack("Vn", places, owners, profile, new File("none"), null);
    }

    @Test
    public void onlyZipsOfTheAppAreOffered() throws Exception {
        assertEquals(Collections.emptyList(), AgvnSaveBackups.list(saves));
        assertEquals(Collections.emptyList(), AgvnSaveBackups.list(new File(saves, "none")));
        String[] names = {"auto-latest.zip", "Vn_1700000000000.zip", "Vn_save_20261229-010203.zip",
                "Vn_truoc-khi-nhap_20261229-010204.zip", "saves from my pc.zip", "Vn_1700000000001.zip.tmp"};
        for (int i = 0; i < names.length; i++)
            assertTrue(write(new File(saves, names[i]), "").setLastModified(1_700_000_000_000L + i * 60_000));
        String list = "";
        for (File zip : AgvnSaveBackups.list(saves)) list += zip.getName() + ">" + AgvnSaveBackups.kind(zip.getName()) + " ";
        assertEquals("the newest first", names[3] + ">truoc-khi-nhap " + names[2] + ">save " + names[1] + ">save " + names[0] + ">tu-dong ", list);
        for (int i = 0; i < 4; i++) assertEquals(names[i], i == 3, AgvnSaveBackups.kept(names[i]));
        // a file that only has the name of one is not unpacked in the game's folder, as a plain zip is
        File game = new File(tmp.getRoot(), "vn");
        assertEquals(0, restore(zip(new File(saves, names[2]), "saves/1-1-LT1.save"), game));
        assertEquals(1, restore(zip(new File(saves, names[1]), "saves/1-1-LT1.save"), game));
        assertFalse(game.exists());
    }

    @Test
    public void aZipOfThePlayersOwnIsNoBackup() {
        assertTrue(AgvnSaveBackups.is("from my pc.zip", Arrays.asList("AppData/LocalLow/Studio/Game/s.dat", "Documents/Game/a.sav")));
        assertTrue(AgvnSaveBackups.is("Vn_1700000000000.zip", Arrays.asList("AppData/LocalLow/Studio/Game/s.dat", "Desktop/a.txt")));
        assertTrue(AgvnSaveBackups.is("old.zip", Collections.singletonList("drive_c/users/steamuser/Saved Games/Game/a.sav")));
        assertFalse(AgvnSaveBackups.is("saves.zip", Arrays.asList("Documents/file1.rpgsave", "Documents/global.rpgsave")));
        assertFalse(AgvnSaveBackups.is("saves.zip", Arrays.asList("save/file1.rpgsave", "AppData/Roaming/x/y.dat")));
        assertFalse(AgvnSaveBackups.is("auto-latest.zip", Collections.emptyList()));
        // an exported save is none, not even of a game that has such a number in its name
        assertFalse(AgvnSaveBackups.named("Vn_1700000000000_save_20261229-010203.zip"));
        assertTrue(AgvnSaveBackups.named("Vn_1700000000000 (1).zip") && AgvnSaveBackups.named("auto-latest.zip"));
    }

    @Test
    public void whatAnOldRestoreLeftThereIsNoSave() throws Exception {
        // 0.1.147 unpacked an exported zip of game A in the folder that all games of the container share
        write(user("agvn-save.txt"), "AGVN Player save\ngame=A\n");
        String[] left = {"game/www/save/file1.rpgsave", "profile/AppData/Roaming/Vn/a.dat", "registry/playerprefs.txt", "renpy7/a.save"};
        for (String rel : left) write(user(rel), "\"a\"=dword:1");
        File own = write(user("AppData/Roaming/Vn/a.dat"), "old");
        File old = new File(saves, "Vn_1700000000000.zip"), now = new File(saves, "auto-latest.zip");
        assertEquals(6, AgvnOldBackup.write(profile, Arrays.asList("AppData", "agvn-save.txt", "game", "profile", "registry", "renpy7"), old));
        assertEquals(1, AgvnOldBackup.write(profile, null, now)); // one made since 12/2026 does not have them
        File dir = tmp.newFolder("vn"), save = write(new File(dir, "www/save/file1.rpgsave"), "mine");
        List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(dir, "RPGMAKER_MV");

        write(own, "played on");
        assertTrue(own.setLastModified(1_700_000_000_000L) && save.setLastModified(1_700_000_500_000L));
        assertTrue(user(left[0]).setLastModified(1_700_000_900_000L));
        assertEquals(1_700_000_500_000L, game(places).lastPlayed(old));
        assertEquals(1, game(places).restore(old, new File(saves, "kept.zip")));
        assertEquals("old", read(own));
        assertEquals("mine", read(save)); // game A's took its place

        // and the same zip picked in "Nhập save", under its name or another
        for (String name : Arrays.asList("Vn_1700000000000 (1).zip", "from my phone.zip")) {
            File picked = new File(saves, name);
            Files.copy(old.toPath(), picked.toPath());
            write(own, "played on");
            assertEquals(name, 1, game(places).run(Collections.singletonList(AgvnSaveTransfer.file(picked)), new File(saves, "kept.zip")));
            assertEquals("mine", read(save));
        }
        // nothing but what was left: the backup of a game that saves in its own folder
        File only = zip(new File(saves, "Vn_1700000000001.zip"), "agvn-save.txt", "game/www/save/file1.rpgsave");
        assertEquals(0, game(places).restore(only, new File(saves, "kept.zip")));
        assertEquals(0, game(places).run(Collections.singletonList(AgvnSaveTransfer.file(only)), new File(saves, "kept.zip")));
        assertEquals("mine", read(save));
    }

    @Test
    public void whatIsSurelyNoSaveIsNotWritten() throws Exception {
        write(user("AppData/Roaming/FLT/account"), "mine");
        File backup = zip(new File(saves, "Vn_1700000000000.zip"), "Documents/Studio/slot.sav", "../evil.sav", "Temp/x.tmp",
                "AppData/Roaming/../../../evil.sav", "Desktop/Vn.lnk", "AppData/Local/Temp/x.tmp", "AppData/Local/CrashDumps/x.dmp",
                "AppData/Roaming/Microsoft/Windows/Start Menu/Programs/Startup/x.exe", "AppData/Roaming/FLT/account");
        assertEquals(1, restore(backup, new File(tmp.getRoot(), "vn")));
        assertTrue(user("Documents/Studio/slot.sav").isFile());
        assertEquals("mine", read(user("AppData/Roaming/FLT/account")));
        assertFalse(new File(tmp.getRoot(), "evil.sav").exists());
        assertEquals(2, profile.list().length); // AppData and Documents
        assertFalse(user("AppData/Local").exists() || user("AppData/Roaming/Microsoft").exists());
    }

    @Test
    public void theOtherGamesInABackupOfTheWholeFolderAreLeftAlone() throws Exception {
        write(user("AppData/Local/Vn/1.sav"), "old");
        write(user("Documents/My Games/Red Moon/1.sav"), "old, of the other game");
        write(user("Documents/Studio/1.sav"), "old, whose is not known");
        File backup = new File(saves, "Vn_1700000000000.zip");
        assertEquals(3, AgvnOldBackup.write(profile, null, backup)); // no folder was found by the game's name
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
    public void aBackupWhoseNamesLostTheirFirstLetter() throws Exception {
        // written on Android 9 or 10, where /data/user/0 is a link to /data/data
        File backup = zip(new File(saves, "auto-latest.zip"), "ppData/Roaming/RenPy/Vn-1/1-1-LT1.save", "esktop/Vn.desktop",
                "ocuments/Studio/slot.sav", "aved Games/Studio/slot.sav", "gvn-save.txt", "ame/www/save/file1.rpgsave");
        assertEquals(3, restore(backup, new File(tmp.getRoot(), "vn")));
        assertTrue(user(SAVE).isFile() && user("Documents/Studio/slot.sav").isFile()
                && user("Saved Games/Studio/slot.sav").isFile());
        assertEquals(3, profile.list().length);
    }

    @Test
    public void aCopyNamesItsFilesFromAFolderBehindALink() throws Exception {
        write(user(SAVE), "a");
        File link = new File(tmp.getRoot(), "a-longer-way-to-the-same-folder");
        try {
            Files.createSymbolicLink(link.toPath(), profile.toPath());
        } catch (IOException | UnsupportedOperationException e) {
            Assume.assumeNoException("links need a right on Windows", e);
        }
        File backup = new File(saves, "Vn_save_20261229-010203.zip");
        String rel = "AppData/Roaming/RenPy/Vn-1";
        AgvnSaveSet set = new AgvnSaveSet("Vn", Collections.singletonList(new AgvnSaveLocations.Location(new File(link, rel),
                "profile/" + rel, null)), link, null, new File("none"), null);
        assertEquals(1, set.write(backup));
        assertTrue(AgvnSaveTransfer.names(AgvnSaveTransfer.file(backup)).contains("profile/" + SAVE));
        assertTrue(user(SAVE).delete()); // one that is there already would not be put back
        assertEquals(1, restore(backup, new File(tmp.getRoot(), "vn")));
    }
}
