/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.GameSaveManager;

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
        List<AgvnSaveLocations.Location> places = Collections.singletonList(new AgvnSaveLocations.Location(game, "game/saves", null));
        AgvnSaveOwners owners = new AgvnSaveOwners(new AgvnSaveOwners.Game("Vn", new File("Game.exe"), null, ""), Collections.emptyList());
        return new AgvnSavePutBack("Vn", places, owners, profile, new File("none"), null).restore(backup, new File(saves, "kept.zip"));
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
        File game = new File(tmp.getRoot(), "vn");
        assertEquals(0, restore(fake, game));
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
    }

    @Test
    public void onlyFoldersOfSavesAreWritten() throws Exception {
        write(user("AppData/Roaming/FLT/account"), "mine");
        File backup = zip(new File(saves, "Vn_1700000000000.zip"), "Documents/Studio/slot.sav", "../evil.sav",
                "AppData/Roaming/../../../evil.sav", "Desktop/Vn.lnk", "Music/a.mp3", "AppData/Local/Temp/x.tmp",
                "AppData/Roaming/Microsoft/Windows/Start Menu/Programs/Startup/x.exe", "AppData/Roaming/FLT/account");
        assertEquals(1, restore(backup, new File(tmp.getRoot(), "vn")));
        assertTrue(user("Documents/Studio/slot.sav").isFile());
        assertEquals("mine", read(user("AppData/Roaming/FLT/account")));
        assertFalse(new File(tmp.getRoot(), "evil.sav").exists());
        assertFalse(user("Desktop").exists() || user("Music").exists() || user("AppData/Local").exists()
                || user("AppData/Roaming/Microsoft").exists());
    }

    @Test
    public void theOtherGamesInABackupOfTheWholeFolderAreLeftAlone() throws Exception {
        write(user("AppData/Local/Vn/1.sav"), "old");
        write(user("Documents/My Games/Red Moon/1.sav"), "old, of the other game");
        write(user("Documents/Studio/1.sav"), "old, whose is not known");
        File backup = new File(saves, "Vn_1700000000000.zip");
        assertEquals(3, GameSaveManager.writeZip(profile, null, backup)); // no folder was found by the game's name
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
        File backup = zip(new File(saves, "auto-latest.zip"), "ppData/Roaming/RenPy/Vn-1/1-1-LT1.save",
                "ocuments/Studio/slot.sav", "aved Games/Studio/slot.sav");
        assertEquals(3, restore(backup, new File(tmp.getRoot(), "vn")));
        assertTrue(user(SAVE).isFile() && user("Documents/Studio/slot.sav").isFile()
                && user("Saved Games/Studio/slot.sav").isFile());
        assertEquals(3, profile.list().length);
    }

    @Test
    public void aBackupNamesItsFilesFromAFolderBehindALink() throws Exception {
        write(user(SAVE), "a");
        File link = new File(tmp.getRoot(), "a-longer-way-to-the-same-folder");
        try {
            Files.createSymbolicLink(link.toPath(), profile.toPath());
        } catch (IOException | UnsupportedOperationException e) {
            Assume.assumeNoException("links need a right on Windows", e);
        }
        File backup = new File(saves, "auto-latest.zip");
        assertEquals(1, GameSaveManager.writeZip(link, Collections.singletonList("AppData/Roaming/RenPy"), backup));
        assertEquals(Collections.singletonList(SAVE), AgvnSaveTransfer.names(AgvnSaveTransfer.file(backup)));
    }
}
