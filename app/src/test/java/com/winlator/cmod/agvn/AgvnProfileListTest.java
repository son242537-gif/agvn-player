/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** The list of game profiles a phone takes from this repository's Releases: which list it keeps, and when it asks. */
public class AgvnProfileListTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static final String UE = "{\"id\":\"ue\",\"profile\":{\"name\":\"UE Game\","
            + "\"exe\":\"UE/Binaries/Win64/UE-Win64-Shipping.exe\",\"fpsLimit\":30}}";

    private static String list(int version, String... entries) {
        String head = version > 0 ? "\"catalogVersion\":" + version + "," : "";
        return "{\"schemaVersion\":1," + head + "\"entries\":[" + String.join(",", entries) + "]}";
    }

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void onlyAWholeListThatIsNewerIsKept() throws Exception {
        AgvnProfileCatalog newer = AgvnProfileList.accept(list(5, UE), 4);
        assertEquals(5, newer.version);
        assertEquals(1, newer.size());
        assertNull("as new as the phone's", AgvnProfileList.accept(list(5, UE), 5));
        assertNull("older", AgvnProfileList.accept(list(3, UE), 5));
        String generic = "{\"id\":\"g\",\"profile\":{\"exe\":\"Game.exe\"}}";
        // a slip of the hand: "profiles"
        String noProfile = "{\"id\":\"n\",\"match\":[\"a/b.exe\"],\"profiles\":{\"fpsLimit\":30}}";
        assertEquals("the slip's game is passed by, the others are kept", 1, AgvnProfileList.accept(list(9, UE, noProfile), 1).size());
        String[] refused = {list(0, UE), list(9), list(9, generic), list(9, noProfile),
                "{\"schemaVersion\":2,\"catalogVersion\":9,"
                + "\"entries\":[" + UE + "]}", list(9, UE).substring(0, 60), "<html>Not Found</html>", ""};
        for (String json : refused) {
            try {
                AgvnProfileList.accept(json, 1);
                fail("kept: " + json);
            } catch (AgvnProfileException expected) {
                // no version, no game, none but a name many games share or an entry with no profile, another format,
                // cut off, not a list
            }
        }
    }

    @Test
    public void theDownloadedListIsUsedOnlyWhileItIsNewerThanTheApps() throws Exception {
        AgvnProfileCatalog own = AgvnProfileCatalog.parse(list(4, UE));
        File file = new File(tmp.newFolder(), AgvnProfileList.FILE);
        assertNull("nothing downloaded", AgvnProfileList.stored(file, own.version));
        assertSame(own, AgvnProfileCatalog.newer(own, null));

        AgvnProfileList.store(file, list(6, UE, UE.replace("UE", "Other")).getBytes(StandardCharsets.UTF_8));
        assertFalse("written beside it, then moved", new File(file.getPath() + ".part").exists());
        AgvnProfileCatalog downloaded = AgvnProfileList.stored(file, own.version);
        assertEquals(6, downloaded.version);
        assertSame(downloaded, AgvnProfileCatalog.newer(own, downloaded));
        assertEquals(2, AgvnProfileCatalog.newer(own, downloaded).size());

        // the app was updated and brings a list as new: the downloaded one is of no use, and goes
        assertSame(own, AgvnProfileCatalog.newer(own, AgvnProfileCatalog.parse(list(4, UE))));
        assertNull(AgvnProfileList.stored(file, 6));
        assertFalse(file.exists());
        // a file that cannot be read never stands in the way of the app's own list
        Files.write(file.toPath(), "{\"schemaVersion\":1,".getBytes(StandardCharsets.UTF_8));
        assertNull(AgvnProfileList.stored(file, 1));
        assertFalse(file.exists());
    }

    @Test
    public void anEntryForANewerAppIsPassedByOnAnOlderOne() throws Exception {
        String forNewer = "{\"id\":\"new\",\"minApp\":140,\"profile\":{\"name\":\"New way\","
                + "\"exe\":\"UE/Binaries/Win64/UE-Win64-Shipping.exe\"}}";
        AgvnProfileCatalog list = AgvnProfileCatalog.parse(list(7, forNewer, UE));
        File game = tmp.newFolder("ue");
        File exe = new File(game, "UE/Binaries/Win64/UE-Win64-Shipping.exe");
        assertTrue(exe.getParentFile().mkdirs());
        Files.write(exe.toPath(), new byte[0]);
        assertEquals("New way", list.forApp(140).find(game).name);
        assertSame(list, list.forApp(141));
        AgvnProfileCatalog old = list.forApp(139);
        assertEquals("UE Game", old.find(game).name);
        assertEquals(1, old.size());
        assertEquals(7, old.version);
    }

    @Test
    public void anEntryTheAppCannotUseNeverStopsAGameFromBeingAdded() throws Exception {
        String broken = "{\"id\":\"b\",\"match\":[\"a/b.exe\"],\"profile\":{\"fpsLimit\":{\"a\":1},\"env\":7}}";
        AgvnProfileCatalog list = AgvnProfileCatalog.parse(list(3, broken));
        File game = tmp.newFolder("b");
        assertTrue(new File(game, "a").mkdirs());
        Files.write(new File(game, "a/b.exe").toPath(), new byte[0]);
        assertNull("the game gets automatic settings", list.find(game));
    }

    @Test
    public void theAppsOwnListIsOneAPhoneCouldTakeFromReleases() throws Exception {
        String json = source("src/main/assets/" + AgvnProfileCatalog.ASSET);
        AgvnProfileCatalog own = AgvnProfileCatalog.parse(json);
        assertTrue("catalogVersion", own.version >= 1);
        assertNotNull("the file the maintainer attaches is this one", AgvnProfileList.accept(json, own.version - 1));
        assertTrue(json.getBytes(StandardCharsets.UTF_8).length < AgvnProfileList.LIMIT);
    }

    @Test
    public void theListIsReadOnlyFromThisRepositoryAndOnlyOnThePlayersTap() throws Exception {
        assertEquals("https://github.com/son242537-gif/agvn-player/releases/download/ho-so-game/game-profiles.json",
                AgvnProfileList.URL);
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        String dialogs = source(dir + "AgvnUpdateDialogs.java");
        assertTrue(dialogs.contains("int games = manual && error == null ? profiles(activity) : 0;"));
        assertEquals("one place asks for the list", 2, dialogs.split("AgvnProfileList\\.refresh\\(").length);
        // the check that runs by itself (in the background, and once a day when the app opens) never reads it
        for (String name : new String[] {"AgvnUpdateJob.java", "AgvnUpdateBadge.java", "AgvnUpdateInstall.java"}) {
            assertFalse(name, source(dir + name).contains("AgvnProfileList"));
        }
        String list = source(dir + "AgvnProfileList.java");
        assertTrue("with the updater's own request: nothing about the phone", list.contains("AgvnUpdater.getBytes("));
        assertFalse(list.contains("HttpURLConnection") || list.contains("openConnection"));
        for (String lang : new String[] {"", "-en", "-in", "-th", "-tl", "-zh-rCN"}) {
            String strings = source("src/main/res/values" + lang + "/agvn_strings.xml");
            int at = strings.indexOf("name=\"agvn_profiles_updated\"");
            assertTrue(lang, at > 0 && strings.substring(at, strings.indexOf('\n', at)).contains("%1$d"));
        }
    }
}
