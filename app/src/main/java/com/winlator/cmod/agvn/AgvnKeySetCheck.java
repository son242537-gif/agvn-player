/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.winlator.cmod.inputcontrols.ControlElement;

/**
 * The controls of a key set (.icp) that this app can show. A set from another app or a newer version may hold a kind of
 * control it does not know, or one with a part missing: that one is left out, and the others work. Pure Java.
 */
public final class AgvnKeySetCheck {
    private AgvnKeySetCheck() {}

    /** The set with the controls ControlsProfile can load; null when {@code json} is no key set. */
    public static String known(String json) {
        try {
            JsonObject set = JsonParser.parseString(json).getAsJsonObject();
            JsonArray known = new JsonArray();
            for (JsonElement control : set.getAsJsonArray("elements")) if (loads(control)) known.add(control);
            set.add("elements", known);
            return set.toString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Every part ControlsProfile asks for is there, and is what it takes it for. */
    private static boolean loads(JsonElement control) {
        try {
            JsonObject c = control.getAsJsonObject();
            ControlElement.Type.valueOf(c.get("type").getAsString());
            ControlElement.Shape.valueOf(c.get("shape").getAsString());
            if (c.has("range")) ControlElement.Range.valueOf(c.get("range").getAsString());
            for (String number : new String[]{"x", "y", "scale", "iconId"}) c.get(number).getAsDouble();
            for (JsonElement binding : c.getAsJsonArray("bindings")) binding.getAsString();
            return c.get("toggleSwitch").isJsonPrimitive() && c.get("text").isJsonPrimitive();
        } catch (RuntimeException e) {
            return false;
        }
    }
}
