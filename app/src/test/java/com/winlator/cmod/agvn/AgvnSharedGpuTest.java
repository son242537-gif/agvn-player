/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Wine's driver for shared graphics memory, missing from the Proton 9 arm64ec container (10/12/2026). */
public class AgvnSharedGpuTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void theDriverIsCopiedFromTheWineWhenTheContainerLacksIt() throws Exception {
        File wine = tmp.newFolder("wine"), box = tmp.newFolder("box");
        File from = new File(wine, AgvnSharedGpu.IN_WINE), to = new File(box, AgvnSharedGpu.IN_CONTAINER);
        assertFalse("no Wine, no container", AgvnSharedGpu.ensure(null, box) || AgvnSharedGpu.ensure(wine, null));
        assertTrue(to.getParentFile().mkdirs());
        assertFalse("a Wine that brings none", AgvnSharedGpu.ensure(wine, box));
        assertTrue(from.getParentFile().mkdirs());
        byte[] driver = "MZ driver".getBytes(StandardCharsets.US_ASCII);
        Files.write(from.toPath(), driver);
        assertTrue(AgvnSharedGpu.ensure(wine, box));
        assertArrayEquals(driver, Files.readAllBytes(to.toPath()));
        assertFalse(new File(to.getPath() + ".part").exists());
        // the container's own file is never written over
        Files.write(from.toPath(), "another".getBytes(StandardCharsets.US_ASCII));
        assertTrue(AgvnSharedGpu.ensure(wine, box));
        assertArrayEquals(driver, Files.readAllBytes(to.toPath()));
        // a container without its Windows folders is left alone
        assertFalse(AgvnSharedGpu.ensure(wine, tmp.newFolder("empty")));
    }

    @Test
    public void anElectraGameGetsItBeforeWineStarts() throws Exception {
        String electra = new String(Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/agvn/AgvnElectra.java").toPath()), StandardCharsets.UTF_8);
        assertTrue(electra.contains("AgvnSharedGpu.ensure(AgvnWineMono.wineDir(ctx, s), s.container.getRootDir())"));
        assertTrue(AgvnSharedGpu.IN_CONTAINER.endsWith("system32/drivers/sharedgpures.sys"));
    }
}
