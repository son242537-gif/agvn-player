/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnGoodConfigTest.goBack;
import static com.winlator.cmod.agvn.AgvnGoodConfigTest.settings;
import static com.winlator.cmod.agvn.AgvnGoodConfigTest.snapshot;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** "Tự sửa lỗi" keeps and gives back every setting the game's settings screen writes, the player's own keys apart. */
public class AgvnSettingsKeptTest {
    private static final String SRC = "src/main/java/com/winlator/cmod/";
    /** The one part of the screen a game does not run with: going back would turn off backups asked for since. */
    private static final List<String> BACKUPS = Arrays.asList("gameSavesEnabled", "autoSaveBackup");

    private static String read(String file) throws Exception {
        return new String(Files.readAllBytes(new File(SRC + file).toPath()), StandardCharsets.UTF_8);
    }

    private static Set<String> find(String text, String regex) {
        Set<String> found = new TreeSet<>();
        for (Matcher m = Pattern.compile(regex).matcher(text); m.find(); ) found.add(m.group(1).trim());
        return found;
    }

    /** The one text {@code regex} finds in {@code file}: how a setting is written there. */
    private static String one(String file, String regex) throws Exception {
        Set<String> found = find(read(file), regex);
        assertEquals(file + ": " + regex, 1, found.size());
        return found.iterator().next();
    }

    /** What the settings screen writes on the game: by name, by a constant, and by the setters it calls. */
    private static Set<String> written() throws Exception {
        String screen = read("ui/shortcut/ShortcutEditorV2.kt");
        Set<String> keys = new TreeSet<>();
        for (String arg : find(screen, "\\b(?:putExtra|extra)\\(([^,)]*)")) {
            if (arg.startsWith("\"")) keys.add(arg.replace("\"", ""));
            else if (arg.startsWith("com.winlator.cmod.agvn.")) {
                String[] name = arg.substring("com.winlator.cmod.agvn.".length()).split("\\.");
                keys.add(one("agvn/" + name[0] + ".java", "\\b" + name[1] + " = \"(\\w+)\""));
            } else assertTrue("a setting written in a new way: " + arg, arg.equals("key") || arg.equals("key: String"));
        }
        keys.remove("container_id"); // of the intent that opens the environment
        for (String set : find(screen, "shortcut\\.(set\\w+)\\("))
            keys.add(one("container/Shortcut.java", "void " + set + "\\([^)]*\\)\\s*\\{\\s*putExtra\\(\"(\\w+)\""));
        assertEquals(new TreeSet<>(Arrays.asList("setEnabled", "setAutoBackupEnabled")),
                find(screen, "GameSaveManager\\.(set\\w+)\\("));
        keys.addAll(find(read("core/GameSaveManager.java"), "String EXTRA_\\w+ = \"(\\w+)\""));
        return keys;
    }

    @Test
    public void everySettingOfTheGamesScreenIsKept() throws Exception {
        Set<String> written = written();
        assertTrue("" + written, written.size() >= 47 && written.containsAll(Arrays.asList("screenSize", "graphicsDriver",
                "disableMouse", "surfaceFormat", AgvnLayouts.EXTRA_AUTO, "gameSavesEnabled", "autoSaveBackup")));
        Set<String> lost = new TreeSet<>(written);
        lost.removeAll(AgvnReimport.PLAYER);
        assertEquals("a game added again loses it", Collections.emptySet(), lost);
        lost = new TreeSet<>(written);
        lost.removeAll(BACKUPS);
        assertTrue("a trial undone gives it back", AgvnRepair.keys().containsAll(lost));
        lost.removeAll(AgvnGoodConfig.KEYS);
        lost.removeAll(AgvnGoodConfig.IN_GAME);
        assertEquals("new on the settings screen: last in AgvnGoodConfig.KEYS", Collections.emptySet(), lost);
    }

    @Test
    public void eachOneGoesBackAndStaysWhenNotKnown() {
        List<String> keys = AgvnGoodConfig.KEYS, added = keys.subList(keys.indexOf("fexcoreVersion"), keys.size());
        assertTrue(added.containsAll(Arrays.asList("disableMouse", "simTouchScreen", "startupSelection", "midiSoundFont")));
        for (String key : added) for (String ran : new String[]{"", "1"}) {
            Map<String, String> game = settings("screenSize", "854x480");
            Properties old = new Properties(), state = new Properties();
            AgvnGoodConfig.setGood(old, new LinkedHashMap<>(game)); // as an app without this setting kept it
            if (!ran.isEmpty()) game.put(key, ran);
            AgvnGoodConfig.setGood(state, snapshot(game));
            Map<String, String> good = new LinkedHashMap<>(game);

            game.put(key, "2"); // the player's change, and the game fails
            assertTrue(key, AgvnGoodConfig.changedByPlayer(old, snapshot(game)).isEmpty());
            assertFalse(key, goBack(old, game));
            assertEquals(key, "2", game.get(key));
            assertEquals(Collections.singletonList(key), AgvnGoodConfig.changedByPlayer(state, snapshot(game)));
            assertTrue(key, goBack(state, game));
            assertEquals(key, good, game);
        }
    }

    /** DInput tried and XInput picked again: the screen wrote both on the game, though it runs as it did before. */
    @Test
    public void aSwitchSetBackIsNoChange() {
        Map<String, String> env = settings("inputType", "4", "exclusiveXInput", "1", "syncCpuTopology", "0");
        Map<String, String> game = settings("screenSize", "854x480");
        Properties state = new Properties(), old = new Properties();
        AgvnGoodConfig.setGood(old, new LinkedHashMap<>(game)); // as an app without these settings kept it
        AgvnGoodConfig.setGood(state, snapshot(game));
        game.putAll(env);
        assertEquals(Collections.emptyList(), changedAsRun(state, game, env));
        game.put("inputType", "8"); // DInput left on
        assertEquals(Collections.singletonList("inputType"), changedAsRun(state, game, env));
        assertEquals("not known", Collections.emptyList(), changedAsRun(old, game, env));

        // it ran well with DInput: XInput is a change, the environment's as well as the game's own
        AgvnGoodConfig.setGood(state, snapshot(game));
        for (String xinput : new String[]{"", "4"}) {
            game.put("inputType", xinput);
            assertEquals(Collections.singletonList("inputType"), changedAsRun(state, game, env));
        }
    }

    private static List<String> changedAsRun(Properties state, Map<String, String> game, Map<String, String> env) {
        return AgvnGoodConfig.changed(AgvnGoodConfig.asRun(AgvnGoodConfig.good(state), env),
                AgvnGoodConfig.asRun(snapshot(game), env));
    }

    @Test
    public void whatAGameRunsWithWithoutItsOwnSettingIsKnown() throws Exception {
        String config = read("agvn/AgvnGoodConfig.java");
        Set<String> given = find(config.substring(config.indexOf("asRun(Map<String, String> kept, Container c)"),
                config.indexOf("return asRun(kept, env);")), "\"([a-z]\\w+)\"");
        given.add("midiSoundFont"); // "" there is a choice of the player's: off
        List<String> keys = AgvnGoodConfig.KEYS;
        assertEquals("new on the settings screen: its environment's value in AgvnGoodConfig.asRun",
                new TreeSet<>(keys.subList(keys.indexOf("fexcoreVersion"), keys.size())), given);
        for (String user : new String[]{"AgvnDoctor", "AgvnFixes", "AgvnGameTwin"})
            assertTrue(user, read("agvn/" + user + ".java").contains("AgvnGoodConfig.asRun("));
    }

    @Test
    public void theKeysAndTheHudAreNoChangeAndGoBackWithTheRest() throws Exception {
        Map<String, String> game = settings("screenSize", "854x480", "controlsProfile", "9001", "agvnControlsAuto", "1");
        Properties state = new Properties(); // the player took these keys during the session that went well
        AgvnGoodConfig.setGood(state, AgvnGoodConfig.asLeft(
                snapshot(settings("screenSize", "854x480", "controlsProfile", "0")), snapshot(game)));
        assertTrue(read("agvn/AgvnDoctor.java").contains(
                "AgvnGoodConfig.setGood(state, AgvnGoodConfig.asLeft(now, AgvnGoodConfig.snapshot(s)));"));
        Map<String, String> good = new LinkedHashMap<>(game);

        game.put("controlsProfile", "9004");
        game.remove("agvnControlsAuto");
        game.put("hudMode", "1");
        assertTrue("no game fails for its keys", AgvnGoodConfig.changedByPlayer(state, snapshot(game)).isEmpty());
        game.put("disableMouse", "1");
        assertTrue(goBack(state, game));
        assertEquals(good, game);

        // keys edited since are the game's own copy: they stay
        game.putAll(settings("controlsProfile", "57", "agvnControlsOwn", "57", "hudMode", "1", "disableMouse", "1"));
        game.remove("agvnControlsAuto");
        assertTrue(goBack(state, game));
        assertEquals(settings("screenSize", "854x480", "controlsProfile", "57", "agvnControlsOwn", "57"), game);
    }

    @Test
    public void keysPickedDuringATrialStay() {
        Properties state = new Properties();
        AgvnRepair.begin(state, "report-touch", snapshot(settings("controlsProfile", "9001", "enableRelativeMouse", "1")));
        AgvnRepair.trying(state, new AgvnFixes.Fix("reset", "Về cấu hình gốc của AGVN", null));
        assertEquals("1", AgvnRepairEnd.goingBack(state).get("enableRelativeMouse"));
        assertEquals("the game had none", "", AgvnRepairEnd.goingBack(state).get("disableMouse"));
        assertFalse("the player's, picked meanwhile or not", AgvnRepairEnd.goingBack(state).containsKey("controlsProfile"));
        AgvnRepair.trying(state, new AgvnFixes.Fix("restore-good", "Dùng lại cấu hình đã chạy được", null));
        assertEquals("that fix set them itself", "9001", AgvnRepairEnd.goingBack(state).get("controlsProfile"));
    }

    @Test
    public void theOtherEntrysKeysAreItsOwn() {
        Map<String, String> taken = AgvnGameTwin.taken(snapshot(settings("screenSize", "854x480", "disableMouse", "1",
                "controlsProfile", "57", "agvnControlsOwn", "57", "hudMode", "1")));
        assertEquals("1", taken.get("disableMouse"));
        assertEquals("", taken.get("fexcoreVersion"));
        for (String key : AgvnGoodConfig.IN_GAME) assertFalse(key, AgvnGoodConfig.knows(taken, key));
    }

    @Test
    public void theOriginalSettingsHoldTheImportsTouch() throws Exception {
        String reset = read("agvn/AgvnFixApply.java");
        int cleared = reset.indexOf("for (String key : AgvnGoodConfig.KEYS) s.putExtra(key, null);");
        int given = reset.indexOf("s.putExtra(\"simTouchScreen\", p.isSimulatedTouchscreen() ? \"1\" : \"0\");");
        assertTrue(cleared > 0 && given > cleared);
    }
}
