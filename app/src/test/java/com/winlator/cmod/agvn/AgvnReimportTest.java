/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** A game added again keeps what the player set (maintainer's report, 01/12/2026). */
public class AgvnReimportTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** A former entry: the player's driver options, screen, Đồ họa, keys, an added argument; DXVK as the profile gave. */
    private File entry() throws Exception {
        File f = tmp.newFile("Kameko.desktop");
        Files.write(f.toPath(), ("[Desktop Entry]\nName=Kameko\nExec=env WINEPREFIX=x wine \"y\"\nType=Application\n\n"
                + "[Extra Data]\nscreenSize=1600x900\ngraphicsDriverConfig=version=turnip26.2.0;disablePresentWait=1\n"
                + "dxwrapperConfig=version=2.3.1,async=0\naudioDriver=pulseaudio\nagvnQuality=HIGH\ncontrolsProfile=7\n"
                + "execArgs=-screen-fullscreen 0 -popupwindow\nagvnProfileArgs=-screen-fullscreen 0\n"
                + "nativeFpsLimit=30\nagvnEngine=UNITY\nagvnGameDir=/storage/emulated/0/AGVN/KAMEKO\n"
                + "uuid=abc\n").getBytes(StandardCharsets.UTF_8));
        return f;
    }

    @Test
    public void theEntrysExtrasAsWritten() throws Exception {
        Map<String, String> old = AgvnReimport.extras(entry());
        assertEquals("version=turnip26.2.0;disablePresentWait=1", old.get("graphicsDriverConfig"));
        assertEquals("-screen-fullscreen 0 -popupwindow", old.get("execArgs"));
        assertFalse("the [Desktop Entry] lines are not extras", old.containsKey("Name"));
        assertTrue(AgvnReimport.extras(new File(tmp.getRoot(), "none.desktop")).isEmpty());
    }

    @Test
    public void thePlayersSettingsStay() throws Exception {
        Map<String, String> gave = new HashMap<>();
        gave.put("dxwrapperConfig", "version=2.3.1,async=0");
        gave.put("audioDriver", "alsa");
        Map<String, String> kept = AgvnReimport.kept(AgvnReimport.extras(entry()), gave);
        assertEquals("1600x900", kept.get("screenSize"));
        assertEquals("version=turnip26.2.0;disablePresentWait=1", kept.get("graphicsDriverConfig"));
        assertEquals("HIGH", kept.get(AgvnQuality.EXTRA_QUALITY));
        assertEquals("7", kept.get("controlsProfile"));
        assertEquals("30", kept.get("nativeFpsLimit"));
        assertEquals("with what the profile gave them, so a profile edited since is followed at the next start",
                "-screen-fullscreen 0", kept.get(AgvnProfileArgs.EXTRA));
        assertEquals("the player changed it from the profile's: theirs", "pulseaudio", kept.get("audioDriver"));
        assertFalse("as the profile gave it: the new profile's value stands", kept.containsKey("dxwrapperConfig"));
        assertFalse("the folder's facts are found again", kept.containsKey(AgvnGameImporter.EXTRA_ENGINE));
        assertFalse(kept.containsKey(AgvnGameImporter.EXTRA_GAME_DIR));
        assertFalse("kept as before, by the importer", kept.containsKey("uuid"));
        assertTrue("a new game: nothing", AgvnReimport.kept(Collections.emptyMap(), gave).isEmpty());
    }

    /** A game that ran well as one of no known engine is not given Japanese and other keys by "Đổi file chạy" or "Cập nhật". */
    @Test
    public void whatTheAppLearnedToSeeIsForNewGames() throws Exception {
        GameExeResolver.Engine bgi = GameExeResolver.Engine.BGI, none = GameExeResolver.Engine.UNKNOWN;
        assertEquals(bgi, AgvnReimport.keysOf(null, bgi));
        assertEquals(none, AgvnReimport.keysOf("UNKNOWN", bgi));
        assertEquals(none, AgvnReimport.keysOf("", bgi));
        assertEquals("added since", bgi, AgvnReimport.keysOf("BGI", bgi));
        assertEquals("known before too", GameExeResolver.Engine.RENPY, AgvnReimport.keysOf("UNKNOWN", GameExeResolver.Engine.RENPY));
        AgvnProfile p = AgvnProfile.defaultFor("G");
        for (GameExeResolver.Engine e : new GameExeResolver.Engine[]{bgi, none}) {
            assertEquals(AgvnLocale.JAPANESE, AgvnReimport.locale(null, p, e, "G", "g.exe", "ja"));
            org.junit.Assert.assertNull(AgvnReimport.locale("", p, e, "G", "g.exe", "ja"));
        }
        assertEquals("by its name, as before", AgvnLocale.JAPANESE, AgvnReimport.locale("", p, bgi, "G", "ゆめ.exe", ""));
        assertEquals("as before", AgvnLocale.JAPANESE, AgvnReimport.locale("", p, GameExeResolver.Engine.KIRIKIRI, "G", "g.exe", ""));
        p.locale = "ja_JP";
        assertEquals("the profile's word", AgvnLocale.JAPANESE, AgvnReimport.locale("", p, none, "G", "g.exe", ""));
        String importer = AgvnGamePlaceTest.read("AgvnGameImporter"), dialog = AgvnGamePlaceTest.read("AgvnImportDialog");
        for (String code : new String[]{importer, dialog}) {
            assertTrue(code.contains("AgvnReimport.keysOf("));
            assertTrue(code.contains("AgvnReimport.locale("));
        }
    }

    private static final DeviceTierRules RULES = DeviceTierRules.parse(null);

    /** An Unreal game's entry on a phone of the middle, as the import writes it from {@code p}. */
    private static Map<String, String> imported(AgvnProfile p) {
        Map<String, String> entry = new HashMap<>();
        entry.put(AgvnGameImporter.EXTRA_ENGINE, "UNREAL");
        entry.put(AgvnGameImporter.EXTRA_TIER, "TRUNG_BINH");
        entry.put(AgvnLayouts.EXTRA_AUTO, "1");
        entry.putAll(AgvnReimport.given(entry, p, RULES));
        return entry;
    }

    private static AgvnProfile profile(String entries) throws Exception {
        return AgvnProfile.parse("{\"schemaVersion\":1,\"name\":\"G\"" + entries + "}");
    }

    @Test
    public void aWolfGameAddedAgainGetsTheScreenThatHoldsIt() throws Exception {
        AgvnProfile p = profile("");
        Map<String, String> before = new HashMap<>();
        before.put(AgvnGameImporter.EXTRA_ENGINE, "WOLFRPG");
        before.put(AgvnGameImporter.EXTRA_TIER, "TRUNG_BINH");
        before.put("screenSize", "960x544"); // added before its size was read
        Map<String, String> gave = AgvnReimport.given(before, p, RULES);
        assertEquals("960x544", gave.get("screenSize"));
        assertFalse("the app's, not the player's: the new entry's stands", AgvnReimport.kept(before, gave).containsKey("screenSize"));
        before.put(AgvnKirikiri.EXTRA_GAME_SIZE, "1280x960");
        assertEquals("1808x1024", AgvnReimport.given(before, p, RULES).get("screenSize"));
        before.put(AgvnKirikiri.EXTRA_GAME_SIZE, "960x544");
        assertEquals("the very size of the game holds it", "960x544", AgvnReimport.given(before, p, RULES).get("screenSize"));
    }

    @Test
    public void whatTheFormerProfileGaveFollowsTheNewOne() throws Exception {
        AgvnProfile old = profile(",\"resolution\":\"1280x720\",\"settings\":{\"audioDriver\":\"alsa\"}");
        AgvnProfile now = profile(",\"resolution\":\"960x544\",\"fpsLimit\":60,\"texturePool\":512,\"controls\":\"action\"");
        Map<String, String> entry = imported(old);
        assertEquals("1280x720", entry.get("screenSize"));
        assertEquals("the phone's strength says", "30", entry.get("nativeFpsLimit"));
        assertEquals("9000", entry.get(AgvnLayouts.EXTRA_PROFILE));
        // added again: nothing of it is the player's
        assertTrue(AgvnReimport.kept(entry, AgvnReimport.given(entry, old, RULES)).isEmpty());
        // the list's newer profile, on the entry as it is
        Map<String, String> to = AgvnReimport.changes(entry, AgvnReimport.given(entry, old, RULES), AgvnReimport.given(entry, now, RULES));
        assertEquals("960x544", to.get("screenSize"));
        assertEquals("60", to.get("nativeFpsLimit"));
        assertEquals("512", to.get(AgvnGameImporter.EXTRA_TEXTURE_POOL));
        assertEquals("action", to.get(AgvnLayouts.EXTRA_KIND));
        assertEquals("9004", to.get(AgvnLayouts.EXTRA_PROFILE));
        assertEquals("the new one has none: gone", "", to.get("audioDriver"));
        assertEquals("nothing else", 6, to.size());
    }

    /** A heavy game set up as for a weak phone, on one of the middle: "Cập nhật" gave it 960x544 at 30 FPS again. */
    @Test
    public void theStrengthPickedForOneGameStays() {
        DeviceTier phone = DeviceTier.TRUNG_BINH;
        assertEquals("a new game", phone, AgvnReimport.tier(null, phone));
        assertEquals(DeviceTier.YEU, AgvnReimport.tier(new AgvnLibraryIndex.Existing(null, "G", "", "YEU"), phone));
        assertEquals("an entry the file manager made has none", phone, AgvnReimport.tier(new AgvnLibraryIndex.Existing(null, "G", "", ""), phone));
    }

    /** The mark of the rules it was added by (DeviceTierManager.forGame): a game there before them gets none that way. */
    @Test
    public void aGameThereBeforeStaysOneWhenAddedAgain() {
        Map<String, String> old = new HashMap<>();
        old.put(AgvnGameImporter.EXTRA_TIER, "YEU");
        assertFalse(AgvnReimport.kept(old, Collections.emptyMap()).containsKey(AgvnGameImporter.EXTRA_TIER_RULES));
        old.put(AgvnGameImporter.EXTRA_TIER_RULES, "2");
        assertEquals("2", AgvnReimport.kept(old, Collections.emptyMap()).get(AgvnGameImporter.EXTRA_TIER_RULES));
    }

    @Test
    public void whatThePlayerChangedStaysWithANewProfile() throws Exception {
        AgvnProfile old = profile(",\"resolution\":\"1280x720\",\"settings\":{\"audioDriver\":\"alsa\"}");
        AgvnProfile now = profile(",\"resolution\":\"960x544\",\"fpsLimit\":60,\"controls\":\"action\",\"settings\":{\"audioDriver\":\"pulseaudio\",\"dxwrapper\":\"wined3d\"}");
        Map<String, String> entry = imported(old);
        entry.put("screenSize", "1600x900");
        entry.put("audioDriver", "alsa-reflector");
        entry.put(AgvnLayouts.EXTRA_PROFILE, "9002"); // AGVN's keys for RPGs, picked by the player
        entry.remove(AgvnLayouts.EXTRA_AUTO);
        Map<String, String> gave = AgvnReimport.given(entry, old, RULES);
        Map<String, String> to = AgvnReimport.changes(entry, gave, AgvnReimport.given(entry, now, RULES));
        assertEquals("only what they left alone", "{nativeFpsLimit=60, dxwrapper=wined3d}", new java.util.TreeMap<>(to).descendingMap().toString());
        // added again: the same, and their keys are not taken for AGVN's own pick at the next start
        Map<String, String> kept = AgvnReimport.kept(entry, gave);
        assertEquals("1600x900", kept.get("screenSize"));
        assertEquals("alsa-reflector", kept.get("audioDriver"));
        assertEquals("9002", kept.get(AgvnLayouts.EXTRA_PROFILE));
        assertEquals("", kept.get(AgvnLayouts.EXTRA_AUTO));
        assertFalse(kept.containsKey("nativeFpsLimit"));
    }

    @Test
    public void aDownloadedVersionKeepsWhatItReplaced() {
        Map<String, String> entry = new java.util.HashMap<>();
        entry.put("dxwrapperConfig", "version=" + AgvnDxvk3.DXVK);
        entry.put(AgvnDxvk3.EXTRA_BEFORE, "1.10.3;compute");
        entry.put(AgvnDriverFix.EXTRA_BEFORE, "turnip25.1.0");
        Map<String, String> kept = AgvnReimport.kept(entry, Collections.emptyMap());
        assertEquals("1.10.3;compute", kept.get(AgvnDxvk3.EXTRA_BEFORE));
        assertFalse("its driver is the new entry's", kept.containsKey(AgvnDriverFix.EXTRA_BEFORE));
        assertFalse("a friend is not told", AgvnReimport.PLAYER.contains(AgvnDxvk3.EXTRA_BEFORE));
    }

    @Test
    public void aStepOfDoHoaThePlayerChoseStaysWhole() throws Exception {
        AgvnProfile old = profile(""), now = profile(",\"resolution\":\"1600x900\",\"fpsLimit\":60");
        Map<String, String> entry = imported(old);
        entry.put(AgvnQuality.EXTRA_QUALITY, "MEDIUM"); // the very values their phone's strength gives
        Map<String, String> gave = AgvnReimport.given(entry, old, RULES);
        assertTrue(AgvnReimport.changes(entry, gave, AgvnReimport.given(entry, now, RULES)).isEmpty());
        Map<String, String> kept = AgvnReimport.kept(entry, gave);
        for (String key : new String[]{"screenSize", "nativeFpsLimit", AgvnGameImporter.EXTRA_TEXTURE_POOL, AgvnGameImporter.EXTRA_TIER})
            assertEquals(key, entry.get(key), kept.get(key));
        entry.put(AgvnQuality.EXTRA_QUALITY, "AUTO");
        assertEquals("1600x900", AgvnReimport.changes(entry, AgvnReimport.given(entry, old, RULES),
                AgvnReimport.given(entry, now, RULES)).get("screenSize"));
    }

    @Test
    public void savedForWhenTheGameIsAddedAgain() throws Exception {
        File root = tmp.newFolder("game-configs"), game = tmp.newFolder("KAMEKO");
        Map<String, String> extras = AgvnReimport.extras(entry());
        assertTrue(AgvnSavedConfig.save(root, k -> extras.getOrDefault(k, ""), game, "Kameko.exe"));
        Map<String, String> back = AgvnSavedConfig.load(root, game, "kameko.EXE");
        assertEquals("1600x900", back.get("screenSize"));
        assertEquals("version=turnip26.2.0;disablePresentWait=1", back.get("graphicsDriverConfig"));
        assertFalse("only settings", back.containsKey("uuid") || back.containsKey(AgvnGameImporter.EXTRA_ENGINE));
        assertTrue("another game in that folder now", AgvnSavedConfig.load(root, game, "Other.exe").isEmpty());
        assertTrue("another folder", AgvnSavedConfig.load(root, tmp.newFolder("OTHER"), "Kameko.exe").isEmpty());
    }

    @Test
    public void argumentsNoLongerComeTwiceAfterTheProfileIsSaved() {
        // the profile gave "-screen-fullscreen 0", the player added "-popupwindow" and saved the profile
        String args = "-screen-fullscreen 0 -popupwindow";
        assertEquals("before: the record still said what the old profile gave", "-screen-fullscreen 0 -popupwindow"
                + " -popupwindow", AgvnProfileArgs.apply(args, "-screen-fullscreen 0", args));
        assertEquals("now the record is what the saved profile gives", args, AgvnProfileArgs.apply(args, args, args));
    }
}
