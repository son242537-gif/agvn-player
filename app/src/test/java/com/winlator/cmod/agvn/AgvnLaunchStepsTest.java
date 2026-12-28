/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** A log says which step of a slow start was slow. */
public class AgvnLaunchStepsTest {
    @Test
    public void eachStepAndTheWhole() {
        AgvnLaunchSteps.begin(1000);
        AgvnLaunchSteps.done("cấu hình", 1210);
        AgvnLaunchSteps.done("registry, phông", 1210);
        AgvnLaunchSteps.done("driver đồ họa", 1500);
        assertEquals("Các bước mở game (ms): cấu hình 210 · registry, phông 0 · driver đồ họa 290 · chạy Wine 60 · cộng 560",
                AgvnLaunchSteps.wineRuns(1560));
        AgvnLaunchSteps.window(5560);
        assertEquals("Game đã lên, tính từ lúc chạy Wine (ms): cửa sổ đầu tiên 4000 · khung hình đầu tiên 9000",
                AgvnLaunchSteps.up(10560));
    }

    @Test
    public void theNextGameBeginsAnew() {
        AgvnLaunchSteps.begin(1000);
        AgvnLaunchSteps.done("cấu hình", 2000);
        AgvnLaunchSteps.window(3000);
        AgvnLaunchSteps.begin(50_000);
        assertEquals("Các bước mở game (ms): chạy Wine 5 · cộng 5", AgvnLaunchSteps.wineRuns(50_005));
        assertEquals("a Ren'Py game its log says is up", "Game đã lên, tính từ lúc chạy Wine (ms): không rõ", AgvnLaunchSteps.up(0));
    }

    /** ldd ran at every start and the start waited for it: what it printed went to logcat only. */
    @Test
    public void theLaunchWaitsForNoToolItDoesNotRead() throws IOException {
        String main = "src/main/java/com/winlator/cmod/";
        String launcher = read(main + "xenvironment/components/GuestProgramLauncherComponent.java");
        assertFalse(launcher.contains("\"ldd ") || launcher.contains(".waitFor()"));
        String screen = read(main + "XServerDisplayActivity.java");
        int begin = screen.indexOf("AgvnLaunchSteps.begin()"), wine = screen.indexOf("AgvnLaunchSteps.wineRuns()");
        assertTrue("the line is written once Wine was started", begin > 0 && wine > screen.indexOf("environment.startEnvironmentComponents()"));
    }

    private static String read(String path) throws IOException {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }
}
