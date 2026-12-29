/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** "Khóa app": when it asks, and that a game's icon on the home screen is no way round it. */
public class AgvnAppLockTest {
    private static final long MINUTE = 60_000;

    @Test
    public void aMomentAwayAsksNothing() {
        assertTrue(AgvnAppLock.open(500_000, 500_000));
        assertTrue("a message answered", AgvnAppLock.open(500_000 + MINUTE - 1, 500_000));
        assertFalse(AgvnAppLock.open(500_000 + MINUTE, 500_000));
    }

    @Test
    public void itIsLockedAfterARestartOfThePhoneAndAtFirst() {
        assertFalse("nothing was kept", AgvnAppLock.open(10_000, 0));
        assertFalse("the clock began anew with the phone", AgvnAppLock.open(90_000, 7_200_000));
    }

    @Test
    public void noGameStartsBeforeIt() throws IOException {
        String screen = read("java/com/winlator/cmod/XServerDisplayActivity.java");
        int outside = screen.indexOf("AgvnOutsideStart.stop(this)"), lock = screen.indexOf("AgvnAppLock.stop(this)");
        // after the question to another app: started again by the lock, the start would count as the app's own
        assertTrue(outside > 0 && outside < lock);
        assertTrue("a light game too", lock < screen.indexOf("AgvnHtmlGame.redirect(this)"));
        assertTrue(lock < screen.indexOf("setContentView("));
        assertTrue("in every process", read("java/com/winlator/cmod/agvn/AgvnApp.java").contains("AgvnScreens.install(this)"));
    }

    /** Whatever the player did not turn on stays as it was. */
    @Test
    public void everythingIsOffAtFirst() throws IOException {
        assertTrue(read("java/com/winlator/cmod/agvn/AgvnPrivacy.java").contains("getBoolean(pref, false)"));
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
