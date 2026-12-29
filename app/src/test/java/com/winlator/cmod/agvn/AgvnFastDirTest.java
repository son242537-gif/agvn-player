/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.EnvVars;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

public class AgvnFastDirTest {
    private static final String PREFIX = "/data/user/0/com.agvn.player/files/imagefs/home/xuser/.wine";
    /** The default drives, as Container.drivesIterator gives them: F: the shared storage, D: its Download folder. */
    private static final List<String[]> DRIVES = Arrays.asList(new String[]{"F", "/storage/emulated/0"},
            new String[]{"D", "/storage/emulated/0/Download"});

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void bothNamesOfEachSharedStorageDrive() {
        String links = PREFIX + "/dosdevices/c:/agvn-links/"; // the files of a game started through one are on such a drive
        assertEquals(PREFIX + "/dosdevices/f:/|/storage/emulated/0/|" + PREFIX + "/dosdevices/d:/|/storage/emulated/0/Download/|"
                + links, AgvnFastDir.prefixes(PREFIX, DRIVES));
        assertEquals("a drive in the app's own storage is fast already", "",
                AgvnFastDir.prefixes(PREFIX, Arrays.<String[]>asList(new String[]{"E", "/data/user/0/com.agvn.player/files/games"})));
    }

    @Test
    public void setUpWithItsCounter() throws Exception {
        EnvVars env = new EnvVars();
        AgvnFastDir.apply(env, PREFIX, DRIVES, tmp.getRoot());
        assertTrue(env.get(AgvnFastDir.ENV).startsWith(PREFIX + "/dosdevices/f:/|"));
        File gen = new File(env.get(AgvnFastDir.GEN));
        assertEquals("zero bytes every process maps: changes, then files opened (AgvnFileLoad)", 16, Files.readAllBytes(gen.toPath()).length);
        assertTrue(AgvnFastDir.takeNote().startsWith("Tra tệp nhanh"));
        assertNull("once", AgvnFastDir.takeNote());
    }

    @Test
    public void thePlayersChoiceStays() {
        EnvVars env = new EnvVars();
        env.put(AgvnFastDir.ENV, "0");
        AgvnFastDir.apply(env, PREFIX, DRIVES, tmp.getRoot());
        assertEquals("0", env.get(AgvnFastDir.ENV));
        assertFalse(env.has(AgvnFastDir.GEN));
        assertEquals("no library", "a.so", AgvnFastDir.preload("a.so", tmp.getRoot().getPath(), tmp.getRoot(), env));
    }

    @Test
    public void preloadedBesideTheOthers() throws Exception {
        File lib = tmp.newFolder("native"), imagefsLib = tmp.newFolder("usr-lib");
        Files.write(new File(lib, AgvnFastDir.LIB).toPath(), new byte[]{1, 2, 3});
        EnvVars env = new EnvVars();
        AgvnFastDir.apply(env, PREFIX, DRIVES, tmp.newFolder("usr-tmp"));
        String dest = new File(imagefsLib, AgvnFastDir.LIB).getAbsolutePath();
        assertEquals("/x/libfakeinput.so:" + dest, AgvnFastDir.preload("/x/libfakeinput.so", lib.getPath(), imagefsLib, env));
        assertEquals(dest, AgvnFastDir.preload("", lib.getPath(), imagefsLib, env));
        assertEquals("not set up: nothing", "", AgvnFastDir.preload("", lib.getPath(), imagefsLib, new EnvVars()));
    }
}
