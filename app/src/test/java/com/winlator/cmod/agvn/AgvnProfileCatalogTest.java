package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

public class AgvnProfileCatalogTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final String JSON = "{\"schemaVersion\":1,\"entries\":["
            + "{\"id\":\"ue\",\"profile\":{\"name\":\"UE Game\",\"exe\":\"UE/Binaries/Win64/UE-Win64-Shipping.exe\",\"fpsLimit\":30}},"
            + "{\"id\":\"mv\",\"match\":[\"Game.exe\",\"www/data/Special.json\"],\"profile\":{\"fpsLimit\":24,\"locale\":\"ja_JP\"}}]}";

    private File game(String name, String... files) throws Exception {
        File dir = tmp.newFolder(name);
        for (String f : files) {
            File file = new File(dir, f);
            file.getParentFile().mkdirs();
            Files.write(file.toPath(), new byte[0]);
        }
        return dir;
    }

    @Test
    public void matchesByExeOrByEveryListedFile() throws Exception {
        AgvnProfileCatalog c = AgvnProfileCatalog.parse(JSON);
        assertEquals(2, c.size());
        AgvnProfile ue = c.find(game("ue", "UE/Binaries/Win64/UE-Win64-Shipping.exe"));
        assertEquals("UE Game", ue.name);
        assertEquals(30, ue.getFpsLimit());
        assertEquals(1, ue.schemaVersion);

        File mvDir = game("Some MV Game", "Game.exe", "www/data/Special.json");
        AgvnProfile mv = c.find(mvDir);
        assertEquals(AgvnProfile.defaultFor(mvDir.getName()).name, mv.name); // no name in the entry: folder title
        assertEquals("ja_JP", mv.locale);
        assertNull(c.find(game("other-mv", "Game.exe"))); // Game.exe alone is not enough
    }

    @Test
    public void eachFindReturnsAFreshProfile() throws Exception {
        AgvnProfileCatalog c = AgvnProfileCatalog.parse(JSON);
        File dir = game("ue2", "UE/Binaries/Win64/UE-Win64-Shipping.exe");
        AgvnProfile a = c.find(dir);
        a.name = "changed";
        AgvnProfile b = c.find(dir);
        assertNotSame(a, b);
        assertEquals("UE Game", b.name);
    }

    @Test
    public void genericOrEscapingMatchesAreRejected() throws Exception {
        assertFalse(AgvnProfileCatalog.isSpecific(Collections.singletonList("Game.exe")));
        assertFalse(AgvnProfileCatalog.isSpecific(Collections.singletonList("../evil.exe")));
        assertFalse(AgvnProfileCatalog.isSpecific(Collections.emptyList()));
        assertTrue(AgvnProfileCatalog.isSpecific(Arrays.asList("Game.exe", "www/data/Special.json")));
        // such an entry is passed by, the other games of the list are not
        String generic = "{\"id\":\"x\",\"profile\":{\"exe\":\"Game.exe\"}},";
        AgvnProfileCatalog c = AgvnProfileCatalog.parse(JSON.replace("\"entries\":[", "\"entries\":[" + generic));
        assertEquals(2, c.size());
        assertNull(c.find(game("any-game", "Game.exe")));
    }

    @Test
    public void oneGamesSlipLeavesTheOthersOfTheList() throws Exception {
        String[] wrong = {"7", "{\"id\":\"n\",\"match\":[\"a/b.exe\"],\"profiles\":{\"fpsLimit\":30}}",
                "{\"id\":\"m\",\"match\":\"a/b.exe\",\"profile\":{\"fpsLimit\":30}}",
                "{\"id\":\"p\",\"match\":[\"a/b.exe\"],\"profile\":[1]}",
                "{\"id\":\"v\",\"match\":[\"a/b.exe\"],\"minApp\":\"new\",\"profile\":{\"fpsLimit\":30}}"};
        String json = JSON;
        for (String entry : wrong) json = json.replace("\"entries\":[", "\"entries\":[" + entry + ",");
        AgvnProfileCatalog c = AgvnProfileCatalog.parse(json);
        assertEquals(2, c.size());
        assertEquals("UE Game", c.find(game("ue3", "UE/Binaries/Win64/UE-Win64-Shipping.exe")).name);
        for (String list : new String[]{"{\"schemaVersion\":2,\"entries\":[]}", "{\"schemaVersion\":1}", "[]", ""}) {
            try {
                AgvnProfileCatalog.parse(list);
                fail("no list of this format: " + list);
            } catch (AgvnProfileException expected) {
            }
        }
    }

    @Test
    public void aWrongValueInTheListLeavesTheRestOfTheGamesProfile() throws Exception {
        File dir = game("ue4", "UE/Binaries/Win64/UE-Win64-Shipping.exe");
        AgvnProfile p = AgvnProfileCatalog.parse(JSON.replace("\"fpsLimit\":30", "\"fpsLimit\":300,\"texturePool\":512")).find(dir);
        assertNull("out of range", p.fpsLimit);
        assertEquals(512, p.getTexturePool());
        assertEquals("UE/Binaries/Win64/UE-Win64-Shipping.exe", AgvnProfileValidator.validate(p, dir));
    }

    @Test
    public void bundledCatalogParsesAndEveryEntryIsValid() throws Exception {
        String json = new String(Files.readAllBytes(new File("src/main/assets/" + AgvnProfileCatalog.ASSET).toPath()), StandardCharsets.UTF_8);
        AgvnProfileCatalog c = AgvnProfileCatalog.parse(json);
        assertTrue(c.size() > 0);
        // Sexy Beach Premium Resort: its window arguments come with the app, not typed by the player (20/11/2026)
        File game = tmp.newFolder("SEXY-BEACH-PREMIUM-RESORT-AGVN-PLAYER");
        assertTrue(new File(game, "SexyBeachPR_64.exe").createNewFile());
        AgvnProfile p = c.find(game);
        assertEquals("SexyBeachPR_64.exe", AgvnProfileValidator.validate(p, game));
        assertEquals("-screen-width 1280 -screen-height 720 -screen-fullscreen 0", AgvnProfileArgs.given(p));
    }

    @Test
    public void folderWithOwnProfileIgnoresCatalogAndFolderWithoutUsesIt() throws Exception {
        File dir = game("UE", "UE/Binaries/Win64/UE-Win64-Shipping.exe");
        AgvnGameImporter.Candidate c = AgvnGameImporter.load(dir, AgvnProfileCatalog.parse(JSON));
        assertEquals("UE Game", c.profile.name);
        assertEquals("UE/Binaries/Win64/UE-Win64-Shipping.exe", c.exe);
        Files.write(new File(dir, AgvnProfile.FILE_NAME).toPath(),
                "{\"schemaVersion\":1,\"name\":\"Own\"}".getBytes(StandardCharsets.UTF_8));
        assertEquals("Own", AgvnGameImporter.load(dir, AgvnProfileCatalog.parse(JSON)).profile.name);
    }
}
