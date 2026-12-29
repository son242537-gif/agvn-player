/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.ContextWrapper;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.winlator.cmod.inputcontrols.InputControlsManager;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** One bad key set, or one bad key in it, costs the player nothing but itself. */
public class AgvnKeySetCheckTest {
    private static final String GOOD = "{\"type\":\"BUTTON\",\"shape\":\"CIRCLE\",\"bindings\":[\"KEY_Z\"],\"scale\":1,\"x\":0.5,\"y\":0.5,"
            + "\"toggleSwitch\":false,\"text\":\"OK\",\"iconId\":0}";

    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();

    private static JsonArray controls(String set) {
        return JsonParser.parseString(AgvnKeySetCheck.known(set)).getAsJsonObject().getAsJsonArray("elements");
    }

    @Test
    public void aKeyOfAnUnknownKindIsLeftOutAloneAndNotThoseAfterIt() {
        String[] bad = {GOOD.replace("BUTTON", "HOLOGRAM"), GOOD.replace("CIRCLE", "STAR"), GOOD.replace("\"scale\":1,", ""),
                GOOD.replace("\"x\":0.5", "\"x\":\"left\""), GOOD.replace("[\"KEY_Z\"]", "7"),
                GOOD.replace("\"iconId\":0", "\"iconId\":0,\"range\":\"FROM_X\""), "null", "[]"};
        for (String key : bad) {
            JsonArray left = controls("{\"id\":3,\"name\":\"A\",\"elements\":[" + GOOD + "," + key + "," + GOOD + "]}");
            assertEquals(key, 2, left.size());
            assertEquals(JsonParser.parseString(GOOD), left.get(1));
        }
        for (String none : new String[]{null, "", "{", "[]", "{\"id\":3,\"name\":\"A\"}"}) assertNull(none, AgvnKeySetCheck.known(none));
    }

    @Test
    public void everySetOfTheAppIsWhole() throws Exception {
        for (String dir : new String[]{"agvn", "inputcontrols/profiles"}) {
            for (File file : new File("src/main/assets/" + dir).listFiles((d, n) -> n.endsWith(".icp"))) {
                String set = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
                assertEquals(file.getName(), JsonParser.parseString(set), JsonParser.parseString(AgvnKeySetCheck.known(set)));
            }
        }
    }

    /** Android's JSON reader is an empty shell here, so no file can be read: the list was a crash, and is empty. */
    @Test
    public void aFileThatCannotBeReadDoesNotTakeTheListAlong() throws Exception {
        File files = tmp.newFolder("files"), sets = new File(files, "profiles");
        assertTrue(sets.mkdir());
        for (int id = 1; id < 4; id++) Files.write(new File(sets, "controls-" + id + ".icp").toPath(), new byte[]{'{'});
        InputControlsManager manager = new InputControlsManager(new ContextWrapper(null) {
            @Override
            public File getFilesDir() {
                return files;
            }
        });
        manager.loadProfiles(true);
        assertTrue(manager.getProfiles().isEmpty());
        assertNull(manager.getProfile(1));
        assertFalse(sets.list().length == 0);
    }
}
