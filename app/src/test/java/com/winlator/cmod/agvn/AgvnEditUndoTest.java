/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** "Hoàn tác" and "Mặc định" of the key editors. */
public class AgvnEditUndoTest {
    private final AgvnEditUndo undo = new AgvnEditUndo();

    private static String asset(String kind) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/assets/" + AgvnLayouts.assetFor(kind)).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void everyChangeIsTakenBackAloneAndTheLastOneFirst() {
        undo.start("a");
        assertNull("nothing was changed", undo.back());
        undo.changed("b");
        undo.changed("b"); // a tap that only picks a key
        undo.changed("c");
        assertFalse(undo.atStart());
        assertEquals("b", undo.back());
        undo.changed("b"); // showing them again is no change
        undo.changed("d");
        assertEquals("b", undo.back());
        assertEquals("a", undo.back());
        assertTrue(undo.atStart());
        assertNull(undo.back());
        undo.changed("b");
        undo.start("x");
        assertNull("the next visit has steps of its own", undo.back());
    }

    @Test
    public void aLongVisitKeepsTheLastSteps() {
        undo.start("0");
        for (int i = 1; i <= 200; i++) undo.changed(String.valueOf(i));
        String back = null;
        for (int i = 0; i < AgvnEditUndo.MOST; i++) back = undo.back();
        assertEquals(String.valueOf(200 - AgvnEditUndo.MOST), back);
        assertNull(undo.back());
        assertFalse("the first ones are gone: the set is still a changed one", undo.atStart());
    }

    /** What the editor of a "Chạy nhẹ" game does with a key moved, one deleted and "Mặc định". */
    @Test
    public void theKeysOfALightGameComeBackAsTheyWere() throws Exception {
        AgvnLightLayout keys = AgvnLightLayout.parse(AgvnLayouts.RPG, asset(AgvnLayouts.RPG));
        String first = keys.toJson();
        undo.start(first);
        keys.elements.get(1).x = 0.123456f;
        keys.elements.get(1).toggle = true;
        undo.changed(keys.toJson());
        String moved = keys.toJson();
        keys.elements.remove(0);
        undo.changed(keys.toJson());
        keys.reset();
        undo.changed(keys.toJson());

        assertTrue(keys.load(undo.back()));
        assertEquals("the arrows deleted, and no \"Mặc định\"", 6, keys.elements.size());
        assertTrue(keys.load(undo.back()));
        assertEquals(moved, keys.toJson());
        assertTrue(keys.load(undo.back()));
        assertEquals(first, keys.toJson());
        assertTrue(undo.atStart());
    }

    @Test
    public void otherKeysLeaveTheRestOfTheSetAlone() throws Exception {
        String mine = "{\"id\":12,\"name\":\"Song Tu\",\"cursorSpeed\":1.5,\"themeColor\":-65536,\"elements\":[],\"controllers\":[{\"id\":\"pad\"}]}";
        JsonObject set = JsonParser.parseString(AgvnKeySets.withKeys(mine, asset(AgvnLayouts.VN))).getAsJsonObject();
        assertEquals(6, set.getAsJsonArray("elements").size());
        assertFalse("still the player's set, which no update writes over", set.has(AgvnControls.VERSION_KEY));
        set.add("elements", new com.google.gson.JsonArray());
        assertEquals(JsonParser.parseString(mine), set);
        assertNull(AgvnKeySets.withKeys(mine, null));
        assertNull(AgvnKeySets.withKeys(null, mine));
        assertNull(AgvnKeySets.withKeys(mine, "{}"));
    }
}
