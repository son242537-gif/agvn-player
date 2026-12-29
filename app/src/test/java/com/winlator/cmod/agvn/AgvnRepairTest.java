/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** "Tự sửa lỗi" for what the player reports: the symptoms, their fixes, and going back when a fix did not help. */
public class AgvnRepairTest {
    private static AgvnProblemCatalog catalog;

    @BeforeClass
    public static void load() throws IOException {
        try (Reader in = Files.newBufferedReader(new File("src/main/assets/" + AgvnProblemCatalog.ASSET).toPath(),
                StandardCharsets.UTF_8)) {
            catalog = AgvnProblemCatalog.parse(in);
        }
    }

    @Test
    public void everySymptomHasFixesAndIsOnlyReported() {
        int reported = 0;
        for (AgvnProblemCatalog.Problem p : catalog.all()) {
            if (p.when == null || !p.when.contains("reported")) continue;
            reported++;
            assertTrue(p.id, p.id.startsWith("report-"));
            assertEquals(p.id + ": reported, nothing else", 1, p.when.size());
            assertTrue(p.id + " ends with Gửi nhật ký", p.fixes.get(p.fixes.size() - 1).equals("send-logs"));
            assertFalse(p.id + ": a move to another Wine cannot be put back", p.fixes.contains("wine-old"));
        }
        assertEquals(13, reported);
        // a game that crashed, never started, or ran well: never one of these, whatever it printed
        AgvnEvidence ev = new AgvnEvidence();
        ev.crashed = ev.endedByGame = true;
        ev.lines.add("D3D11: flicker black spots");
        assertFalse(catalog.find(ev).id().startsWith("report-"));
        AgvnEvidence good = new AgvnEvidence();
        good.started = good.playerQuit = true;
        good.seconds = 300;
        assertNull(catalog.find(good));
        List<String> flicker = catalog.byId("report-flicker").fixes;
        assertEquals("cheapest first: async off, then frame sync", Arrays.asList("async-off", "present-sync"),
                flicker.subList(0, 2));
        assertEquals("unity-quality-own", catalog.byId("unity-crash").fixes.get(0));
        // a Godot game: Godot for Android first where it reads the game, then its renderers (Train45, 07/10/2026)
        assertEquals(Arrays.asList("godot-light", "godot-light-renderer", "godot-renderer", "godot-angle"),
                catalog.byId("report-animation").fixes.subList(0, 4));
        assertEquals("godot-light", catalog.byId("report-slow").fixes.get(0));
        // a game with mods that freezes: without them second (Rina, BepInEx, 07/10/2026); before both, for an Electron
        // or NW.js game only, Proton 10 (27/10/2026) and its page in Chạy nhẹ (26/10/2026), then for an RPG Maker or
        // Ren'Py game its own Chạy nhẹ, for a Unity game its garbage collector off (29/12/2026)
        assertEquals(Arrays.asList("wine-new", "page-light", "rgss-light", "easyrpg-light", "renpy-light",
                AgvnUnityGc.FIX, "emulator-stable", "mods-off"), catalog.byId("report-freeze").fixes.subList(0, 8));
        // taps a game takes no notice of: as a real mouse first (Open At Nine, Unity Input System, 08/10/2026)
        assertEquals("raw-mouse", catalog.byId("report-touch").fixes.get(0));
    }

    @Test
    public void aFixThatDidNotHelpGoesBack() {
        Properties state = new Properties();
        state.setProperty(AgvnGoodConfig.HAS_GOOD, "1"); // the doctor's own state stays
        Map<String, String> before = new LinkedHashMap<>();
        before.put("dxwrapperConfig", "version=2.3.1,async=1");
        before.put("envVars", "TU_DEBUG=noconform");
        AgvnRepair.begin(state, "report-flicker", before);
        AgvnRepair.trying(state, new AgvnFixes.Fix("async-off", "Tắt DXVK async", "0"));
        assertEquals("report-flicker", AgvnRepair.symptom(state));
        assertEquals("async-off", AgvnRepair.trying(state));
        assertEquals("Tắt DXVK async", AgvnRepair.label(state));
        assertEquals(before, AgvnRepair.before(state));

        // the same symptom again goes on: what was before stays the settings to go back to
        Map<String, String> changed = new LinkedHashMap<>(before);
        changed.put("dxwrapperConfig", "version=2.3.1,async=0");
        AgvnRepair.begin(state, "report-flicker", changed);
        assertEquals(before, AgvnRepair.before(state));
        AgvnRepair.trying(state, new AgvnFixes.Fix("present-sync", "Bật Đồng bộ khung hình", "1"));
        assertEquals(Arrays.asList("async-off", "present-sync"),
                Arrays.asList(AgvnRepair.tried(state).toArray(new String[0])));

        // another symptom starts afresh, from the settings as they are then
        AgvnRepair.begin(state, "report-artifacts", changed);
        assertEquals(changed, AgvnRepair.before(state));
        assertTrue(AgvnRepair.tried(state).isEmpty());
        assertEquals("", AgvnRepair.trying(state));

        AgvnRepair.clear(state);
        assertEquals("", AgvnRepair.symptom(state));
        assertTrue(AgvnRepair.before(state).isEmpty());
        assertEquals("1", state.getProperty(AgvnGoodConfig.HAS_GOOD));
        assertTrue("Đồ họa's other settings and Unity's own quality go back too",
                AgvnRepair.keys().containsAll(AgvnRepair.MORE_KEYS)
                        && AgvnRepair.keys().contains(AgvnUnityQuality.EXTRA_OWN));
    }

    @Test
    public void aFixIsAskedAboutOnceTheGameRanWithIt() {
        Properties state = new Properties();
        assertTrue("a trial begun before 0.1.27 has no time: asked as before", AgvnRepair.ran(state, ""));
        String oldRun = String.valueOf(System.currentTimeMillis() - 1);
        AgvnRepair.trying(state, new AgvnFixes.Fix("reset", "Về cấu hình gốc", "1"));
        // Isekai NTR Inn, 07/10/2026: "Vẫn còn lỗi" 11 s after the fix was put on, the game still on its old run
        assertFalse(AgvnRepair.ran(state, oldRun));
        assertFalse("never started", AgvnRepair.ran(state, ""));
        assertTrue(AgvnRepair.ran(state, String.valueOf(System.currentTimeMillis() + 1000)));
        AgvnRepair.clear(state);
        assertTrue(state.isEmpty());
    }

    /** Whether a game that ran with {@code runner} (null: a Windows session) had fix {@code id} on. */
    private static boolean ran(String id, String to, String runner) {
        Map<String, String> ran = new LinkedHashMap<>();
        if (runner != null) ran.put(AgvnHtmlGame.EXTRA_RUNNER, runner);
        return AgvnRepairCheck.on(id, to, ran, "dxvk", "version=1.10.3", "version=");
    }

    @Test
    public void aFixTheGameDidNotStartWithIsNotCounted() {
        // Support Pregnancy School, Galaxy M34, 09/10/2026: "Dùng WineD3D" on trial, the game started with DXVK
        String dx = "dxvk+vkd3d", dxConfig = "version=1.10.3,vkd3dLevel=12_1";
        String driver = "vulkanVersion=1.3;version=;syncFrame=0";
        Map<String, String> before = new LinkedHashMap<>();
        before.put("dxwrapperConfig", "version=1.10.3,vkd3dLevel=9_1");
        assertFalse(AgvnRepairCheck.on("wined3d", "wined3d", before, dx, dxConfig, driver));
        Map<String, String> wined3d = new LinkedHashMap<>(before);
        wined3d.put("dxwrapper", "wined3d");
        assertTrue(AgvnRepairCheck.on("wined3d", "wined3d", wined3d, dx, dxConfig, driver));
        assertTrue(AgvnRepairCheck.on("dxvk-back", "dxvk+vkd3d", before, dx, dxConfig, driver));
        assertFalse(AgvnRepairCheck.on("dxvk-back", "dxvk+vkd3d", wined3d, dx, dxConfig, driver));
        // another DXVK: the version it set, still with DXVK
        assertFalse(AgvnRepairCheck.on("dxvk-other", "2.3.1", before, dx, dxConfig, driver));
        Map<String, String> newer = new LinkedHashMap<>();
        newer.put("dxwrapperConfig", "version=2.3.1,vkd3dLevel=9_1");
        assertTrue(AgvnRepairCheck.on("dxvk-other", "2.3.1", newer, dx, dxConfig, driver));
        assertTrue("a trial begun before 0.1.34 has no target",
                AgvnRepairCheck.on("dxvk-other", "", before, dx, dxConfig, driver));
        newer.put("dxwrapper", "wined3d");
        assertFalse(AgvnRepairCheck.on("dxvk-other", "2.3.1", newer, dx, dxConfig, driver));
        // a driver: no version of the game's own is the phone's
        assertTrue(AgvnRepairCheck.on("driver-other", AgvnFixes.SYSTEM, before, dx, dxConfig, driver));
        Map<String, String> turnip = new LinkedHashMap<>();
        turnip.put("graphicsDriverConfig", "vulkanVersion=1.3;version=turnip26.2.0;syncFrame=1");
        assertFalse(AgvnRepairCheck.on("driver-other", AgvnFixes.SYSTEM, turnip, dx, dxConfig, driver));
        assertTrue(AgvnRepairCheck.on("driver-other", "turnip26.2.0", turnip, dx, dxConfig, driver));
        assertTrue("the others count as on", AgvnRepairCheck.on("reset", "", before, dx, dxConfig, driver));

        // "Chạy nhẹ": each fix with the engine it is for; a Windows session's settings name none
        assertFalse("the game ran on Windows", ran("rgss-light", "rgss", null));
        assertFalse(ran("rgss-light", "rgss", "wine"));
        assertTrue(ran("rgss-light", "rgss", "rgss"));
        assertFalse("another engine", ran("rgss-light", "rgss", "easyrpg"));
        assertTrue(ran("easyrpg-light", "easyrpg", "easyrpg"));
        assertTrue(ran(AgvnRenpyWine.LIGHT, "renpy", "renpy"));
        assertFalse(ran("godot-light", "godot", "renpy"));
        assertTrue("its target is the page", ran("page-light", "/sdcard/G/www/index.html", "html"));
        assertFalse(ran("page-light", "/sdcard/G/www/index.html", null));
        assertTrue(ran("run-windows", "wine", null) && ran("run-windows", "wine", "wine"));
        assertFalse(ran("run-windows", "wine", "html"));
        assertTrue(ran("rgss-frameskip", "1", "rgss") && ran("godot-light-renderer", "gl", "godot"));
        assertFalse(ran("rgss-frameskip", "1", null) || ran("godot-light-renderer", "gl", null));
        assertFalse("no engine of \"Chạy nhẹ\" reads a setting of Wine's", ran("audio-other", "alsa", "rgss"));
        assertTrue(ran("audio-other", "alsa", null) && ran("quality-down", "LOW", "renpy"));

        // let go: no fix on trial, that one not counted as tried; the report goes on from the same settings before
        Properties state = new Properties();
        AgvnRepair.begin(state, "report-black", before);
        AgvnRepair.trying(state, new AgvnFixes.Fix("dxvk-other", "Đổi DXVK sang bản 2.3.1", "2.3.1"));
        AgvnRepair.trying(state, new AgvnFixes.Fix("wined3d", "Dùng WineD3D thay DXVK", "wined3d"));
        assertEquals("wined3d", state.getProperty(AgvnRepair.TO));
        assertEquals("Dùng WineD3D thay DXVK", AgvnRepairCheck.letGo(state));
        assertEquals("", AgvnRepair.trying(state));
        assertEquals(Collections.singleton("dxvk-other"), AgvnRepair.tried(state));
        assertNull(state.getProperty(AgvnRepair.TO));
        assertEquals("report-black", AgvnRepair.symptom(state));
        assertEquals(before, AgvnRepair.before(state));
    }

    @Test
    public void aSessionTheAppStoppedIsKnown() {
        AgvnSessionTrack.start(1000);
        long now = System.nanoTime();
        assertFalse(AgvnSessionTrack.stopped(now));
        assertTrue(AgvnGamePause.pause(now));
        assertTrue("a stop going on counts", AgvnSessionTrack.stopped(now + 1_000_000_000L));
        AgvnGamePause.resume(now + 30_000_000_000L);
        assertTrue(AgvnSessionTrack.stopped(now + 31_000_000_000L));
        AgvnSessionTrack.start(2000); // the next game: the stops before it do not count
        assertFalse(AgvnSessionTrack.stopped(System.nanoTime()));
    }

    @Test
    public void aFixTheGameClosedWithTooSoonGoesBackTried() {
        // Av Director Life, vivo V2405A (Mali-G925), 15/10/2026: "Đổi DXVK sang bản 2.3.1", tried for a black screen;
        // Unreal's box after 30 s at every start, OK, and Wine ended with 0: the bar never asked about it
        AgvnEvidence box = new AgvnEvidence();
        box.started = box.endedByGame = true;
        box.seconds = 30;
        assertTrue(AgvnRepairEnd.endedTooSoon(box, false));
        AgvnEvidence crash = new AgvnEvidence();
        crash.crashed = true;
        crash.seconds = 12;
        assertTrue(AgvnRepairEnd.endedTooSoon(crash, false));
        box.seconds = AgvnEvidence.GOOD_AFTER_S; // a minute in: the bar could ask
        assertFalse(AgvnRepairEnd.endedTooSoon(box, false));
        AgvnEvidence quit = new AgvnEvidence();
        quit.started = quit.playerQuit = true;
        quit.seconds = 20;
        assertFalse("the player quit: asked about as before", AgvnRepairEnd.endedTooSoon(quit, false));
        AgvnEvidence left = new AgvnEvidence();
        left.started = left.endedByGame = left.stopped = true;
        left.seconds = 42;
        assertFalse("Rj01608199, 16/10/2026: it died at the return to the app, 28 of its 42 s stopped",
                AgvnRepairEnd.endedTooSoon(left, false));

        // the trial stops, the fix stays tried, and the report goes on from the same settings before
        Map<String, String> before = new LinkedHashMap<>();
        before.put("dxwrapperConfig", "version=1.10.3");
        Properties state = new Properties();
        AgvnRepair.begin(state, "report-black", before);
        AgvnRepair.trying(state, new AgvnFixes.Fix("dxvk-other", "Đổi DXVK sang bản 2.3.1", "2.3.1"));
        AgvnRepair.stopTrying(state);
        assertEquals("", AgvnRepair.trying(state));
        assertEquals("", AgvnRepair.label(state));
        assertNull(state.getProperty(AgvnRepair.AT));
        assertNull(state.getProperty(AgvnRepair.TO));
        assertEquals(Collections.singleton("dxvk-other"), AgvnRepair.tried(state));
        assertEquals("report-black", AgvnRepair.symptom(state));
        assertEquals(before, AgvnRepair.before(state));

        // the library shows the report again, saying which fix went back and when
        Map<String, String> own = new LinkedHashMap<>();
        own.put("engine", "UNREAL");
        Map<String, String> params = AgvnRepairEnd.params(own, "Đổi DXVK sang bản 2.3.1", 30);
        assertEquals("Đổi DXVK sang bản 2.3.1", params.get(AgvnRepairEnd.UNDONE));
        assertEquals("30", params.get(AgvnRepairEnd.AFTER));
        assertEquals("UNREAL", params.get("engine"));
        assertEquals(1, own.size());
        assertEquals("30", catalog.finding("report-black", params).params.get(AgvnRepairEnd.AFTER));

        // DXVK back to 1.10.3 (dxvk-old, for dxvk-view) is on when the game ran 1.10.3
        String dx = "dxvk+vkd3d", dxConfig = "version=2.3.1", driver = "vulkanVersion=1.3;version=";
        assertTrue(AgvnRepairCheck.on("dxvk-old", "1.10.3", before, dx, dxConfig, driver));
        Map<String, String> newer = new LinkedHashMap<>();
        newer.put("dxwrapperConfig", "version=2.3.1");
        assertFalse(AgvnRepairCheck.on("dxvk-old", "1.10.3", newer, dx, dxConfig, driver));
    }

    @Test
    public void turnipFlagsAndOtherSettings() {
        assertEquals("TU_DEBUG=noconform,nolrz", AgvnRepairFixes.withTuFlag("", "noconform", "nolrz"));
        assertEquals("TU_DEBUG=gmem,noubwc", AgvnRepairFixes.withTuFlag("TU_DEBUG=gmem", "noconform", "noubwc"));
        assertEquals("once", "TU_DEBUG=nolrz", AgvnRepairFixes.withTuFlag("TU_DEBUG=nolrz", "", "nolrz"));
        assertEquals("sysmem replaces gmem, other flags stay", "TU_DEBUG=noconform,sysmem",
                AgvnFixEdits.withRenderMode("TU_DEBUG=noconform,gmem", "", "sysmem"));
        assertEquals(AgvnRepairFixes.ALSA, AgvnRepairFixes.otherAudio("pulse-audio-gn"));
        assertEquals(AgvnRepairFixes.ALSA, AgvnRepairFixes.otherAudio("pulseaudio"));
        assertEquals(AgvnRepairFixes.PULSE, AgvnRepairFixes.otherAudio("alsa"));
        for (String id : AgvnRepairFixes.IDS) {
            boolean used = false;
            for (AgvnProblemCatalog.Problem p : catalog.all()) used |= p.fixes.contains(id);
            assertTrue(id + " is a fix of some problem", used);
        }
    }

    @Test
    public void leavingByTheGamesOwnExitIsNoFailedTrial() {
        // a fix on trial, a look at the game, out by its Exit menu after 20 s: the fix went back as tried and not
        // helping (audit of 20/11/2026). The exit code agvn-winhandler.exe tells says it was no crash
        AgvnEvidence exit = new AgvnEvidence();
        exit.started = exit.endedByGame = exit.exitKnown = true;
        exit.seconds = 20;
        assertTrue(AgvnRepairEnd.cleanExit(exit));
        assertNull(catalog.find(exit));
        assertFalse(AgvnRepairEnd.endedTooSoon(exit, catalog.find(exit) != null));
        // Av Director Life again: Unreal's box, OK, exit code 0: the box is the problem the catalog finds
        exit.lines.add(AgvnUnrealBox.LINE + "The UE-AVDirectorLife Game has crashed and will close");
        assertTrue(AgvnRepairEnd.endedTooSoon(exit, catalog.find(exit) != null));
        exit.lines.clear();
        exit.exitCrash = true; // 0xC0000005 and no line in Wine's log
        assertTrue(AgvnRepairEnd.endedTooSoon(exit, false));
        exit.exitCrash = exit.exitKnown = false; // Wine went without telling a code
        assertTrue(AgvnRepairEnd.endedTooSoon(exit, false));
        AgvnEvidence never = new AgvnEvidence(); // closed before its window: no clean exit whatever the code
        never.endedByGame = never.exitKnown = true;
        never.seconds = 8;
        assertTrue(AgvnRepairEnd.endedTooSoon(never, false));
    }

    @Test
    public void theSameReportAgainStartsFromTheSettingsAsTheyAreNow() {
        // "Hình chập chờn" reported, a fix tried and gone back; the player then sets a larger screen and no variables in
        // "Cấu hình" and reports it again: "Vẫn còn lỗi" put the first report's settings back (audit of 20/11/2026)
        Map<String, String> before = new LinkedHashMap<>();
        before.put("dxwrapperConfig", "version=2.3.1,async=1");
        before.put("envVars", "TU_DEBUG=noconform");
        Properties state = new Properties();
        AgvnRepair.begin(state, "report-flicker", before);
        AgvnRepair.trying(state, new AgvnFixes.Fix("async-off", "Tắt DXVK async", "0"));
        AgvnRepair.stopTrying(state);
        Map<String, String> edited = new LinkedHashMap<>();
        edited.put("dxwrapperConfig", "version=2.3.1,async=1");
        edited.put("screenSize", "1280x720");
        AgvnRepair.begin(state, "report-flicker", edited);
        assertEquals(edited, AgvnRepair.before(state));
        assertEquals("what was tried stays tried", Collections.singleton("async-off"), AgvnRepair.tried(state));
        assertEquals("report-flicker", AgvnRepair.symptom(state));
    }

    @Test
    public void aTrialBegunBeforeAnUpdateLeavesWhatItDoesNotKnow() {
        Map<String, String> before = new LinkedHashMap<>(); // of an app that did not keep the FEX version
        before.put("dxwrapperConfig", "version=2.3.1");
        Properties state = new Properties();
        AgvnRepair.begin(state, "report-black", before);
        Map<String, String> game = new LinkedHashMap<>();
        game.put("dxwrapperConfig", "version=1.10.3");
        game.put("fexcoreVersion", "2512");
        game.put(AgvnRawMouse.EXTRA, "1");
        AgvnRepair.restore((key, value) -> {
            if (value == null) game.remove(key);
            else game.put(key, value);
        }, AgvnRepair.before(state));
        before.put("fexcoreVersion", "2512");
        assertEquals("a fix's own switch goes, the version stays", before, game);
    }

    @Test
    public void aFixOnTrialGoesBackBeforeAnotherReportStarts() {
        Properties state = new Properties();
        assertFalse(AgvnRepair.otherOnTrial(state, "report-black"));
        AgvnRepair.begin(state, "report-flicker", Collections.emptyMap());
        assertFalse("nothing on trial yet", AgvnRepair.otherOnTrial(state, "report-black"));
        AgvnRepair.trying(state, new AgvnFixes.Fix("async-off", "Tắt DXVK async", "0"));
        // the black-screen bar's "Ren'Py qua ANGLE" over it: "Tắt DXVK async" stayed on the game, never asked about
        assertTrue(AgvnRepair.otherOnTrial(state, "report-black"));
        assertFalse("the same report goes on", AgvnRepair.otherOnTrial(state, "report-flicker"));
        AgvnRepair.stopTrying(state);
        assertFalse(AgvnRepair.otherOnTrial(state, "report-black"));

        // "Chạy bằng Wine mới" on trial and given up before the game started: its move is called off too
        assertEquals(Arrays.asList("agvnMoveTo", "agvnWine10Wanted"), AgvnRepairEnd.moveExtras(AgvnWine10Fix.ID));
        assertTrue("a move another fix asked for stays", AgvnRepairEnd.moveExtras("dxvk-other").isEmpty());
        assertTrue(AgvnRepairEnd.moveExtras("").isEmpty());
    }

    /** The saves of a page game are asked about when a fix that changed the way it runs goes back, as when it came. */
    @Test
    public void theWayBackMovesTheSavesToo() {
        assertEquals("1", AgvnRepairEnd.wayBack("", "wine", "html"));
        assertNull("it has not started since: they are there", AgvnRepairEnd.wayBack("1", "wine", "html"));
        assertNull(AgvnRepairEnd.wayBack("", "html", "html"));
        assertEquals("not asked yet", "1", AgvnRepairEnd.wayBack("1", "html", "html"));
        assertNull("both are Windows", AgvnRepairEnd.wayBack("", "", "wine"));
        assertEquals("1", AgvnRepairEnd.wayBack("", "", "html"));
    }
}
