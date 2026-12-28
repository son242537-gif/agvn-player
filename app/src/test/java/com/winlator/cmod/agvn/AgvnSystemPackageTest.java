/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeTrue;

import com.winlator.cmod.agvn.AgvnSystemInstall.Problem;
import com.winlator.cmod.core.TarCompressorUtils;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

/** Why an install stopped, the packages it was measured on, and the environment that was being made. */
public class AgvnSystemPackageTest extends AgvnSystemFixture {
    @Test
    public void whyItStopped() {
        long room = 1L << 30;
        assertEquals(Problem.NO_SPACE, AgvnSystemInstall.problem(new IOException("write failed: ENOSPC (No space left on device)"), room));
        assertEquals(Problem.NO_SPACE, AgvnSystemInstall.problem(new IOException("x", new IOException("open failed: EDQUOT (Quota exceeded)")), room));
        assertEquals("whatever it says, there is no room", Problem.NO_SPACE, AgvnSystemInstall.problem(new IOException("Truncated source"), 1000));
        assertEquals(Problem.OTHER, AgvnSystemInstall.problem(new IOException("write failed: EIO (I/O error)"), room));
        assertEquals(Problem.OTHER, AgvnSystemInstall.problem(new IOException("Allocation error : not enough memory"), room));
        for (String said : new String[]{"Truncated source", "Restored data doesn't match checksum", "Truncated TAR archive", "imagefs.tar.zst", null})
            assertEquals(said, Problem.DAMAGED, AgvnSystemInstall.problem(new IOException(said), room));
        assertEquals(Problem.DAMAGED, AgvnSystemInstall.problem(new IllegalArgumentException("Invalid byte 5 at offset 3"), room));
    }

    @Test
    public void anArchiveSaysWhyItStopped() throws Exception {
        File in = tmp.newFolder("in"), out = tmp.newFolder("out"), tar = new File(tmp.getRoot(), "a.tar.xz");
        byte[] text = new byte[200_000];
        new java.util.Random(7).nextBytes(text);
        Files.write(new File(in, "file.bin").toPath(), text);
        TarCompressorUtils.compress(TarCompressorUtils.Type.XZ, in, tar, 1);
        byte[] whole = Files.readAllBytes(tar.toPath());
        TarCompressorUtils.unpack(TarCompressorUtils.Type.XZ, new ByteArrayInputStream(whole), out, null);
        assertEquals(text.length, new File(out, "in/file.bin").length());
        assertTrue(TarCompressorUtils.extract(TarCompressorUtils.Type.XZ, tar, out));
        byte[] half = Arrays.copyOf(whole, whole.length / 2);
        try {
            TarCompressorUtils.unpack(TarCompressorUtils.Type.XZ, new ByteArrayInputStream(half), out, null);
            fail("cut short");
        } catch (IOException e) {
            assertEquals(Problem.DAMAGED, AgvnSystemInstall.problem(e, 1L << 30));
        }
        Files.write(tar.toPath(), half);
        assertFalse(TarCompressorUtils.extract(TarCompressorUtils.Type.XZ, tar, out));
    }

    /** Their unpacked sizes in AgvnSystemSetup were measured on these very packages: 7z x -so package | tar tv. */
    @Test
    public void thePackagesAreTheOnesMeasured() {
        File assets = new File("src/main/assets"), proton = new File(assets, PROTON);
        assumeTrue("downloaded by the build", new File(assets, SYSTEM).isFile() && proton.isFile());
        assertEquals(SYSTEM + " has changed: measure it again", AgvnSystemSetup.SYSTEM_PACKED, new File(assets, SYSTEM).length());
        assertEquals(PROTON + " has changed: measure it again", AgvnSystemSetup.PROTON_PACKED, proton.length());
    }

    @Test
    public void onlyTheEnvironmentThatWasBeingMadeIsRemoved() throws Exception {
        File home = new File(root, "home"), note = new File(tmp.getRoot(), "note");
        put(new File(home, "xuser-1/.wine/drive_c/windows/a.dll"), MB);
        AgvnFirstContainer.dropCutOff(note, home);
        assertTrue("nothing says it was being made", new File(home, "xuser-1").exists());
        for (String name : new String[]{"", ".", "..", "xuser", "../home", "xuser-2"}) {
            Files.write(note.toPath(), name.getBytes(StandardCharsets.UTF_8));
            AgvnFirstContainer.dropCutOff(note, home);
            assertTrue(name, new File(home, "xuser-1").exists());
            assertFalse(note.exists());
        }
        Files.write(note.toPath(), "xuser-1".getBytes(StandardCharsets.UTF_8));
        Files.write(new File(home, "xuser-1/.container").toPath(), "{}".getBytes(StandardCharsets.UTF_8));
        AgvnFirstContainer.dropCutOff(note, home);
        assertTrue("it was finished", new File(home, "xuser-1").exists());
        assertTrue(new File(home, "xuser-1/.container").delete());
        Files.write(note.toPath(), "xuser-1".getBytes(StandardCharsets.UTF_8));
        AgvnFirstContainer.dropCutOff(note, home);
        assertFalse(new File(home, "xuser-1").exists());
        assertTrue(home.exists());
    }
}
