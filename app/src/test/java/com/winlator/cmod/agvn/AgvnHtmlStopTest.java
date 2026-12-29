/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.util.Collections;
import java.util.Properties;

/** The bar over a web game that an error stopped: what it offers, and in which order. */
public class AgvnHtmlStopTest {
    @BeforeClass
    public static void load() throws IOException {
        if (AgvnDoctorTest.catalog == null) AgvnDoctorTest.load();
    }

    /** The library's problem for a web game stopped by {@code error} (window.__agvnFatal). */
    private static AgvnProblemCatalog.Finding found(String error) {
        Properties p = new Properties();
        p.setProperty(AgvnLightSession.RUNNER, AgvnHtmlGame.RUNNER_HTML);
        p.setProperty(AgvnLightSession.STARTED, "1");
        p.setProperty(AgvnLightSession.ERROR, error);
        return AgvnDoctorTest.catalog.find(AgvnLightDoctor.evidence(p, null, null));
    }

    @Test
    public void windowsFirstButTheLogsForAnElectronGame() {
        AgvnProblemCatalog.Finding script = found("TypeError: x is not a function (main.js:3)");
        assertEquals("[run-windows, send-logs]", AgvnHtmlStop.offers(script.fixes(), false, false, false).toString());
        assertEquals("[send-logs, run-windows]", AgvnHtmlStop.offers(script.fixes(), true, false, false).toString());
        // an Electron game that needs its main script: that first, Windows only as one more thing to try
        assertEquals("[main-part, send-logs, run-windows]", AgvnHtmlStop.offers(script.fixes(), true, false, true).toString());
    }

    @Test
    public void noWindowsWithoutAnExeOrOnceTriedInVain() { // AgvnFixes.applicable leaves it out then
        assertEquals("[send-logs]", AgvnHtmlStop.offers(Collections.singletonList("send-logs"), false, false, false).toString());
        assertEquals("[send-logs]", AgvnHtmlStop.offers(Collections.emptyList(), true, false, false).toString());
    }

    @Test
    public void anOldWebViewIsUpdatedFirst() {
        AgvnProblemCatalog.Finding script = found("SyntaxError: Unexpected token '?' (main.js:3)");
        assertEquals("[update-webview, run-windows, send-logs]", AgvnHtmlStop.offers(script.fixes(), false, true, false).toString());
        assertEquals("[update-webview, send-logs]", AgvnHtmlStop.offers(Collections.emptyList(), false, true, false).toString());
    }

    @Test
    public void aFileTheGameLacksIsMissingOnWindowsToo() { // as html-compat.js names it, for MV and MZ
        AgvnProblemCatalog.Finding file = found("Failed to load: data/Map001.json");
        assertEquals(AgvnHtmlStop.FILES, file.id());
        assertEquals("[send-logs]", AgvnHtmlStop.offers(file.fixes(), false, false, false).toString());
        assertEquals(AgvnHtmlStop.FILES, found("Failed to load: effects/Fire1.efkefc").id()); // MZ's animations
        assertEquals("light-script-error", found("Failed to load: js/main.js").id()); // a page game's own script
    }
}
