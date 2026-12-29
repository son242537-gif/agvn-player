/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

/** FEX's two other ways to watch code that changes itself, offered only where FEX would not run a game's own code. */
public class AgvnSmcFixTest {
    @Test
    public void lastAndOnlyForThatCrash() throws Exception {
        AgvnDoctorTest.load();
        for (AgvnProblemCatalog.Problem p : AgvnDoctorTest.catalog.all()) {
            boolean noExec = p.id.equals("emulator-noexec") || p.id.equals("emulator-noexec-crt");
            assertEquals(p.id, noExec, p.fixes.contains(AgvnSmcFix.OFF));
            assertEquals(p.id, noExec, p.fixes.contains(AgvnSmcFix.FULL));
            if (!noExec) continue;
            int end = p.fixes.size();
            assertEquals("the quick one, the slow one, then the logs",
                    Arrays.asList(AgvnSmcFix.OFF, AgvnSmcFix.FULL, "send-logs"), p.fixes.subList(end - 3, end));
        }
    }

    @Test
    public void neverByItself() {
        for (String id : Arrays.asList(AgvnSmcFix.OFF, AgvnSmcFix.FULL)) {
            assertFalse(AgvnAutoRules.FIXES.contains(id) || AgvnAutoRules.SLOWER.contains(id));
            assertFalse("the game's own code, not the phone", AgvnFixMemory.OF_THE_PHONE.contains(id));
            assertFalse("a setting of Wine's", AgvnFixes.fits(id, AgvnHtmlGame.RUNNER_RGSS));
        }
    }

    @Test
    public void theValuesFexKnows() throws Exception {
        String known = new String(Files.readAllBytes(new File("src/main/assets/fexcore_env_vars.json").toPath()),
                StandardCharsets.UTF_8);
        List<String> values = Arrays.asList(AgvnSmcFix.value(AgvnSmcFix.OFF), AgvnSmcFix.value(AgvnSmcFix.FULL));
        assertEquals(Arrays.asList("none", "full"), values);
        String line = known.substring(known.indexOf(AgvnSmcFix.VAR));
        line = line.substring(0, line.indexOf('}'));
        for (String value : values) assertTrue(line, line.contains("\"" + value + "\""));
        assertEquals("WINEESYNC=1 FEX_SMCCHECKS=none",
                AgvnLockFixes.withVar("WINEESYNC=1 FEX_SMCCHECKS=full", AgvnSmcFix.VAR, "none"));
    }
}
