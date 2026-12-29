/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

/** What a web game's page gets that games ran without ({@link AgvnHtmlChoices}); the scripts: tests/browser/tyrano_cases.js. */
public class AgvnHtmlChoicesTest {
    @Test
    public void onlyAnErrorNobodyCaughtIsAReason() {
        assertTrue(AgvnHtmlChoices.error("Uncaught TypeError: a is not a function (/tyrano/libs.js:3)"));
        assertTrue(AgvnHtmlChoices.error("Uncaught (in promise) Error: x (/:0)"));
        assertFalse(AgvnHtmlChoices.error("Uncaught (in promise) AbortError: The play() request was interrupted by a call to pause(). (/:0)"));
        assertFalse(AgvnHtmlChoices.error("Failed to load resource: the server responded with a status of 404 (Not Found) (/a.png:0)"));
    }

    @Test
    public void aGameAddedAgainKeepsTheDayItCame() {
        assertTrue(Arrays.asList(AgvnGameImporter.KEPT_EXTRAS).contains(AgvnHtmlChoices.EXTRA));
    }
}
