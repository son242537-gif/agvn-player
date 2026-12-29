/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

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

/** A key set sent to a friend and taken in on another phone; its other name, and away with it. */
public class AgvnKeySetFilesTest {
    /** A set as the controls editor saves it, with all that a key can have. */
    private static final String MINE = "{\"id\":12,\"name\":\"Song Tu\",\"cursorSpeed\":1.5,\"themeColor\":-65536,\"elements\":["
            + "{\"type\":\"BUTTON\",\"shape\":\"ROUND_RECT\",\"bindings\":[\"KEY_Z\",\"NONE\",\"NONE\",\"NONE\"],\"scale\":1.25,\"x\":0.875,"
            + "\"y\":0.5,\"toggleSwitch\":true,\"text\":\"Tua\",\"iconId\":3,\"opacity\":0.4,\"customColor\":-16711936}],"
            + "\"controllers\":[{\"id\":\"pad\",\"name\":\"Pad\",\"controllerBindings\":[]}]}";

    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();
    private File sets, sent;

    @Before
    public void aPhoneWithSets() throws Exception {
        sets = tmp.newFolder("mine", "profiles");
        sent = new File(tmp.getRoot(), "cache/key-sets"); // not there yet
        write(sets, 1, "{\"id\":1,\"name\":\"Virtual Gamepad\",\"cursorSpeed\":1,\"elements\":[]}");
        write(sets, 12, MINE);
        write(sets, 9001, asset(AgvnLayouts.VN));
    }

    private static String asset(String kind) throws Exception {
        return text(new File("src/main/assets/" + AgvnLayouts.assetFor(kind)));
    }

    private static String text(File file) throws Exception {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    private static File write(File dir, int id, String json) throws Exception {
        return Files.write(new File(dir, "controls-" + id + ".icp").toPath(), json.getBytes(StandardCharsets.UTF_8)).toFile();
    }

    private static JsonObject read(File dir, int id) throws Exception {
        return JsonParser.parseString(text(new File(dir, "controls-" + id + ".icp"))).getAsJsonObject();
    }

    private static List<String> names(File dir) {
        List<String> names = new ArrayList<>();
        for (AgvnKeySets.Entry set : AgvnKeySets.list(dir)) names.add(set.name);
        return names;
    }

    @Test
    public void aFriendGetsTheKeysAsTheyAreBesideHisOwnSetOfThatGame() throws Exception {
        File file = AgvnKeySetFiles.forFriend(sets, 12, sent);
        assertEquals("called as the set", new File(sent, "Song Tu.icp"), file);

        File friend = tmp.newFolder("friend", "profiles");
        write(friend, 4, "{\"id\":4,\"name\":\"Song Tu\",\"elements\":[]}");
        write(friend, 5, AgvnKeySetFiles.received(text(file), 5, names(friend)));
        assertEquals("he can tell the two apart", Arrays.asList("Song Tu", "Song Tu (1)"), names(friend));
        JsonObject want = JsonParser.parseString(MINE).getAsJsonObject(), got = read(friend, 5);
        want.addProperty("id", 5);
        want.addProperty("name", "Song Tu (1)");
        assertEquals("every key, its look and the gamepad's buttons", want, got);
        assertEquals("the list of sets reads these first", Arrays.asList("id", "name", "cursorSpeed"),
                new ArrayList<>(got.keySet()).subList(0, 3));
    }

    @Test
    public void aSetMadeInAChayNheGameGoesTheSameWay() throws Exception {
        AgvnLightLayout keys = AgvnLightLayout.parse(AgvnLayouts.RPG, asset(AgvnLayouts.RPG));
        keys.elements.add(AgvnLightLayout.Element.button("F5", "KEY_F5"));
        int id = AgvnKeySets.save(sets, keys.toJson(), "Thám tử", -1);
        String got = AgvnKeySetFiles.received(text(AgvnKeySetFiles.forFriend(sets, id, sent)), 1, Collections.emptyList());
        AgvnLightLayout there = AgvnLightLayout.parse(AgvnLayouts.RPG, got);
        assertEquals(keys.elements.size(), there.elements.size());
        assertEquals("F5", there.elements.get(there.elements.size() - 1).text);
        assertEquals("Thám tử", AgvnKeySets.name(got));
    }

    @Test
    public void agvnsLayoutBecomesTheFriendsOwnSet() throws Exception {
        JsonObject got = JsonParser.parseString(AgvnKeySetFiles.received(
                text(AgvnKeySetFiles.forFriend(sets, 9001, sent)), 2, Collections.emptyList())).getAsJsonObject();
        assertEquals(2, got.get("id").getAsInt());
        assertFalse("no update of the app writes over it", got.has(AgvnControls.VERSION_KEY));
        assertTrue(got.getAsJsonArray("elements").size() > 0);
    }

    @Test
    public void aNameNoFileCanHaveIsStillSent() throws Exception {
        assertTrue(AgvnKeySetFiles.rename(sets, 12, "Re:Zero / phần 2?"));
        File file = AgvnKeySetFiles.forFriend(sets, 12, sent);
        assertEquals("Re_Zero _ phần 2_.icp", file.getName());
        assertEquals("the set keeps its name", "Re:Zero / phần 2?", AgvnKeySets.name(text(file)));
    }

    @Test
    public void aFileWithoutKeysIsNoSet() {
        for (String file : new String[]{null, "", "PK\u0003\u0004", "[]", "{}", "{\"id\":1,\"name\":\"X\"}", "{\"elements\":[]}",
                "{\"name\":\"X\",\"elements\":{}}", "{\"name\":{},\"elements\":[]}"}) {
            assertNull(file, AgvnKeySetFiles.received(file, 7, Collections.emptyList()));
        }
        assertNull("a set that is gone", AgvnKeySetFiles.forFriend(sets, 77, sent));
    }

    @Test
    public void anotherNameChangesNothingElse() throws Exception {
        File file = new File(sets, "controls-12.icp");
        assertTrue(file.setLastModified(1_700_000_000_000L));
        assertTrue(AgvnKeySetFiles.rename(sets, 12, "Song Tu, tay trái"));
        JsonObject want = JsonParser.parseString(MINE).getAsJsonObject();
        want.addProperty("name", "Song Tu, tay trái");
        assertEquals(want, read(sets, 12));
        assertEquals("a \"Chạy nhẹ\" game keeps the keys it made from the set", 1_700_000_000_000L, file.lastModified());

        assertTrue(AgvnKeySetFiles.rename(sets, 12, "Virtual Gamepad"));
        assertEquals(Arrays.asList("Virtual Gamepad", "Virtual Gamepad (1)", "AGVN · Visual novel"), names(sets));
        assertTrue("its own name is free for it", AgvnKeySetFiles.rename(sets, 12, "Virtual Gamepad (1)"));
        assertEquals("Virtual Gamepad (1)", read(sets, 12).get("name").getAsString());

        assertFalse("AGVN's layouts keep theirs", AgvnKeySetFiles.rename(sets, 9001, "X"));
        assertFalse("a set that is gone stays gone", AgvnKeySetFiles.rename(sets, 77, "X"));
        assertEquals(3, sets.list().length);
    }

    /** "Điều khiển" writes the whole set, a new name or another gamepad button alike. */
    @Test
    public void onlyNewKeysMakeASetNewer() throws Exception {
        File file = new File(sets, "controls-12.icp");
        long then = 1_700_000_000_000L;
        assertTrue(file.setLastModified(then));
        JsonObject set = read(sets, 12);
        set.addProperty("name", "Song Tu, tay trái");
        set.remove("controllers");
        assertTrue(AgvnKeySetFiles.write(file, set.toString()));
        assertEquals(set, read(sets, 12));
        assertEquals("a \"Chạy nhẹ\" game keeps the keys it made from the set", then, file.lastModified());

        set.getAsJsonArray("elements").get(0).getAsJsonObject().addProperty("x", 0.5);
        assertTrue(AgvnKeySetFiles.write(file, set.toString()));
        assertNotEquals("the player wants these in the game", then, file.lastModified());

        File fresh = new File(sets, "controls-13.icp");
        assertTrue(AgvnKeySetFiles.write(fresh, set.toString()));
        assertTrue(fresh.lastModified() > then);
        String profile = text(new File("src/main/java/com/winlator/cmod/inputcontrols/ControlsProfile.java"));
        assertTrue("every save of \"Điều khiển\" goes this way", profile.contains("AgvnKeySetFiles.write(file")
                && !profile.contains("FileUtils.writeString("));
    }

    @Test
    public void aGameWhoseSetIsGoneIsGivenAnother() throws Exception {
        assertFalse(AgvnKeySetFiles.gone(sets, "12"));
        AgvnKeySetFiles.delete(sets, 12);
        assertTrue(AgvnKeySetFiles.gone(sets, "12"));
        AgvnKeySetFiles.delete(sets, 9001);
        assertFalse("AGVN's layouts stay", AgvnKeySetFiles.gone(sets, "9001"));
        for (String none : new String[]{null, "", "0", "x"}) assertFalse("nothing was picked", AgvnKeySetFiles.gone(sets, none));
    }

    /** A game knows its set by the number alone: a new set with it would be that game's keys, to change for both. */
    @Test
    public void theNumberOfADeletedSetIsNeverGivenAgain() throws Exception {
        int gameB = AgvnKeySets.save(sets, MINE, "Game B", -1);
        AgvnKeySetFiles.delete(sets, gameB); // [⋮] in game A
        int gameA = AgvnKeySets.save(sets, MINE, "Game A", -1);
        assertNotEquals(gameB, gameA);
        assertTrue("game B is given AGVN's keys", AgvnKeySetFiles.gone(sets, String.valueOf(gameB)));

        AgvnKeySetFiles.delete(sets, gameA);
        AgvnKeySetFiles.delete(sets, 12); // an older one: the highest number stays the one to go on from
        assertEquals(gameA + 1, AgvnKeySetFiles.nextId(sets));
        AgvnKeySetFiles.goes(sets, 9001); // "Điều khiển" deletes AGVN's layouts too: they come back as they were
        assertEquals(gameA + 1, AgvnKeySetFiles.nextId(sets));
        for (String file : sets.list()) assertTrue("the app reads every file here as a set: " + file, file.startsWith("controls-"));
    }

    /** "Điều khiển", [✎] and a game that brings its own keys: a number from anywhere else could be a deleted set's. */
    @Test
    public void everyNewSetAsksForItsNumber() throws Exception {
        String app = "src/main/java/com/winlator/cmod/", manager = text(new File(app + "inputcontrols/InputControlsManager.java"));
        assertFalse("Winlator's own count forgets the deleted ones", manager.contains("maxProfileId"));
        assertTrue(manager.contains("AgvnKeySetFiles.nextId(") && manager.contains("AgvnKeySetFiles.goes("));
        for (String maker : new String[]{"AgvnControlsFork", "AgvnProfileControls", "AgvnKeySets"})
            assertTrue(maker, text(new File(app + "agvn/" + maker + ".java")).contains("AgvnKeySetFiles.nextId("));
    }
}
