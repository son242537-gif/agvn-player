/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.Properties;

/** Which files a system that shows no picture lacks ({@link AgvnSystemFiles}), and when they are looked at. */
public class AgvnSystemFilesTest {
    private static final String PROTON = "proton-9.0-arm64ec";
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();

    private void put(String file, int bytes) throws IOException {
        File f = new File(tmp.getRoot(), file);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), new byte[bytes]);
    }

    @Test
    public void aFileThatIsGoneOrEmptyIsNamed() throws IOException {
        for (String file : AgvnSystemFiles.SYSTEM) put(file, 1);
        for (String file : AgvnSystemFiles.WINE) put("opt/" + PROTON + "/" + file, 1);
        assertEquals(Collections.emptyList(), AgvnSystemFiles.missing(tmp.getRoot(), PROTON));
        put("usr/lib/libX11.so.6", 0); // left empty by a phone that went off
        assertTrue(new File(tmp.getRoot(), "opt/" + PROTON + "/bin/wine").delete());
        assertEquals(Arrays.asList("usr/lib/libX11.so.6", "opt/" + PROTON + "/bin/wine"), AgvnSystemFiles.missing(tmp.getRoot(), PROTON));
        assertEquals("a game on another Proton: the reinstall does not bring that one", Collections.singletonList("usr/lib/libX11.so.6"),
                AgvnSystemFiles.missing(tmp.getRoot(), null));
    }

    /** The offer is made once: under Big Picture it was made, unseen, and gone. */
    @Test
    public void onlyTheScreenInFrontAsks() throws IOException {
        String code = new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/AgvnSystemFiles.java").toPath()), "UTF-8");
        String ask = code.substring(code.indexOf("static void ask("));
        assertTrue(ask.contains("if (!AgvnDoctorDialog.inFront(a)) return;"));
        assertTrue("before the mark goes", ask.indexOf("inFront(a)") < ask.indexOf("remove(MISSING)"));
    }

    @Test
    public void theyAreLookedAtFromTheSecondDarkStart() {
        Properties state = new Properties();
        AgvnGoodParts.begins(state, Collections.emptyMap(), 148);
        assertFalse(AgvnGoodParts.dark(state));
        AgvnGoodParts.begins(state, Collections.emptyMap(), 148);
        assertTrue("also for a game that never ran well", AgvnGoodParts.dark(state));
        AgvnGoodParts.good(state);
        assertFalse(AgvnGoodParts.dark(state));
    }
}
