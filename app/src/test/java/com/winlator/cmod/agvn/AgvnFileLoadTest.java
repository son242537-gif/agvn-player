/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.util.Arrays;

/** Huyết Long (Wolf RPG): 2,073 icons opened for 90 s, black; called frozen (09/12/2026). */
public class AgvnFileLoadTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File counter(long opened) throws Exception {
        File f = tmp.newFile();
        Files.write(f.toPath(), ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).putLong(7).putLong(opened).array());
        return f;
    }

    @Test
    public void theLibrarysSecondCountIsRead() throws Exception {
        assertEquals(1234567, AgvnFileLoad.read(counter(1234567)));
        File old = tmp.newFile(); // an 8-byte file: no count of opens
        Files.write(old.toPath(), new byte[8]);
        assertEquals(-1, AgvnFileLoad.read(old));
        assertEquals(-1, AgvnFileLoad.read(null));
    }

    @Test
    public void filesOpenedOneAfterAnotherAreALoad() {
        // polls every 2 s: 23 icons a second
        Iterable<long[]> polls = Arrays.asList(new long[]{0, 100}, new long[]{2000, 146}, new long[]{4000, 192},
                new long[]{6000, 238});
        long opened = AgvnFileLoad.opened(polls, 7000, 7000, 261);
        assertEquals(161, opened);
        assertTrue(AgvnFileLoad.loading(opened, 7000));
        assertFalse("a sound streamed: a file now and then", AgvnFileLoad.loading(3, 7000));
        assertFalse("not known", AgvnFileLoad.loading(-1, 7000));
        assertEquals("no poll in the time looked at", -1, AgvnFileLoad.opened(polls, 60_000, 7000, 300));
    }

    @Test
    public void aCountKeptOverTheGameIsSampled() throws Exception {
        File f = counter(10);
        AgvnFileLoad.start(f);
        assertEquals(10, AgvnFileLoad.sample(1000));
        Files.write(f.toPath(), ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).putLong(7).putLong(110).array());
        assertEquals(100, AgvnFileLoad.openedWithin(5000, 15_000));
        AgvnFileLoad.start(null);
        assertEquals(-1, AgvnFileLoad.openedWithin(6000, 15_000));
    }
}
