/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** What the library keeps of a game's folder follows the folder; what is of other games stays. */
public class AgvnFollowGamesTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File download, agvn;

    @Before
    public void folders() throws Exception {
        download = tmp.newFolder("Download");
        agvn = tmp.newFolder("AGVN");
    }

    private static List<String> card(String program, File gameDir) {
        return Arrays.asList("[Desktop Entry]", "Name=Hoa", "Exec=env WINEPREFIX=\"/home/xuser/.wine\" wine " + program,
                "Type=Application", "", "[Extra Data]", "agvnGameDir=" + gameDir.getPath(),
                "customCoverArtPath=" + new File(gameDir, "bìa.png").getPath(), "agvnProfilePath=" + new File(gameDir.getParentFile(), "Hoa 2/x.json").getPath(),
                "envVars=A=1 B=2", "fpsLimit=30");
    }

    @Test
    public void theCardOfAMovedGameStartsItWhereItIs() throws Exception {
        File from = new File(download, "Hoa"), to = new File(agvn, "Hoa");
        // unescape takes the backslashes of this PC's paths for escapes: a card has a phone's path
        String exe = "/storage/emulated/0/Download/Hoa/bin/Hoa.exe";
        List<String> now = AgvnFollowGames.card(card("\"" + exe + "\" -windowed", from), from, to, program -> {
            assertEquals("\"" + exe + "\" -windowed", program);
            return new File(from, "bin/Hoa.exe").getPath();
        });
        String extras = to.getAbsolutePath();
        assertEquals("Exec=env WINEPREFIX=\"/home/xuser/.wine\" wine \"" + new File(to, "bin/Hoa.exe").getAbsolutePath() + "\" -windowed", now.get(2));
        assertEquals("agvnGameDir=" + extras, now.get(6));
        assertEquals("customCoverArtPath=" + new File(to, "bìa.png").getAbsolutePath(), now.get(7));
        assertEquals("a longer name is another folder", card("x", from).get(8), now.get(8));
        assertEquals("envVars=A=1 B=2", now.get(9));
        assertEquals(11, now.size());
    }

    @Test
    public void theFolderAboveMayBeTheOneMoved() throws Exception {
        List<String> now = AgvnFollowGames.card(card("\"D:\\\\Hoa\\\\Hoa.exe\"", new File(download, "Hoa")), download, new File(agvn, "tải về"),
                program -> new File(download, "Hoa/Hoa.exe").getPath());
        assertTrue("written as the app does now, whatever the old card had", now.get(2).endsWith("wine \"" + new File(agvn, "tải về/Hoa/Hoa.exe").getAbsolutePath() + "\""));
        assertEquals("agvnGameDir=" + new File(agvn, "tải về/Hoa").getAbsolutePath(), now.get(6));
    }

    @Test
    public void otherCardsAreLeftAlone() throws Exception {
        File other = new File(download, "Hoa 2");
        assertNull(AgvnFollowGames.card(card("\"C:\\\\Game\\\\Hoa.exe\"", other), new File(download, "Hoa"), new File(agvn, "Hoa"), program -> null));
        assertNull(AgvnFollowGames.path("30", download, agvn));
        assertNull(AgvnFollowGames.path("", download, agvn));
        assertNull(AgvnFollowGames.path(other.getPath(), new File(download, "Hoa"), agvn));
    }

    @Test
    public void savedSettingsAreFoundForTheNewFolder() throws Exception {
        File root = tmp.newFolder("game-configs"), from = new File(download, "Hoa"), to = new File(agvn, "Hoa mới"), other = new File(download, "Lan");
        Map<String, String> settings = new java.util.HashMap<>();
        String key = AgvnReimport.PLAYER.iterator().next();
        settings.put(key, "chọn");
        for (File dir : new File[]{from, other})
            assertTrue(AgvnSavedConfig.save(root, k -> settings.getOrDefault(k, ""), dir, "Hoa.exe"));
        AgvnSavedConfig.moved(root, from, to);
        assertEquals("chọn", AgvnSavedConfig.load(root, to, "Hoa.exe").get(key));
        assertEquals("chọn", AgvnSavedConfig.load(root, other, "Hoa.exe").get(key));
        assertTrue(AgvnSavedConfig.load(root, from, "Hoa.exe").isEmpty());
        assertEquals(2, root.list().length);
        AgvnSavedConfig.moved(new File(root, "not there"), from, to);
    }

    @Test
    public void aNameTypedNeverReplacesAnotherFile() throws Exception {
        File game = new File(agvn, "Hoa");
        assertTrue(game.mkdir());
        AgvnUnpackFixtures.write(new File(agvn, "Lan"), new byte[1]);
        assertTrue(AgvnFileMove.free(game, "Hoa 2"));
        assertTrue("its own", AgvnFileMove.free(game, "Hoa"));
        assertFalse("another's", AgvnFileMove.free(game, "Lan"));
        for (String none : new String[]{"", "  ", ".", "..", "../Hoa", "a/b"}) assertFalse(none, AgvnFileMove.free(game, none));
    }

    @Test
    public void aRenamedWebGameKeepsItsSaves() throws Exception {
        File one = new File(download, "Hoa"), two = new File(download, "Hoa VN"), three = new File(agvn, "Hoa 3");
        AgvnUnpackFixtures.write(new File(one, "www/index.html"), new byte[1]);
        String host = AgvnHtmlGame.hostFor(tmp.getRoot(), new File(one, "www/index.html"));
        assertTrue(one.renameTo(two));
        AgvnPageName.follow(new File(two, "www/index.html"), one, two);
        assertEquals(host, AgvnHtmlGame.hostFor(tmp.getRoot(), new File(two, "www/index.html")));
        assertTrue("again, moved and renamed", two.renameTo(three));
        AgvnPageName.follow(new File(three, "www/index.html"), two, three);
        assertEquals(host, AgvnHtmlGame.hostFor(tmp.getRoot(), new File(three, "www/index.html")));

        File copy = new File(agvn, "Lan"); // of the folder, called otherwise with another file manager
        AgvnUnpackFixtures.write(new File(copy, "index.html"), new byte[1]);
        java.nio.file.Files.copy(new File(three, AgvnPageName.FILE).toPath(), new File(copy, AgvnPageName.FILE).toPath());
        assertEquals("Lan", AgvnPageName.of(copy));

        File above = new File(tmp.getRoot(), "Games"); // only the folder above is renamed
        assertTrue(agvn.renameTo(above));
        AgvnPageName.follow(new File(above, "Hoa 3/www/index.html"), agvn, above);
        assertEquals(host, AgvnHtmlGame.hostFor(tmp.getRoot(), new File(above, "Hoa 3/www/index.html")));

        File back = new File(above, "Hoa");
        assertTrue(new File(above, "Hoa 3").renameTo(back));
        AgvnPageName.follow(new File(back, "www/index.html"), new File(above, "Hoa 3"), back);
        assertEquals(host, AgvnHtmlGame.hostFor(tmp.getRoot(), new File(back, "www/index.html")));
        assertFalse("called as at first: nothing to say", new File(back, AgvnPageName.FILE).exists());
    }

    @Test
    public void aGamePutWhereARenamedOneWasHasSavesOfItsOwn() throws Exception {
        File player = tmp.newFolder("AGVN-Player"), one = new File(download, "game"), two = new File(download, "Hoa");
        AgvnUnpackFixtures.write(new File(one, "index.html"), new byte[1]);
        assertEquals("game", AgvnGameIds.choose(player, one));
        String host = AgvnHtmlGame.hostFor(player, new File(one, "index.html"));
        File saves = AgvnRenpyGame.publicDir(player, one);
        assertTrue(one.renameTo(two));
        AgvnPageName.follow(new File(two, "index.html"), one, two);
        AgvnGameIds.moved(player, one, two, java.util.Collections.singleton(two));
        assertEquals(host, AgvnHtmlGame.hostFor(player, new File(two, "index.html")));
        assertEquals("a Ren'Py 7 game's too", saves, AgvnRenpyGame.publicDir(player, two));

        AgvnUnpackFixtures.write(new File(one, "index.html"), new byte[1]); // another archive that unpacks to "game"
        String second = AgvnGameIds.choose(player, one);
        assertTrue(second, second.startsWith("game-"));
        assertEquals("the renamed one added again", "game", AgvnGameIds.choose(player, two));

        File three = new File(agvn, "game 2"); // one with a name of its own, moved
        assertTrue(one.renameTo(three));
        AgvnPageName.follow(new File(three, "index.html"), one, three);
        AgvnGameIds.moved(player, one, three, java.util.Collections.singleton(three));
        assertEquals(second, AgvnGameIds.of(player, three));
    }

    @Test
    public void aNameThatLeadsOutOfTheFolderIsNotTaken() throws Exception {
        File game = new File(download, "Hoa");
        for (String name : new String[]{"../../x", "..", ".", "a/b", "a\\b", ""}) {
            AgvnUnpackFixtures.write(new File(game, AgvnPageName.FILE), (name + "\nHoa").getBytes("UTF-8"));
            assertEquals(name, "Hoa", AgvnPageName.of(game));
        }
    }
}
