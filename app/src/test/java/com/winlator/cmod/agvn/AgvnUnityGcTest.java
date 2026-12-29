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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Unity's collector off, only for a game whose collector heeds the switch: others hang on it in another place. */
public class AgvnUnityGcTest {
    private static final String RUNTIME = "MonoBleedingEdge/EmbedRuntime/mono-2.0-bdwgc.dll";
    @Rule
    public final TemporaryFolder dir = new TemporaryFolder();

    @Test
    public void everyIl2cppGame() throws IOException {
        file("GameAssembly.dll", "MZ");
        assertTrue(AgvnUnityGc.heeds(exe()));
    }

    @Test
    public void aMonoGameOnlyWithARuntimeThatKnowsIt() throws IOException {
        file(RUNTIME, "MZ GC_DONT_GC\0 GC_INITIAL_HEAP_SIZE\0"); // Unity 2019 to 2021.1
        assertTrue(AgvnUnityGc.heeds(exe()));
        file(RUNTIME, "MZ GC_DONT_GC\0"); // 2021.3 and later: still collects, and hangs waiting for its finalizers
        assertFalse(AgvnUnityGc.heeds(exe()));
    }

    @Test
    public void noOldUnityGameNorAnother() throws IOException {
        file("Game_Data/Mono/EmbedRuntime/mono.dll", "MZ GC_DONT_GC\0 GC_INITIAL_HEAP_SIZE\0"); // Unity 5 to 2017
        assertFalse(AgvnUnityGc.heeds(exe()));
        assertFalse("no folder at all", AgvnUnityGc.heeds(new File("Game.exe")));
    }

    @Test
    public void itIsOneVariableOfTheGamesOwn() {
        assertEquals("WINEDEBUG=-all GC_DONT_GC=1", AgvnLockFixes.withVar("WINEDEBUG=-all", AgvnUnityGc.VAR, "1"));
    }

    private File exe() {
        return new File(dir.getRoot(), "Game.exe");
    }

    private void file(String name, String text) throws IOException {
        File f = new File(dir.getRoot(), name);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.US_ASCII));
    }
}
