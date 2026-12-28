/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnRenpyPhone.read;
import static com.winlator.cmod.agvn.AgvnRenpyPhone.write;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Collections;
import java.util.List;

/** The saves of an RPG Maker 2000 or 2003 game, on Windows and on EasyRPG Player, exported and put back. */
public class AgvnEasyRpgSavesTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void rpgMaker2000SavesAreExportedPutBackAndTakenAlong() throws Exception {
        File old = tmp.newFolder("rpg"), next = tmp.newFolder("rpg2"), profile = tmp.newFolder("xuser"), saves = tmp.newFolder("Saves");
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
