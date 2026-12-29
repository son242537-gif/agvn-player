/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Godot's log, kept in the app's own folder on a phone where Godot cannot write in AGVN-Player. */
public class AgvnGodotLogTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static void write(File f, String text, long time) throws IOException {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        f.setLastModified(time);
    }

    private static String read(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void theLogOfTheRunComesOutOfTheAppsFolder() throws IOException {
        File own = new File(tmp.getRoot(), "files/godot/Game/godot.log"), shared = new File(tmp.getRoot(), "AGVN-Player/godot/Game/godot.log");
        AgvnGodotLog.publish(own, shared); // Godot wrote in AGVN-Player itself
        assertFalse(shared.exists());
        write(own, "ERROR: Cannot open resource pack", 2_000_000);
        AgvnGodotLog.publish(own, shared);
        assertEquals("ERROR: Cannot open resource pack", read(shared));
        write(own, "longer now", 3_000_000); // a log sent while the game plays, then its end
        AgvnGodotLog.publish(own, shared);
        assertEquals("longer now", read(shared));
        write(shared, "a run since the app may manage all files", 4_000_000);
        AgvnGodotLog.publish(own, shared);
        assertEquals("a run since the app may manage all files", read(shared));
    }
}
