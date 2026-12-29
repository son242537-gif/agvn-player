/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A slow game while it plays, and whether it drew its own window at all. */
public class AgvnSlowWatchTest {
    private static List<AgvnSlowWatch.Sample> steady(float fps, int gpu, double cpu) {
        List<AgvnSlowWatch.Sample> window = new ArrayList<>();
        for (int i = 0; i < AgvnSlowWatch.WINDOW; i++) window.add(new AgvnSlowWatch.Sample(fps, gpu, cpu));
        return window;
    }

    @Test
    public void whatIsBusyWhenTheGameIsSlow() {
        assertEquals("slow-gpu", AgvnSlowWatch.verdict(steady(16.3f, 100, 0.4), 24, AgvnSlowWatch.SLOW_FPS)); // the Adreno 620 title screen
        assertEquals("slow-cpu", AgvnSlowWatch.verdict(steady(14, -1, 0.97), 0, AgvnSlowWatch.SLOW_FPS));
        assertEquals("slow-cpu", AgvnSlowWatch.verdict(steady(14, 40, 0.97), 0, AgvnSlowWatch.SLOW_FPS));
        assertEquals("slow", AgvnSlowWatch.verdict(steady(14, -1, 0.5), 0, AgvnSlowWatch.SLOW_FPS)); // the CPU is idle: likely the GPU
        assertEquals("slow-unknown", AgvnSlowWatch.verdict(steady(14, -1, -1), 0, AgvnSlowWatch.SLOW_FPS)); // an HTML page
        assertNull("GPU idle, CPU idle: the game holds its own pace", AgvnSlowWatch.verdict(steady(14, 30, 0.5), 0, AgvnSlowWatch.SLOW_FPS));
        assertNull("smooth", AgvnSlowWatch.verdict(steady(30, 100, 0.5), 0, AgvnSlowWatch.SLOW_FPS));
        assertNull("the player's own cap", AgvnSlowWatch.verdict(steady(14.5f, 100, 0.5), 15, AgvnSlowWatch.SLOW_FPS));
        assertNull("not a minute yet", AgvnSlowWatch.verdict(steady(14, 100, 0.5).subList(0, 6), 0, AgvnSlowWatch.SLOW_FPS));
        List<AgvnSlowWatch.Sample> still = steady(14, 100, 0.5);
        still.set(3, new AgvnSlowWatch.Sample(0, 5, 0.01)); // a visual novel waiting for a tap
        assertNull(AgvnSlowWatch.verdict(still, 0, AgvnSlowWatch.SLOW_FPS));
        assertEquals(-1, AgvnSlowWatch.median(steady(14, -1, -1), 'g'), 0);
        assertEquals(16.3, AgvnSlowWatch.median(steady(16.3f, 100, 0.4), 'f'), 0.01);
    }

    @Test
    public void aGameThatKeepsItsOwnFrameRateIsNotSlow() {
        // 19.97 frames a second all along, its busiest thread at 17%, no word on the GPU (17/12/2026)
        assertNull(AgvnSlowWatch.verdict(steady(19.97f, -1, 0.17), 0, AgvnSlowWatch.SLOW_FPS));
        List<AgvnSlowWatch.Sample> window = steady(15.1f, -1, 0.3);
        for (int i = 4; i < 7; i++) window.set(i, new AgvnSlowWatch.Sample(9, -1, 0.9)); // it loaded a scene
        assertNull(AgvnSlowWatch.verdict(window, 0, AgvnSlowWatch.SLOW_FPS));
        window.set(8, new AgvnSlowWatch.Sample(17.2f, -1, 0.3));
        assertEquals("one that wavers", "slow", AgvnSlowWatch.verdict(window, 0, AgvnSlowWatch.SLOW_FPS));
        assertEquals("a thread at work most of the time", "slow",
                AgvnSlowWatch.verdict(steady(19.97f, -1, 0.7), 0, AgvnSlowWatch.SLOW_FPS));
        assertEquals("a GPU at its limit", "slow-gpu",
                AgvnSlowWatch.verdict(steady(19.97f, 99, 0.17), 0, AgvnSlowWatch.SLOW_FPS));
        assertEquals("a \"Chạy nhẹ\" game made for 60", "slow",
                AgvnSlowWatch.verdict(steady(19.97f, -1, 0.17), 0, 60 * AgvnLightSlow.SLOW_SHARE));
    }

    @Test
    public void gpuLoadFiles() {
        assertEquals(45, AgvnGpuLoad.parse("/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage", "45 %\n"));
        assertEquals(26, AgvnGpuLoad.parse("/sys/class/kgsl/kgsl-3d0/gpubusy", "  123   456\n"));
        assertEquals(-1, AgvnGpuLoad.parse("/sys/class/kgsl/kgsl-3d0/gpubusy", "0 0"));
        assertEquals(37, AgvnGpuLoad.parse("/sys/class/misc/mali0/device/utilization", "37"));
        assertEquals(100, AgvnGpuLoad.parse("/sys/module/ged/parameters/gpu_loading", "250"));
        assertEquals(37, AgvnGpuLoad.parse("/sys/class/devfreq/gpu/load", "37@585000000Hz"));
        assertEquals(64, AgvnGpuLoad.parse("/proc/mtk_mali/utilization", "ACTIVE=64 IDLE=36 "));
        assertEquals(-1, AgvnGpuLoad.parse("/sys/kernel/gpu/gpu_busy", "n/a"));
        assertEquals(-1, AgvnGpuLoad.parse("/sys/kernel/gpu/gpu_busy", null));
        // Mali's gpuinfo counts GPU milliseconds: two readings 1 s apart with 400 ms of GPU time is 40%
        AgvnGpuLoad mali = new AgvnGpuLoad();
        assertEquals(-1, mali.sample("/sys/class/misc/mali0/device/gpuinfo", "Mali-G57 1000", 5_000));
        assertEquals(40, mali.sample("/sys/class/misc/mali0/device/gpuinfo", "Mali-G57 1400", 6_000));
        assertTrue(AgvnGpuLoad.looksLikeGpu("/sys/class/devfreq/13000000.mali"));
        assertTrue(AgvnGpuLoad.looksLikeGpu("/sys/class/devfreq/3d00000.qcom,kgsl-3d0"));
        assertFalse(AgvnGpuLoad.looksLikeGpu("/sys/class/devfreq/ddr"));
    }

    @Test
    public void lightGamesAgainstTheirOwnFrameRate() {
        // RPG Maker XP runs 40 frames a second: 28 is slow there, a Windows game at 28 is not
        assertEquals("slow-cpu", AgvnSlowWatch.verdict(steady(28, -1, 0.95), 0, 40 * AgvnLightSlow.SLOW_SHARE));
        assertNull(AgvnSlowWatch.verdict(steady(28, -1, 0.95), 0, AgvnSlowWatch.SLOW_FPS));
        // Ren'Py has no frame rate while nothing moves: only a thread busy all the time counts
        assertEquals("slow-cpu", AgvnSlowWatch.verdict(steady(-1, -1, 0.97), 0, AgvnSlowWatch.SLOW_FPS));
        assertNull(AgvnSlowWatch.verdict(steady(-1, 90, 0.6), 0, AgvnSlowWatch.SLOW_FPS));
        List<AgvnSlowWatch.Sample> moving = steady(-1, 97, 0.4);
        for (int i = 0; i < 5; i++) moving.set(i, new AgvnSlowWatch.Sample(9, 97, 0.4));
        assertNull("slow at times", AgvnLightSlow.verdict(moving, -1));
        moving.set(8, new AgvnSlowWatch.Sample(11, 97, 0.4));
        assertEquals("slow whenever something moves", "slow-gpu", AgvnLightSlow.verdict(moving, -1));
    }

    @Test
    public void aGodotGameTellsItsFrames() {
        AgvnFrameRate rate = new AgvnFrameRate();
        assertEquals("not known yet", -1, rate.now(0));
        long now = 10_000;
        for (int i = 0; i < 100; i++) rate.drew(now += 80);
        assertEquals(13, rate.now(now));
        for (int i = 0; i < 100; i++) rate.drew(now += 16);
        assertEquals(63, rate.now(now + 500));
        assertEquals("paused", 0, rate.now(now + 60_000));
        rate.drew(now += 60_000);
        for (int i = 0; i < 100; i++) rate.drew(now += 20);
        assertEquals("the pause is not one long frame", 50, rate.now(now));
        // the weak GPU nothing told of before, and a phone so slow that the picture nearly stands
        assertEquals("slow-gpu", AgvnLightSlow.verdict(steady(12, 98, 0.4), -1));
        assertEquals("slow-cpu", AgvnLightSlow.verdict(steady(3, 40, 0.98), -1));
        assertNull("a scene that waits", AgvnLightSlow.verdict(steady(1, 5, 0.1), -1));
        assertNull("30 frames a second of its own", AgvnLightSlow.verdict(steady(30, 98, 0.98), -1));
        assertEquals(24, AgvnGodotLight.targetFps(new String[]{"--main-pack", "a.pck", "--max-fps", "24"}));
        assertNull("kept to the player's cap", AgvnLightSlow.verdict(steady(19, 98, 0.4), 24));
        assertEquals("a cap says nothing of a game's own rate", -1, AgvnGodotLight.targetFps(new String[]{"--max-fps", "60"}));
        assertEquals(-1, AgvnGodotLight.targetFps(new String[]{"--fullscreen"}));
        assertEquals(-1, AgvnGodotLight.targetFps(null));
    }

    @Test
    public void theBarSaysTheFrameRateOnlyWhenThereIsOne() throws Exception {
        if (AgvnDoctorTest.catalog == null) AgvnDoctorTest.load();
        AgvnProblemCatalog.Finding renpy = AgvnDoctorTest.catalog.finding("slow-cpu", AgvnSlowWatch.params(steady(-1, -1, 0.97)));
        assertEquals("Game đang chạy chậm", renpy.title());
        assertTrue(renpy.cause(), renpy.cause().contains("97%"));
        AgvnProblemCatalog.Finding windows = AgvnDoctorTest.catalog.finding("slow-gpu", AgvnSlowWatch.params(steady(16.3f, 100, 0.4)));
        assertEquals("Game đang chạy chậm (16 FPS)", windows.title());
    }

    @Test
    public void busiestThreadInCores() {
        Map<String, Long> before = new HashMap<>(), after = new HashMap<>();
        before.put("100/100", 1000L);
        before.put("100/101", 50L);
        after.put("100/100", 1450L); // 450 ticks in 5 s at 100 ticks/s: 0.9 of a core
        after.put("100/101", 100L);
        after.put("100/102", 999L); // a new thread: no earlier reading, not counted
        assertEquals(0.9, AgvnLoadProbe.busiest(before, after, 5000, 100), 1e-9);
        assertEquals(-1, AgvnLoadProbe.busiest(new HashMap<>(), after, 5000, 100), 0);
    }

    @Test
    public void onlyTheGamesOwnWindowCounts() {
        AgvnSessionTrack.start(1_000);
        for (int i = 0; i < 50; i++) AgvnSessionTrack.onWindowUpdate(300, 150, 854, 480, true); // an error box
        assertFalse(AgvnSessionTrack.bigWindowSeen());
        assertFalse(AgvnSessionTrack.started());
        for (int i = 0; i < 50; i++) AgvnSessionTrack.onWindowUpdate(854, 480, 854, 480, false); // not an application window
        assertFalse(AgvnSessionTrack.started());
        for (int i = 0; i < AgvnSessionTrack.STARTED_UPDATES; i++) AgvnSessionTrack.onWindowUpdate(640, 480, 1280, 720, true);
        assertTrue("a 640×480 window on a 1280×720 screen is the game's", AgvnSessionTrack.started());
        assertEquals(AgvnSessionTrack.STARTED_UPDATES, AgvnSessionTrack.takeFrames());
        assertEquals(0, AgvnSessionTrack.takeFrames());
        assertEquals(9, AgvnSessionTrack.seconds(10_500));
    }

    @Test
    public void presentedFramesCountForTheFps() {
        AgvnSessionTrack.start(1_000);
        for (int i = 0; i < 125; i++) AgvnSessionTrack.onPresent(); // DXVK at 25 FPS for 5 s: its window gets none
        assertEquals(125, AgvnSessionTrack.takeFrames());
        assertTrue(AgvnSessionTrack.showedFrames());
        assertEquals(0, AgvnSessionTrack.takeFrames());
    }

    @Test
    public void whoEndedTheGame() {
        AgvnSessionTrack.start(0);
        AgvnSessionTrack.wineEnded(); // the game closed itself
        AgvnSessionTrack.exitStarted();
        assertTrue(AgvnSessionTrack.endedByGame());
        assertFalse(AgvnSessionTrack.playerQuit());
        AgvnSessionTrack.start(0);
        AgvnSessionTrack.exitStarted(); // "Thoát" in the menu, then Wine ends because it is stopped
        AgvnSessionTrack.wineEnded();
        assertTrue(AgvnSessionTrack.playerQuit());
        assertFalse(AgvnSessionTrack.endedByGame());
    }

    @Test
    public void theLastMinuteTellsWhatTheGameDid() {
        List<AgvnSlowWatch.Sample> window = new ArrayList<>();
        window.add(new AgvnSlowWatch.Sample(30.4f, -1, 0.42));
        window.add(new AgvnSlowWatch.Sample(0, -1, 1.0));
        window.add(new AgvnSlowWatch.Sample(0, -1, 0.99));
        assertEquals("Phút cuối của game (mỗi 5 giây): FPS 30 0 0; luồng bận nhất (% một nhân) 42 100 99;"
                + " không vẽ khung nào trong 10 giây cuối", AgvnSlowWatch.lastMinute(window));
        window.add(new AgvnSlowWatch.Sample(24, 35, 0.5));
        assertEquals("drawing again at the end; the GPU where the phone tells",
                "Phút cuối của game (mỗi 5 giây): FPS 30 0 0 24; luồng bận nhất (% một nhân) 42 100 99 50; GPU (%) ? ? ? 35",
                AgvnSlowWatch.lastMinute(window));
        assertNull(AgvnSlowWatch.lastMinute(new ArrayList<>()));
    }
}
