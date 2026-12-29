/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** A game stopped twice by the same problem: its next start tries a fix, which stays when it helps and goes when not. */
public class AgvnAutoFixTest extends AgvnAutoFixGame {
    @Test
    public void theSecondFailureOfAKindHasTheNextStartTryAFixAndItStaysWhenTheGameRuns() {
        assertNull("once: only the buttons, as before", fails("froze-waiting", froze(5)));
        assertEquals("an ordinary start", 0, tap());
        assertEquals("the first of its fixes that the app may try", AgvnUnityGc.FIX, fails("froze-waiting", froze(5)));
        assertEquals("nothing on the game before the player taps Chơi", "WINEDEBUG=-all", game.get("envVars"));

        assertEquals(1, tap());
        assertEquals(AgvnUnityGc.FIX, game.get("envVars"));
        assertEquals(AgvnUnityGc.FIX, AgvnRepair.label(state)); // the line on the screen names it
        assertEquals("a minute of play", 1, ends(good(300), false));
        assertEquals("the fix stays", AgvnUnityGc.FIX, game.get("envVars"));
        assertTrue("and nothing of the trial is left", AgvnRepair.trying(state).isEmpty() && AgvnRepair.before(state).isEmpty());
        AgvnGoodConfig.setGood(state, AgvnGoodConfig.snapshot(this::extra));
        assertEquals(0, AgvnAutoRules.times(state));
        assertEquals("the next start is an ordinary one", 0, tap());
        assertNull("counted from one again", fails("froze-waiting", froze(5)));
    }

    @Test
    public void aFixThatDoesNotHelpGoesBackWholeAndTheNextIsTriedUntilNoneIsLeft() {
        Map<String, String> before = new HashMap<>(game);
        fails("froze-waiting", froze(5));
        List<String> tried = new ArrayList<>();
        for (String next = fails("froze-waiting", froze(5)); next != null; next = box("froze-waiting")) {
            tried.add(next);
            assertEquals(1, tap());
            assertFalse("the fix is on the game", before.equals(game));
            assertEquals(-1, ends(froze(5), true));
            assertEquals("all as before", before, game);
            assertTrue(AgvnRepair.trying(state).isEmpty());
        }
        assertEquals(Arrays.asList(AgvnUnityGc.FIX, AgvnLockFixes.ORDER, AgvnLockFixes.ESYNC, "emulator-stable",
                AgvnPresentSync.FIX_NO_WAIT), tried);
        assertEquals("only the buttons are left", 0, tap());
        assertNull("and it does not begin anew", fails("froze-waiting", froze(5)));
    }

    /** Five of the games players send logs of: what the third start tries, and what the fourth when that did not help. */
    @Test
    public void fiveGamesThatFailOften() {
        String[][] five = {
                {"godot-opengl", "godot-renderer", "godot-angle"}, // Godot, no OpenGL driver
                {"vulkan-crash", "wrapper-constants", "wrapper-clip"}, // Mali, a crash creating a shader
                {"unity-crash", "unity-quality-own", "emulator-stable"},
                {"directx", "dxvk-other", "driver-other"}, // DirectX not to its liking
                {"wine-gone", AgvnLockFixes.ESYNC, null}, // Wine that ended before the game came up
        };
        for (String[] one : five) {
            state = new Properties();
            game.remove(AgvnAutoRules.EXTRA);
            AgvnEvidence end = one[0].equals("wine-gone") ? never() : crash(12);
            assertNull(one[0], fails(one[0], end));
            assertEquals(one[1], fails(one[0], end));
            assertEquals(1, tap());
            assertEquals(-1, ends(end, true));
            assertEquals(one[2], box(one[0]));
        }
    }

    @Test
    public void anEndThatTellsNothingLeavesTheFixOnTrialAndAStartThatNeverCameUpDoesNot() {
        fails("directx", crash(12));
        fails("directx", crash(12));
        assertEquals(1, tap());
        assertEquals("the player left after 20 s", 0, ends(left(20), false));
        assertEquals("tried on", 1, tap());
        assertEquals("dxvk-other", AgvnRepair.trying(state));
        game.put(AgvnSafeStart.EXTRA_PENDING, "1"); // no frame, and the app was swiped away: no end was seen
        assertEquals(-1, tap());
        assertNull("as before the fix", game.get("dxwrapperConfig"));
        assertNull("this start is an ordinary one", game.get(AgvnAutoRules.EXTRA));
        game.remove(AgvnSafeStart.EXTRA_PENDING);
        assertEquals("the next fix after the next failure", "driver-other", fails("directx", crash(12)));
    }

    /** "Tra tệp nhanh" off is the third start's trial after two that did not come up: one thing at a time. */
    @Test
    public void theStartWithoutTheLibraryComesFirst() {
        assertFalse(AgvnSafeStart.tries(this::extra));
        game.put(AgvnSafeStart.EXTRA_PENDING, "1");
        assertFalse("one miss", AgvnSafeStart.tries(this::extra));
        game.put(AgvnSafeStart.EXTRA_MISSES, "1");
        assertTrue("two: the next start is that trial", AgvnSafeStart.tries(this::extra));
        game.put(AgvnSafeStart.EXTRA_STATE, "try"); // it did not come up either
        assertFalse("now a fix may be tried", AgvnSafeStart.tries(this::extra));
        game.put(AgvnSafeStart.EXTRA_STATE, "silent"); // Wine hung: two starts without the library
        game.remove(AgvnSafeStart.EXTRA_MISSES);
        assertTrue(AgvnSafeStart.tries(this::extra));
        game.put(AgvnSafeStart.EXTRA_STATE, "keep");
        assertFalse("known to help: no trial", AgvnSafeStart.tries(this::extra));
    }

    @Test
    public void wherItHangs() throws Exception {
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        String doctor = read(dir + "AgvnDoctor.java");
        int own = doctor.indexOf("AgvnAutoFix.ended(ctx, s, ev, now)) return;");
        assertTrue("the app's own trial is judged before the player's", own > 0 && own < doctor.indexOf("AgvnRepairEnd.afterGame(ctx, s, ev, now)) return;"));
        int counted = doctor.indexOf("AgvnAutoFix.failed(s, state, f, ev, now, timed);");
        assertTrue("counted before the library asks", counted > 0 && counted < doctor.lastIndexOf("AgvnDoctorStore.ask(ctx, s, f);"));
        assertTrue("the player's trial alone is asked about", read(dir + "AgvnRepairAsk.java").contains("|| AgvnAutoRules.on(state)) return;"));
        assertTrue(read(dir + "AgvnRepairEnd.java").contains("if (AgvnAutoRules.on(state)) return false;"));
        assertTrue("one place for all the app does by itself", read(dir + "AgvnAutoStart.java").contains("AgvnAutoFix.atLaunch(a, s, own)"));
        assertTrue("the player can say no in the same box", read(dir + "AgvnDoctorDialog.java").contains("AgvnAutoStart.set(a, s, false);"));
        assertTrue("any other button of it is what the next start does", read(dir + "AgvnDoctorDialog.java")
                .contains("AgvnAutoRules.unplan(s::putExtra, state);"));
        assertTrue(read(dir + "AgvnAutoFix.java").contains("!timed || AgvnAutoRules.surelyAtStart(ev);"));
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File(file).toPath()), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
}
