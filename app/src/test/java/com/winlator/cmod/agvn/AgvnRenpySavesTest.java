/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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

/** The saves of a Ren'Py 6 or 7 game on "Chạy nhẹ", which its Windows version cannot read, exported and put back. */
public class AgvnRenpySavesTest {
    private static final String SLOT = "1-1-LT1.save", APPDATA = "AppData/Roaming/RenPy/Vn-1";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File profile, saves;

    @Before
    public void theWindowsUserFolderAndThatOfTheZips() throws Exception {
        profile = tmp.newFolder("xuser");
        saves = tmp.newFolder("Saves");
    }

    private static void write(File f, String text) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    /** A game of one phone: its own folder, and the app's for it. */
    private final class Phone {
        final File game, publicDir;
        boolean light;

        Phone(String name, String lib, boolean light) {
            game = new File(tmp.getRoot(), name + "/vn");
            publicDir = new File(tmp.getRoot(), name + "/AGVN-Player/renpy/vn");
            this.light = light;
            assertTrue(new File(game, "game").mkdirs() && new File(game, lib).mkdirs());
        }

        File own(String save) {
            return new File(game, "game/saves/" + save);
        }

        File seven(String save) {
            return new File(publicDir, "renpy7/game/saves/" + save);
        }

        File trial(String save) {
            return new File(publicDir, "game/saves/" + save);
        }

        List<AgvnSaveLocations.Location> places() {
            List<AgvnSaveLocations.Location> places = new ArrayList<>(AgvnSaveLocations.inGameFolder(game, "RENPY"));
            AgvnRenpySaves.add(places, game, publicDir, light);
            return places;
        }

        String names() {
            StringBuilder names = new StringBuilder();
            for (AgvnSaveLocations.Location p : places()) names.append(p.zipPath).append(' ');
            return names.toString().trim();
        }

        File export() throws Exception {
            File zip = new File(saves, "Vn_save_20261229-0102" + (10 + saves.list().length) + ".zip");
            AgvnSaveTransfer.export(places(), Collections.emptyList(), "Vn", zip);
            return zip;
        }

        AgvnSavePutBack game() {
            AgvnSavePutBack game = new AgvnSavePutBack("Vn", places(), new AgvnSaveOwners(
                    new AgvnSaveOwners.Game("Vn", new File("Game.exe"), null, ""), Collections.emptyList()), profile, null, null);
            game.light = light;
            return game;
        }

        /** "Nhập save" with {@code picked}; the zip of the saves from before is kept.zip. */
        int take(File picked) throws Exception {
            return game().run(Collections.singletonList(AgvnSaveTransfer.file(picked)), new File(saves, "kept.zip"));
        }

        /** What the first start on "Chạy nhẹ" with Ren'Py 7 does before the game reads its saves. */
        void start() {
            AgvnRenpyPy2.prepareSaves(game, AgvnRenpy7.home(publicDir));
        }
    }

    private Phone renpy7(String name, boolean light) {
        return new Phone(name, "lib/py2-windows-i686", light);
    }

    @Test
    public void theFolderTheGameReadsNowIsTheFirst() throws Exception {
        Phone p = renpy7("a", true);
        // the first start copies game/saves, and would not once a save lies in the app's folder
        assertEquals("game/game/saves renpy7 renpy8", p.names());
        write(p.seven("x.save" + AgvnSaveCopy.PART), "an import cut short");
        assertEquals("game/game/saves renpy7 renpy8", p.names());
        write(p.seven("persistent"), "");
        assertEquals("renpy7 game/game/saves renpy8", p.names());
        write(p.trial("1-1-LT1.save" + AgvnSaveCopy.PART), "an import cut short");
        assertEquals("renpy7 game/game/saves renpy8", p.names());
        write(p.trial(SLOT), "8"); // a game that was played on trial stays there (AgvnRenpy7.wanted)
        assertEquals("renpy8 game/game/saves renpy7", p.names());
        p.light = false;
        assertEquals("game/game/saves renpy7 renpy8", p.names());
        // a game made with Ren'Py 8 saves in its folder; one whose folder is gone still has what was played
        assertEquals("game/game/saves", new Phone("b", "lib/py3-windows-x86_64", true).names());
        Phone gone = new Phone("c", "lib", true);
        write(gone.seven(SLOT), "7");
        assertEquals("game/game/saves renpy7", gone.names());
    }

    @Test
    public void whatWasPlayedOnChayNheIsExportedAndComesBack() throws Exception {
        Phone a = renpy7("a", true);
        write(a.own(SLOT), "of Windows");
        a.start();
        write(a.seven(SLOT), "played on");
        write(a.seven("persistent"), "seen");
        File zip = a.export();
        assertEquals(Arrays.asList("agvn-save.txt", "renpy7/" + SLOT, "renpy7/persistent", "game/game/saves/" + SLOT),
                AgvnSaveTransfer.names(AgvnSaveTransfer.file(zip)));

        // the same phone, the saves deleted and the game started again
        for (File f : new File[]{a.own(SLOT), a.seven(SLOT), a.seven("persistent")}) assertTrue(f.delete());
        a.start();
        assertEquals(3, a.take(zip));
        assertEquals("played on", read(a.seven(SLOT)));
        assertEquals("seen", read(a.seven("persistent")));
        assertEquals("of Windows", read(a.own(SLOT)));

        // another phone, where the game never ran: its first start copies nothing over them
        Phone b = renpy7("b", true);
        write(b.own(SLOT), "shipped with the game");
        AgvnSavePutBack game = b.game();
        assertEquals(3, game.run(Collections.singletonList(AgvnSaveTransfer.file(zip)), new File(saves, "kept.zip")));
        assertFalse(game.lightOnly);
        b.start();
        assertEquals("played on", read(b.seven(SLOT)));

        // and one where it runs with Windows, which cannot read them: the player is told
        Phone c = renpy7("c", false);
        game = c.game();
        assertEquals(3, game.run(Collections.singletonList(AgvnSaveTransfer.file(zip)), new File(saves, "kept.zip")));
        assertTrue(game.lightOnly);
        assertEquals("of Windows", read(c.own(SLOT)));
        assertEquals("played on", read(c.seven(SLOT)));
    }

    @Test
    public void savesOfTheWindowsVersionReachAGamePlayedOnChayNhe() throws Exception {
        Phone pc = renpy7("pc", false), b = renpy7("b", true);
        write(pc.own(SLOT), "far on");
        write(b.own(SLOT), "old");
        b.start();
        write(b.seven(SLOT), "a little further");
        assertEquals("one save, in two places", 1, b.take(pc.export()));
        assertEquals("far on", read(b.own(SLOT)));
        assertEquals("it stayed as it was, and the app said it was done", "far on", read(b.seven(SLOT)));

        File kept = new File(saves, "kept.zip");
        assertTrue(kept.renameTo(new File(saves, "undo.zip")));
        assertEquals(2, b.game().restore(new File(saves, "undo.zip"), kept));
        assertEquals("a little further", read(b.seven(SLOT)));

        // files that are no zip of the app go where the game reads too
        File plain = new File(tmp.getRoot(), "2-1-LT1.save");
        write(plain, "from a PC");
        assertEquals(1, b.take(plain));
        assertEquals("from a PC", read(b.seven("2-1-LT1.save")));
    }

    @Test
    public void aBackupOfTheWindowsUserFolderReachesAGameOnChayNhe() throws Exception {
        write(new File(profile, APPDATA + "/" + SLOT), "backed up");
        File backup = new File(saves, "Vn_1700000000000.zip");
        GameSaveManager.writeZip(profile, Collections.singletonList(APPDATA), backup);
        Phone b = renpy7("b", true), windows = renpy7("w", false);
        write(b.own("9-9-LT1.save"), "shipped with the game");
        b.start();
        assertEquals(1, b.take(backup));
        assertEquals("backed up", read(b.seven(SLOT)));
        Phone r8 = new Phone("r8", "lib/py3-windows-x86_64", true);
        assertEquals(1, r8.take(backup));
        assertEquals("backed up", read(r8.own(SLOT)));
        assertTrue(new File(profile, APPDATA + "/" + SLOT).delete());
        assertEquals(1, windows.take(backup)); // which reads that folder itself
        assertFalse(windows.own(SLOT).exists());

        // two games in one backup: whose saves these are is not known
        write(new File(profile, "AppData/Roaming/RenPy/Other-2/" + SLOT), "of another game");
        File both = new File(saves, "Vn_1700000000001.zip");
        GameSaveManager.writeZip(profile, null, both);
        write(b.seven(SLOT), "mine");
        b.take(both);
        assertEquals("mine", read(b.seven(SLOT)));
    }

    @Test
    public void savesOfTheTrialMoveTheGameToIt() throws Exception {
        Phone a = renpy7("a", true), b = renpy7("b", true);
        write(a.own(SLOT), "of Windows");
        write(a.trial(SLOT), "Ren'Py 8's");
        write(b.seven(SLOT), "mine, Ren'Py 7's");
        File zip = a.export();
        assertEquals(2, b.take(zip));
        assertEquals("the game goes on with the trial's", "renpy8 game/game/saves renpy7", b.names());
        assertEquals("Ren'Py 8's", read(b.trial(SLOT)));
        assertEquals("mine, Ren'Py 7's", read(b.seven(SLOT)));

        // the way back: the trial reads what Ren'Py 7 saved
        File undo = new File(saves, "undo.zip");
        assertTrue(new File(saves, "kept.zip").renameTo(undo));
        assertEquals(1, b.game().restore(undo, new File(saves, "kept.zip")));
        assertEquals("mine, Ren'Py 7's", read(b.trial(SLOT)));
    }

    @Test
    public void aNewVersionTakesThemAlong() throws Exception {
        Phone old = renpy7("old", true), next = renpy7("new", false);
        write(old.own(SLOT), "of Windows");
        write(old.seven(SLOT), "played on");
        assertFalse(AgvnRenpySaves.any(next.places()));
        assertEquals(2, AgvnGameVersions.copyFolderSaves(old.places(), next.places()));
        assertEquals("played on", read(next.seven(SLOT)));
        assertEquals("of Windows", read(next.own(SLOT)));
        assertTrue(AgvnRenpySaves.any(next.places())); // it starts with Windows: the player is told
        write(next.seven(SLOT), "further");
        assertEquals(0, AgvnGameVersions.copyFolderSaves(old.places(), next.places()));
        assertEquals("further", read(next.seven(SLOT)));

        // made with Ren'Py 8 now, which has one folder and reads the saves of both
        Phone eight = new Phone("eight", "lib/py3-windows-x86_64", true);
        assertEquals(1, AgvnGameVersions.copyFolderSaves(old.places(), eight.places()));
        assertEquals("played on", read(eight.own(SLOT)));
        Phone other = new Phone("other", "lib/py3-windows-x86_64", true);
        assertEquals(1, other.take(old.export())); // the same by hand, with "Xuất save" and "Nhập save"
        assertEquals("played on", read(other.own(SLOT)));
    }

    @Test
    public void rpgMaker2000SavesAreExportedPutBackAndTakenAlong() throws Exception {
        File old = tmp.newFolder("rpg"), next = tmp.newFolder("rpg2");
        for (String name : new String[]{"Save01.lsd", "Save01.dyn", "Save.lgs"}) write(new File(old, name), name);
        write(new File(old, "RPG_RT.lmt"), "the game's");
        List<AgvnSaveLocations.Location> places = AgvnSaveLocations.inGameFolder(old, "RPGMAKER");
        File zip = new File(saves, "Rpg_save_20261229-010203.zip");
        assertEquals(3, AgvnSaveTransfer.export(places, Collections.emptyList(), "Rpg", zip));
        for (String name : new String[]{"Save01.lsd", "Save01.dyn", "Save.lgs"}) assertTrue(new File(old, name).delete());
        AgvnSavePutBack game = new AgvnSavePutBack("Rpg", places, new AgvnSaveOwners(
                new AgvnSaveOwners.Game("Rpg", new File("RPG_RT.exe"), null, ""), Collections.emptyList()), profile, null, null);
        assertEquals(3, game.run(Collections.singletonList(AgvnSaveTransfer.file(zip)), new File(saves, "kept.zip")));
        assertEquals("Save01.lsd", read(new File(old, "Save01.lsd")));

        File plain = new File(saves, "Save02.lsd");
        write(plain, "from a PC");
        assertEquals(1, game.run(Collections.singletonList(AgvnSaveTransfer.file(plain)), new File(saves, "kept.zip")));
        assertEquals("from a PC", read(new File(old, "Save02.lsd")));
        assertEquals(1, AgvnGameVersions.copyFolderSaves(places, AgvnSaveLocations.inGameFolder(next, "RPGMAKER")));
        assertEquals(4, next.list().length);
    }
}
