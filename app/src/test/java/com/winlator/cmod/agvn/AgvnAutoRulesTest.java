/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** What counts as the same failure twice, and which fixes the app may try by itself. */
public class AgvnAutoRulesTest extends AgvnAutoFixGame {
    @Test
    public void anotherProblemOtherSettingsOrAGameThatGotGoingBeginAnew() {
        fails("crash", crash(12));
        assertNull("another problem", fails("froze-waiting", froze(5)));
        assertNull("and back", fails("crash", crash(12)));
        game.put("dxwrapperConfig", "version=1.10.3");
        assertNull("the player changed the settings", fails("crash", crash(12)));
        assertNull("it had played for minutes", fails("crash", crash(400)));
        assertNull("so this is the first again", fails("crash", crash(12)));
        assertNull("a phone that ended the app, or a game the app had stopped, tells nothing of the start",
                fails("crash", stopped(crash(12))));
        assertNull(fails("crash", crash(12)));
        assertEquals("dxvk-other", fails("crash", crash(12)));
    }

    @Test
    public void whatThePlayerSetsIsNeverOverruled() {
        fails("directx", crash(12));
        assertEquals("dxvk-other", fails("directx", crash(12)));
        game.put("dxwrapper", "wined3d"); // set in "Cấu hình" before the next tap
        assertEquals("the plan was for other settings", 0, tap());
        assertNull(game.get("dxwrapperConfig"));

        fails("directx", crash(12));
        fails("directx", crash(12));
        assertEquals(1, tap());
        assertEquals("told nothing", 0, ends(left(20), false));
        game.put("fexcorePreset", "PERFORMANCE"); // while the fix is on trial
        Map<String, String> now = new HashMap<>(game);
        assertEquals(0, tap());
        now.remove(AgvnAutoRules.EXTRA);
        assertEquals("all stays as the player has it", now, game);
        assertTrue(AgvnRepair.trying(state).isEmpty());
    }

    @Test
    public void onlyWhatCanBeTakenBackAndNothingThatSlowsAGameThatRan() {
        Set<String> known = new TreeSet<>(), may = new TreeSet<>(AgvnAutoRules.FIXES);
        for (AgvnProblemCatalog.Problem p : catalog.all()) known.addAll(p.fixes);
        may.addAll(AgvnAutoRules.SLOWER);
        assertEquals("each id once", AgvnAutoRules.FIXES.size() + AgvnAutoRules.SLOWER.size(), may.size());
        assertEquals(new TreeSet<>(SETS.keySet()), may);
        for (String id : may) {
            assertTrue(id + ": a fix of the list, or DXVK's old one", known.contains(id));
            assertTrue(id + " goes back with the others", AgvnRepair.keys().contains(SETS.get(id)));
            assertFalse(id + " is one of Windows' settings", AgvnFixes.fits(id, AgvnHtmlGame.RUNNER_RGSS));
        }
        for (String never : Arrays.asList("reset", "run-windows", AgvnWine10Fix.ID, AgvnWine11Fix.ID, "wine-old", "wine-mono",
                "quality-down", "mods-off", AgvnExe64.FIX, AgvnExeMain.FIX, AgvnDllProxy.FIX, AgvnMlangFix.FIX, "rgss-light",
                "easyrpg-light", "page-light", "godot-light", AgvnRenpyWine.LIGHT, "send-logs", "app-settings"))
            assertFalse(never, may.contains(never));

        List<AgvnFixes.Fix> fixes = Arrays.asList(fix("emulator-stable"), fix("mods-off"), fix("dxvk-other"));
        AgvnAutoRules.count(state, "crash", Collections.emptyMap(), true, "s");
        AgvnAutoRules.count(state, "crash", Collections.emptyMap(), true, "s");
        assertEquals("emulator-stable", AgvnAutoRules.next(state, "crash", "s", fixes, false).id);
        assertEquals("it ran well with these very settings", "dxvk-other",
                AgvnAutoRules.next(state, "crash", "s", fixes, true).id);
        assertNull("the box is about another problem", AgvnAutoRules.next(state, "no-start", "s", fixes, false));
        assertNull("other settings", AgvnAutoRules.next(state, "crash", "t", fixes, false));
    }

    @Test
    public void theValuesOfTheProblemsTextsAreKept() {
        AgvnAutoRules.count(state, "missing-dll", Collections.singletonMap("1", "d3dx9_43.dll"), true, "s");
        assertEquals(Collections.singletonMap("1", "d3dx9_43.dll"), AgvnAutoRules.params(state));
        AgvnAutoRules.count(state, "crash", Collections.emptyMap(), true, "s");
        assertTrue(AgvnAutoRules.params(state).isEmpty());
        assertFalse(AgvnAutoRules.settings(1, AgvnGoodConfig.snapshot(this::extra))
                .equals(AgvnAutoRules.settings(2, AgvnGoodConfig.snapshot(this::extra)))); // another Wine
        String now = settings();
        game.put("hudMode", "2");
        game.put(AgvnLayouts.EXTRA_PROFILE, "7");
        assertEquals("keys and HUD, changed while playing, are no other settings", now, settings());
    }
}
