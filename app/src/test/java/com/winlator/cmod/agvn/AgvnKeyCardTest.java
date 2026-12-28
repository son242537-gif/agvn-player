/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.winlator.cmod.R;
import com.winlator.cmod.inputcontrols.Binding;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** "Bấm gì ở game này": what the card says of the bundled key sets, of a player's own, and when it comes by itself. */
public class AgvnKeyCardTest {
    /** The controls of a bundled set the card is given: buttons, pads and sticks. */
    private static List<AgvnKeyCard.Key> set(String kind) throws Exception {
        String json = new String(Files.readAllBytes(new File("src/main/assets/" + AgvnLayouts.assetFor(kind)).toPath()),
                StandardCharsets.UTF_8);
        List<AgvnKeyCard.Key> keys = new ArrayList<>();
        for (JsonElement item : JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("elements")) {
            JsonObject e = item.getAsJsonObject();
            String type = e.get("type").getAsString();
            if (type.equals("TRACKPAD")) continue;
            AgvnKeyCard.Key key = new AgvnKeyCard.Key(!type.equals("BUTTON"), e.get("text").getAsString());
            for (JsonElement b : e.getAsJsonArray("bindings")) key.add(Binding.fromString(b.getAsString()));
            keys.add(key);
        }
        return keys;
    }

    private static List<String> say(List<AgvnKeyCard.Key> keys, String kind, String cheat) {
        List<String> said = new ArrayList<>();
        for (AgvnKeyCard.Line line : AgvnKeyCard.lines(keys, kind, cheat))
            said.add((line.key.pad ? line.key.bindings.get(0).name() : line.key.face) + " " + word(line.use));
        return said;
    }

    private static String word(int use) {
        if (use == 0) return "=";
        if (use == R.string.agvn_nc_use_move) return "move";
        if (use == R.string.agvn_nc_use_walk) return "walk";
        if (use == R.string.agvn_nc_use_back) return "back";
        if (use == R.string.agvn_nc_use_ok) return "ok";
        if (use == R.string.agvn_nc_use_next) return "next";
        if (use == R.string.agvn_nc_use_run) return "run";
        if (use == R.string.agvn_nc_use_skip) return "skip";
        if (use == R.string.agvn_nc_use_crouch) return "crouch";
        if (use == R.string.agvn_nc_use_jump) return "jump";
        if (use == R.string.agvn_nc_use_take) return "take";
        return use == R.string.agvn_nc_use_cheat ? "cheat" : "?";
    }

    @Test
    public void theBundledSetsSayWhatTheirKeysDo() throws Exception {
        assertEquals(Arrays.asList("KEY_W walk", "Esc back", "Chạy =", "Bắn =", "Ngắm =", "Nhảy =", "Ngồi =", "E take"),
                say(set(AgvnLayouts.ACTION), AgvnLayouts.ACTION, null));
        assertEquals(Arrays.asList("KEY_UP move", "OK =", "Hủy =", "Chạy =", "Menu (Esc) back", "Enter ok", "Space ok"),
                say(set(AgvnLayouts.RPG), AgvnLayouts.RPG, null));
        assertEquals(Arrays.asList("Esc back", "Lịch sử =", "Menu =", "Space next", "Tua =", "Tiếp ="),
                say(set(AgvnLayouts.VN), AgvnLayouts.VN, null));
        assertEquals(Arrays.asList("KEY_UP move", "Z ok", "X back", "Shift run", "Esc back", "Enter ok"),
                say(set(AgvnLayouts.TWO_D), AgvnLayouts.TWO_D, null));
    }

    @Test
    public void f1OpensTheCheatOnlyWhereThereIsOne() throws Exception {
        List<AgvnKeyCard.Key> pc = set(AgvnLayouts.PC);
        assertEquals(Arrays.asList("Esc back", "Shift run", "KEY_UP move", "Enter ok", "Xóa ="), say(pc, AgvnLayouts.PC, null));
        assertTrue(say(pc, AgvnLayouts.PC, "F1").contains("F1 cheat"));
        assertFalse(say(pc, AgvnLayouts.PC, "F2").contains("F1 cheat")); // F1 is the game's own there
    }

    @Test
    public void aPlayersOwnSet() {
        AgvnKeyCard.Key wasd = new AgvnKeyCard.Key(true, "").add(Binding.KEY_W).add(Binding.KEY_D).add(Binding.KEY_S).add(Binding.KEY_A);
        AgvnKeyCard.Key space = new AgvnKeyCard.Key(false, "").add(Binding.KEY_SPACE), twice = new AgvnKeyCard.Key(false, "").add(Binding.KEY_SPACE);
        AgvnKeyCard.Key ctrl = new AgvnKeyCard.Key(false, "Ctrl").add(Binding.KEY_CTRL_L).add(Binding.NONE);
        AgvnKeyCard.Key bag = new AgvnKeyCard.Key(false, "Túi\nđồ").add(Binding.KEY_I);
        AgvnKeyCard.Key save = new AgvnKeyCard.Key(false, "").add(Binding.KEY_CTRL_L).add(Binding.KEY_S);
        AgvnKeyCard.Key up = new AgvnKeyCard.Key(false, "↑").add(Binding.KEY_UP), unset = new AgvnKeyCard.Key(false, "Trống").add(Binding.NONE);
        List<AgvnKeyCard.Key> keys = Arrays.asList(wasd, space, twice, ctrl, bag, save, up, unset);
        assertTrue(AgvnKeyCard.walks(keys));
        assertEquals("said once, and nothing of a key whose use no one knows",
                Arrays.asList("KEY_W walk", " jump", "Ctrl crouch", "Túi đồ ="), say(keys, AgvnLayouts.PC, null));
        assertEquals("without W A S D it is no 3D set", new ArrayList<String>(), say(Arrays.asList(space, ctrl), AgvnLayouts.PC, null));
    }

    @Test
    public void theMouseAndAGamepadAreNotSaid() throws Exception {
        AgvnKeyCard.Key look = new AgvnKeyCard.Key(true, "").add(Binding.MOUSE_MOVE_UP);
        AgvnKeyCard.Key stick = new AgvnKeyCard.Key(true, "").add(Binding.GAMEPAD_LEFT_THUMB_UP);
        AgvnKeyCard.Key a = new AgvnKeyCard.Key(false, "A").add(Binding.GAMEPAD_BUTTON_A);
        assertTrue(AgvnKeyCard.lines(Arrays.asList(look, stick, a), AgvnLayouts.PC, null).isEmpty());
        assertFalse(AgvnKeyCard.walks(Arrays.asList(look)));
        assertTrue("a gamepad walks: the 3D set is not offered", AgvnKeyCard.walks(Arrays.asList(stick)));
        for (String kind : AgvnLayouts.KINDS)
            assertEquals(kind, kind.equals(AgvnLayouts.ACTION), AgvnKeyCard.walks(set(kind)));
    }

    @Test
    public void touchesInAGameThatHoldsTheMouse() {
        assertArrayEquals(new int[]{R.string.agvn_nc_card_touch, R.string.agvn_nc_card_two}, AgvnKeyCard.touches(false, true));
        assertArrayEquals(new int[]{R.string.agvn_nc_card_walk, R.string.agvn_nc_card_turn, R.string.agvn_nc_card_tap},
                AgvnKeyCard.touches(true, true));
        assertArrayEquals(new int[]{R.string.agvn_nc_card_turn_all, R.string.agvn_nc_card_tap}, AgvnKeyCard.touches(true, false));
    }

    @Test
    public void itComesByItselfAtTheFirstPlayAndOnceForAHeldMouse() {
        assertFalse("a game that was in the library before", AgvnKeyCard.due("", true, true));
        assertFalse("not over a black game", AgvnKeyCard.due(AgvnKeyCard.NEW, false, false));
        assertTrue(AgvnKeyCard.due(AgvnKeyCard.NEW, true, false));
        String mark = AgvnKeyCard.after(false);
        assertFalse("shown already", AgvnKeyCard.due(mark, true, false));
        assertTrue("its touches do something else now", AgvnKeyCard.due(mark, true, true));
        assertNull("never again", AgvnKeyCard.after(true));
        assertTrue(Arrays.asList(AgvnGameImporter.KEPT_EXTRAS).contains(AgvnKeyCard.EXTRA)); // added again before it was played
    }
}
