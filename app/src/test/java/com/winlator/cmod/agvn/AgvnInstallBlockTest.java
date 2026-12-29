/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.content.pm.PackageInstaller;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Every status Android can send for an update's session: who stopped it, and whether the guide says how to go on. */
public class AgvnInstallBlockTest {
    private static final int WITHOUT = -1; // Android's check of the developer had no part in it

    private static AgvnInstallBlock aborted(int developer, String message) {
        return AgvnInstallBlock.of(PackageInstaller.STATUS_FAILURE_ABORTED, developer, message);
    }

    @Test
    public void quietOnlyWhenInstalledOrThePlayerSaidNo() {
        assertEquals(AgvnInstallBlock.NONE, AgvnInstallBlock.of(PackageInstaller.STATUS_SUCCESS, WITHOUT, "INSTALL_SUCCEEDED"));
        assertEquals(AgvnInstallBlock.NONE, aborted(WITHOUT, "INSTALL_FAILED_ABORTED: User rejected permissions"));
        assertEquals(AgvnInstallBlock.NONE, aborted(WITHOUT, "INSTALL_FAILED_ABORTED: Session was abandoned"));
        assertEquals(AgvnInstallBlock.NONE, aborted(WITHOUT, null));
    }

    @Test
    public void playProtectSaysItsNoAsThePlayerDoes() {
        assertEquals(AgvnInstallBlock.SCANNER, aborted(WITHOUT, "INSTALL_FAILED_VERIFICATION_FAILURE: Install not allowed for file:///data/app/x.apk"));
        assertEquals(AgvnInstallBlock.SCANNER, aborted(WITHOUT, "INSTALL_FAILED_VERIFICATION_FAILURE"));
        assertEquals(AgvnInstallBlock.SCANNER, aborted(WITHOUT, "INSTALL_FAILED_VERIFICATION_TIMEOUT: Verification timed out"));
    }

    @Test
    public void googlesCheckOfTheDeveloper() {
        assertEquals("not known", AgvnInstallBlock.DEVELOPER, aborted(2, "INSTALL_FAILED_VERIFICATION_FAILURE: x"));
        assertEquals("not known", AgvnInstallBlock.DEVELOPER, aborted(2, null));
        assertEquals("no network", AgvnInstallBlock.NOT_CHECKED, aborted(1, null));
        assertEquals("no answer", AgvnInstallBlock.NOT_CHECKED, aborted(0, "INSTALL_FAILED_VERIFICATION_FAILURE: x"));
        assertEquals("a reason of a later Android", AgvnInstallBlock.NOT_CHECKED, aborted(7, null));
    }

    @Test
    public void theOthersKeepAndroidsReason() {
        assertEquals(AgvnInstallBlock.PHONE, AgvnInstallBlock.of(PackageInstaller.STATUS_FAILURE_BLOCKED, WITHOUT, null));
        for (int status : new int[]{PackageInstaller.STATUS_FAILURE, PackageInstaller.STATUS_FAILURE_INVALID,
                PackageInstaller.STATUS_FAILURE_CONFLICT, PackageInstaller.STATUS_FAILURE_STORAGE,
                PackageInstaller.STATUS_FAILURE_INCOMPATIBLE, 8 /* STATUS_FAILURE_TIMEOUT, Android 14 on */})
            assertEquals("status " + status, AgvnInstallBlock.OTHER, AgvnInstallBlock.of(status, WITHOUT, "x"));
    }

    @Test
    public void whoBlocksIsSaidAndTheGuideHasTheWayOn() {
        for (AgvnInstallBlock b : new AgvnInstallBlock[]{AgvnInstallBlock.DEVELOPER, AgvnInstallBlock.SCANNER, AgvnInstallBlock.PHONE})
            assertTrue(b.name(), b.guide);
        for (AgvnInstallBlock b : new AgvnInstallBlock[]{AgvnInstallBlock.DEVELOPER, AgvnInstallBlock.SCANNER, AgvnInstallBlock.NOT_CHECKED})
            assertNotEquals(b.name(), 0, b.words);
        assertEquals("AgvnSessionInstall has its words", 0, AgvnInstallBlock.PHONE.words);
    }

    /** The phone's installer gives no reason, and Samsung's Auto Blocker keeps the "allow from this source" switch off. */
    @Test
    public void thePageOpensWhereverAnInstallStops() throws IOException {
        for (String name : new String[]{"AgvnUpdateStatusActivity", "AgvnUpdateRetry", "AgvnUpdateInstall"}) {
            Path file = Paths.get("src/main/java/com/winlator/cmod/agvn", name + ".java");
            String code = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            assertTrue(name, code.contains("AgvnGuideActivity.open(") && code.contains("AgvnGuideContent.INSTALL"));
        }
    }
}
