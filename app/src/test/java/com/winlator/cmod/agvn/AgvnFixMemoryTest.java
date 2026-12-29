/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;

/** The fix that ended a problem on this phone is the first tried when another game has the same problem. */
public class AgvnFixMemoryTest {
    private static final String PROBLEM = "report-artifacts";
    private final Properties phone = new Properties();

    private static AgvnFixes.Fix fix(String id, String to) {
        return new AgvnFixes.Fix(id, id, to);
    }

    private String order(AgvnFixes.Fix... fixes) {
        List<AgvnFixes.Fix> list = new ArrayList<>(Arrays.asList(fixes));
        AgvnFixMemory.order(phone, PROBLEM, list);
        assertEquals("none is lost", fixes.length, list.size());
        return list.stream().map(f -> f.id).collect(Collectors.joining(" "));
    }

    @Test
    public void whatWorkedOnThisPhoneComesFirst() {
        AgvnFixes.Fix lrz = fix("turnip-nolrz", "nolrz"), driver = fix("driver-other", "System"), logs = fix("send-logs", null);
        assertEquals("turnip-nolrz driver-other send-logs", order(lrz, driver, logs));
        assertTrue(AgvnFixMemory.note(phone, PROBLEM, "driver-other=System", true));
        assertFalse("written once", AgvnFixMemory.note(phone, PROBLEM, "driver-other=System", true));
        assertEquals("driver-other turnip-nolrz send-logs", order(lrz, driver, logs));
        assertEquals("behind a new start alone", "start-again driver-other turnip-nolrz",
                order(fix(AgvnStartHang.FIX, null), lrz, driver));
        assertEquals("the other driver is another fix", "turnip-nolrz driver-other",
                order(lrz, fix("driver-other", "turnip26.2.0")));
        List<AgvnFixes.Fix> black = new ArrayList<>(Arrays.asList(lrz, driver));
        AgvnFixMemory.order(phone, "report-black", black);
        assertEquals("another problem", "turnip-nolrz", black.get(0).id);
    }

    @Test
    public void aFixThatDoesNotHelpTheNextGameIsForgotten() {
        AgvnFixMemory.note(phone, PROBLEM, "driver-other=System", true);
        assertFalse("another fix failed", AgvnFixMemory.note(phone, PROBLEM, "dxvk-other=1.10.3", false));
        assertTrue(AgvnFixMemory.note(phone, PROBLEM, "driver-other=System", false));
        assertTrue(phone.isEmpty());
    }

    /** What goes by the game, or makes every game slow, says nothing of the phone. */
    @Test
    public void onlyFixesOfThePhoneAreKept() {
        for (String id : Arrays.asList("reset", "restore-good", "mods-off", "locale-ja", AgvnExe64.FIX, "quality-down",
                "rgss-light", "wined3d", "emulator-stable", AgvnLockFixes.ESYNC, AgvnTurnipChips.FLUSH))
            assertFalse(id, AgvnFixMemory.note(phone, PROBLEM, id + "=", true));
        assertTrue(phone.isEmpty());
        for (String id : AgvnFixMemory.OF_THE_PHONE) assertFalse(id, AgvnFixes.fits(id, AgvnHtmlGame.RUNNER_RGSS)
                && !id.equals("audio-other"));
    }

    @Test
    public void aButtonOfTheLibraryIsJudgedByTheNextSessionThatHadIt() {
        Map<String, String> was = new HashMap<>(), now = new HashMap<>();
        now.put("envVars", "TU_DEBUG=nolrz");
        AgvnFixes.Fix lrz = fix("turnip-nolrz", "nolrz");
        Properties state = new Properties();
        assertNull("no button", AgvnFixMemory.helped(state, now, true, null));
        AgvnFailedFix.putOn(state, lrz, was, now);
        AgvnFixMemory.pressed(state, "gpu-lost", lrz);
        assertEquals(true, AgvnFixMemory.helped(state, now, true, null));
        assertEquals("the same problem again", false, AgvnFixMemory.helped(state, now, false, "gpu-lost"));
        assertNull("another one", AgvnFixMemory.helped(state, now, false, "memory"));
        assertNull("closed at once", AgvnFixMemory.helped(state, now, false, null));
        assertNull("the game ran without it", AgvnFixMemory.helped(state, was, true, null));
        AgvnFailedFix.putOn(state, fix("dxvk-other", "1.10.3"), now, Collections.singletonMap("dxwrapperConfig", "version=1.10.3"));
        assertNull("another fix came since", AgvnFixMemory.helped(state,
                Collections.singletonMap("dxwrapperConfig", "version=1.10.3"), true, null));
    }
}
