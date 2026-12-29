/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnRenpyPhone.read;
import static com.winlator.cmod.agvn.AgvnRenpyPhone.write;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** "Khôi phục cả thư viện": which saves a game has then, and which versions, where this phone has others than the copy. */
public class AgvnWholePutTest {
    private static final long DAY = 86_400_000L, THEN = 1_790_000_000_000L;

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File save, zip, kept;
    private List<AgvnSaveLocations.Location> places;

    /** An RPG Maker game whose saves are in the copy, of a day. */
    @Before
    public void aCopy() throws Exception {
        File game = tmp.newFolder("rpg");
        assertTrue(new File(game, "www").mkdirs());
        save = new File(game, "www/save/file1.rpgsave");
        zip = new File(tmp.getRoot(), "saves.zip");
        kept = new File(tmp.getRoot(), "kept.zip");
        places = AgvnSaveLocations.inGameFolder(game, "RPGMAKER_MV");
        saved("in the copy", THEN);
        AgvnSaveTransfer.export(places, Collections.emptyList(), "Rpg", zip);
    }

    private void saved(String text, long time) throws Exception {
        write(save, text);
        assertTrue(save.setLastModified(time));
    }

    private AgvnWholePut.Saves into(boolean played) throws Exception {
        return AgvnWholePut.into(new AgvnSavePutBack("Rpg", places, new AgvnSaveOwners(new AgvnSaveOwners.Game("Rpg",
                new File("Game.exe"), null, "RPGMAKER_MV"), Collections.emptyList()), tmp.getRoot(), new File(tmp.getRoot(), "user.reg"),
                null), zip, kept, played);
    }

    @Test
    public void newerSavesOfAPlayedGameStay() throws Exception {
        saved("played on", THEN + DAY);
        assertEquals(AgvnWholePut.Saves.NEWER, into(true));
        assertEquals("played on", read(save));
        assertFalse(kept.exists());
        saved("older", THEN - DAY);
        assertEquals(AgvnWholePut.Saves.IN, into(true));
        assertEquals("in the copy", read(save));
    }

    /** The day may be that of the copying, so the copy's are taken; but the player hears of it, and can have them back. */
    @Test
    public void newerSavesThatCameWithTheFolderAreReplacedAndSaid() throws Exception {
        saved("played on, then copied here", THEN + DAY);
        assertEquals(AgvnWholePut.Saves.OVER, into(false));
        assertEquals("in the copy", read(save));
        assertTrue(new AgvnSaveSet("Rpg", places, tmp.getRoot(), null, new File(tmp.getRoot(), "user.reg"), null).in(zip, true));
        assertTrue(kept.isFile());
    }

    @Test
    public void nothingIsSaidOfOlderOrNoSaves() throws Exception {
        saved("older", THEN - DAY);
        assertEquals(AgvnWholePut.Saves.IN, into(false));
        assertTrue(save.delete());
        assertEquals(AgvnWholePut.Saves.IN, into(false));
        assertEquals("in the copy", read(save));
    }

    private static Map<String, String> settings(String... pairs) {
        Map<String, String> out = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) out.put(pairs[i], pairs[i + 1]);
        return out;
    }

    private static final Set<String> HERE = new HashSet<>(Arrays.asList("DXVK-2.3.1", "DXVK-1.10.3", "VKD3D-2.14.1", "FEXCore-2601",
            "Box64-0.4.2", "WOWBox64-0.4.2", "DXVK-2.4-1"));

    @Test
    public void aVersionThatIsNotHereGivesWayToOneThatIs() {
        Map<String, String> game = settings("dxwrapperConfig", "version=2.7-3,async=1,vkd3dVersion=2.12-1,ddrawrapper=D7VK-1.4-2,csmt=3",
                "fexcoreVersion", "2508-1", "box64Version", "0.3.8-0", "envVars", "A=1");
        assertEquals(Arrays.asList("DXVK 2.7", "VKD3D 2.12", "D7VK 1.4", "FEXCore 2508", "WOWBox64 0.3.8"),
                AgvnWholeVersions.fit(game, "WOWBox64", HERE::contains, "", "version=1.10.3,async=0,vkd3dVersion=None,ddrawrapper=none"));
        assertEquals(settings("dxwrapperConfig", "version=1.10.3,async=1,vkd3dVersion=None,ddrawrapper=d7vk,csmt=3", "envVars", "A=1"), game);
        // the card's own is not here either: its environment's
        game = settings("dxwrapperConfig", "version=2.7-3");
        AgvnWholeVersions.fit(game, "Box64", HERE::contains, "version=2.6-1", "version=2.3.1");
        assertEquals("version=2.3.1", game.get("dxwrapperConfig"));
    }

    @Test
    public void versionsThatAreHereStay() {
        for (String config : new String[]{"version=2.4-1,vkd3dVersion=2.14.1,ddrawrapper=cnc-ddraw", "version=2.3.1,vkd3dVersion=None,ddrawrapper=d7vk", "async=1"}) {
            Map<String, String> game = settings("dxwrapperConfig", config, "fexcoreVersion", "2601", "box64Version", "0.4.2"), was = new LinkedHashMap<>(game);
            assertEquals(Collections.emptyList(), AgvnWholeVersions.fit(game, "Box64", HERE::contains, "version=1.10.3"));
            assertEquals(was, game);
        }
        assertEquals(Collections.emptyList(), AgvnWholeVersions.fit(settings("envVars", "A=1"), "Box64", HERE::contains, ""));
    }

    /** What a new game environment is set to is found where the app has it. */
    @Test
    public void theVersionsInTheAppAreFound() {
        File assets = new File("src/main/assets");
        for (String entry : new String[]{"DXVK-1.10.3", "DXVK-2.3.1", "DXVK-2.3.1-arm64ec-gplasync", "VKD3D-2.14.1", "FEXCore-2601", "WOWBox64-0.4.2", "Box64-0.4.2"})
            assertTrue(entry, new File(assets, AgvnWholeVersions.asset(entry)).isFile());
    }
}
