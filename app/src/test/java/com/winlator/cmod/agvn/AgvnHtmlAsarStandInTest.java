/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pictures an RPG Maker game packed in app.asar lacks: it stopped at "Failed to load" where one in a folder goes on. */
public class AgvnHtmlAsarStandInTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final byte[] PNG = AgvnHtmlFiles.TRANSPARENT_PNG;
    private static final byte[] KEY = "one key of games".getBytes(StandardCharsets.UTF_8), OTHER = "another game key".getBytes(StandardCharsets.UTF_8);
    private final List<String> standIns = new ArrayList<>(), missing = new ArrayList<>();
    private File archive;

    private AgvnHtmlAsar game(String engine) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : KEY) hex.append(String.format("%02x", b));
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("www/index.html", new byte[]{1});
        files.put("www/" + engine, new byte[]{1});
        files.put("www/data/System.json", ("{\"encryptionKey\":\"" + hex + "\"}").getBytes(StandardCharsets.UTF_8));
        files.put("www/img/system/IconSet.rpgmvp", AgvnHtmlStandIn.encrypt(PNG, KEY));
        files.put("www/img/system/Window.png", PNG);
        files.put("www/img/pictures/cut.rpgmvp", new byte[20]);
        files.put("www/img/pictures/wrong.rpgmvp", AgvnHtmlStandIn.encrypt(PNG, OTHER));
        files.put("www/audio/se/cut.rpgmvo", new byte[20]);
        archive = new File(tmp.newFolder(), "resources/app.asar");
        AgvnElectronGameTest.asar(archive, files);
        return AgvnHtmlAsar.forPage(new File(archive, "www/index.html"));
    }

    /** True when the page gets something for {@code path} but the archive's own bytes or 404. */
    private boolean instead(AgvnHtmlAsar game, String path, boolean tried) {
        return new AgvnHtmlAsarStandIn(game, archive.getPath()).serve(path, standIns::add, missing::add, tried) != null;
    }

    @Test
    public void aMissingOrCutPictureIsEmpty() throws Exception {
        for (String engine : new String[]{"js/rpg_core.js", "js/rmmz_core.js"}) {
            AgvnHtmlAsar game = game(engine);
            assertTrue(instead(game, "/img/pictures/none%201.rpgmvp", false) && instead(game, "/img/pictures/cut.rpgmvp", false)
                    && instead(game, "/img/pictures/none.png", false));
            assertEquals(Arrays.asList("/img/pictures/none 1.rpgmvp (không có trong app.asar)", "/img/pictures/cut.rpgmvp (short: 20 bytes)",
                    "/img/pictures/none.png (không có trong app.asar)"), standIns);
            standIns.clear();
            assertTrue("a plugin tries a name: no file the game lacks", instead(game, "/img/pictures/pose-1.png", true));
            assertTrue(standIns.isEmpty() && missing.isEmpty());
            assertTrue(instead(game, "/audio/se/cut.rpgmvo", false));
            assertEquals(Collections.singletonList("/audio/se/cut.rpgmvo (short: 20 bytes)"), missing);
            missing.clear();
            assertFalse("404, as before", instead(game, "/audio/se/none.rpgmvo", false) || instead(game, "/data/none.json", false));
            assertFalse(instead(game, "/index.html", false));
        }
    }

    @Test
    public void aFileThatIsThereInItsOtherFormIsThatFile() throws Exception {
        AgvnHtmlAsar game = game("js/rpg_core.js");
        AgvnHtmlAsarStandIn standIn = new AgvnHtmlAsarStandIn(game, archive.getPath());
        assertTrue(instead(game, "/img/system/Window.rpgmvp", false) && instead(game, "/img/system/IconSet.png", false));
        assertTrue("fs.existsSync asks so", standIn.has("/img/system/Window.rpgmvp") && standIn.has("/IMG/system/iconset.PNG"));
        assertFalse(standIn.has("/img/pictures/none.png") || standIn.has("/img/system/Window.png") || standIn.has(null));
        assertEquals(Collections.emptyList(), standIns);
        // resources/patch/ counts as the archive does
        Files.createDirectories(new File(archive.getParentFile(), "patch/www/img/pictures").toPath());
        Files.write(new File(archive.getParentFile(), "patch/www/img/pictures/new.png").toPath(), PNG);
        AgvnHtmlAsar patched = AgvnHtmlAsar.forPage(new File(archive, "www/index.html"));
        assertTrue(new AgvnHtmlAsarStandIn(patched, "x").has("/img/pictures/new.rpgmvp"));
    }

    @Test
    public void aPictureWithAnotherKeyIsRepaired() throws Exception {
        AgvnHtmlAsar game = game("js/rpg_core.js");
        AgvnHtmlAsarStandIn files = new AgvnHtmlAsarStandIn(game, archive.getPath());
        assertEquals(Arrays.asList("cut.rpgmvp", "wrong.rpgmvp"), files.names("img/pictures"));
        assertNull(files.names("img/none"));
        byte[] wrong = AgvnHtmlStandIn.encrypt(PNG, OTHER), got = new byte[wrong.length];
        try (java.io.DataInputStream in = new java.io.DataInputStream(AgvnHtmlWrongKey.open(files.open("img/pictures/wrong.rpgmvp"),
                wrong.length, KEY, "/img/pictures/wrong.rpgmvp", archive.getPath(), files, standIns::add))) {
            assertEquals(wrong.length, in.available());
            in.readFully(got);
        }
        assertArrayEquals(AgvnHtmlStandIn.encrypt(PNG, KEY), got);
        assertTrue(instead(game, "/img/pictures/wrong.rpgmvp", false));
        assertEquals(Collections.nCopies(2, "/img/pictures (wrong key, repaired)"), standIns);
    }

    /** Another engine may load the next name when it hears that a picture is not there. */
    @Test
    public void anotherEnginesPageHearsWhatIsMissing() throws Exception {
        AgvnHtmlAsar game = game("js/app.js");
        assertFalse(instead(game, "/img/pictures/none.png", false) || instead(game, "/img/pictures/none.rpgmvp", false));
        assertFalse(new AgvnHtmlAsarStandIn(game, "y").has("/img/system/Window.rpgmvp"));
        assertNotNull(game.serve("/img/pictures/none.png", "index.html", null, standIns::add, missing::add, false));
        assertEquals(Collections.singletonList("/img/pictures/none.png (không có trong app.asar)"), missing);
        assertTrue(standIns.isEmpty());
    }
}
