/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnStorageAccess.Step.ALL_FILES;
import static com.winlator.cmod.agvn.AgvnStorageAccess.Step.APP_PAGE;
import static com.winlator.cmod.agvn.AgvnStorageAccess.Step.QUESTION;
import static com.winlator.cmod.agvn.AgvnStorageAccess.step;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** What the player is asked for his files ({@link AgvnStorageAccess}). */
public class AgvnStorageAccessTest {
    @Test
    public void thePageComesFirstOnAndroid11() {
        assertEquals(ALL_FILES, step(30, true, false, false));
        assertEquals("also when the question was refused before", ALL_FILES, step(34, true, true, false));
    }

    @Test
    public void aPhoneWithoutThePageGetsTheOrdinaryQuestion() {
        assertEquals(QUESTION, step(30, false, false, false));
        assertEquals("refused once: Android shows it again", QUESTION, step(34, false, true, true));
        assertEquals("Android shows it no more: a tap must not do nothing", APP_PAGE, step(34, false, true, false));
    }

    @Test
    public void whoPlaysWithTheOrdinaryPermissionIsNotSentToThePageAgain() {
        assertTrue("never offered yet", AgvnStorageAccess.offerPage(false, true, false));
        assertFalse(AgvnStorageAccess.offerPage(false, true, true));
        assertTrue("the ordinary one was taken back", AgvnStorageAccess.offerPage(false, false, true));
        assertFalse("he has it", AgvnStorageAccess.offerPage(true, true, false));
    }

    @Test
    public void olderAndroidsHaveNoSuchPage() {
        assertEquals(QUESTION, step(28, true, false, false));
        assertEquals(QUESTION, step(29, true, true, true));
        assertEquals(APP_PAGE, step(29, true, true, false));
    }
}
