/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The app starts a game again by itself at most once for each tap on "Chơi", and never once the player turned it off. */
public class AgvnAutoStartTest {
    private static final long NOW = 1_800_000_000_000L;
    private final Map<String, String> game = new HashMap<>();

    @Test
    public void oneStartOfTheAppsOwnForOneTap() {
        boolean own = begins(NOW);
        assertFalse("the player's tap", own);
        assertTrue("Wine hung", asks(own, NOW + 30_000));

        own = begins(NOW + 40_000);
        assertTrue("the start the library made for it", own);
        assertFalse("whatever goes wrong now, the game is not closed and opened once more", asks(own, NOW + 70_000));

        own = begins(NOW + 80_000);
        assertFalse("the next tap is the player's again", own);
        assertTrue(asks(own, NOW + 90_000));
    }

    @Test
    public void aStartTheAppAskedForAndNobodyMadeIsForgotten() {
        assertTrue(asks(begins(NOW), NOW));
        long late = NOW + AgvnDoctorStore.RELAUNCH_MS + 1;
        assertFalse("the library leaves it that late: this is the player's own start", begins(late));
        assertNull(game.get(AgvnAutoStart.EXTRA_ASKED));
        game.put(AgvnAutoStart.EXTRA_ASKED, String.valueOf(NOW + 60_000));
        assertFalse("the phone's clock was set back", begins(NOW));
        game.put(AgvnAutoStart.EXTRA_ASKED, "?");
        assertFalse(begins(NOW));
    }

    @Test
    public void notOnceThePlayerTurnedItOff() {
        assertTrue("on by itself", AgvnAutoStart.on(this::extra));
        game.put(AgvnAutoStart.EXTRA, "0");
        assertFalse(asks(begins(NOW), NOW));
        assertNull("no start is asked for", game.get(AgvnAutoStart.EXTRA_ASKED));
        game.remove(AgvnAutoStart.EXTRA);
        assertTrue(asks(begins(NOW), NOW));
        assertTrue("the choice stays when the game is added again", AgvnReimport.PLAYER.contains(AgvnAutoStart.EXTRA));
    }

    /** The third start after two misses is the trial without "Tra tệp nhanh": a start the app cut short is no miss. */
    @Test
    public void theStartTheAppEndsIsNoMissOfTheGames() {
        game.put(AgvnSafeStart.EXTRA_PENDING, "1");
        assertTrue(asks(false, NOW));
        assertNull(game.get(AgvnSafeStart.EXTRA_PENDING));
        assertEquals("0", AgvnSafeStart.next("", 1, game.containsKey(AgvnSafeStart.EXTRA_PENDING))[2]);
    }

    /** Nothing else may close a game to open it again: what the app does by itself goes through this class alone. */
    @Test
    public void everyStartOfTheAppsOwnGoesThroughHere() throws Exception {
        List<String> others = new ArrayList<>();
        for (File f : new File("src/main/java/com/winlator/cmod/agvn").listFiles()) {
            String text = read(f);
            if (text.contains("AgvnDoctorStore.relaunch(") && !f.getName().equals("AgvnAutoStart.java")
                    && !f.getName().equals("AgvnDoctor.java")) others.add(f.getName());
        }
        assertTrue(others.toString(), others.isEmpty());
        String doctor = read(new File("src/main/java/com/winlator/cmod/agvn/AgvnDoctor.java"));
        assertEquals("the player's own \"Mở lại game ngay\" (requestRelaunch), no other", doctor.indexOf("AgvnDoctorStore.relaunch("),
                doctor.lastIndexOf("AgvnDoctorStore.relaunch("));
        assertTrue(doctor.contains("static void requestRelaunch(Context ctx, Shortcut s) {\n        AgvnDoctorStore.relaunch(ctx, s);"));
        assertTrue("OpenGL's driver", doctor.contains("boolean again = AgvnAutoStart.again(ctx, s);"));
        String silent = read(new File("src/main/java/com/winlator/cmod/agvn/AgvnSilentStart.java"));
        int hung = silent.indexOf("AgvnSafeStart.hung(activity, s)"), asked = silent.indexOf("again = AgvnAutoStart.again(activity, s);");
        assertTrue("written down for the next start before the app asks whether it may make it", hung > 0 && hung < asked);
        assertFalse(silent.contains("requestRelaunch"));
        int leave = silent.indexOf("AgvnStartupProgress.problem(R.string.agvn_nc_silent_start_leave);");
        assertTrue("it may not: the wait says to leave and tap again", leave > asked
                && silent.substring(asked, leave).contains("if (!again) {"));
        int told = doctor.indexOf("if (!again && switched != null) AgvnDoctorStore.ask(ctx, s, switched);");
        assertTrue("and the library says it of the driver", told > doctor.indexOf("boolean again = AgvnAutoStart.again(ctx, s);"));
        String activity = read(new File("src/main/java/com/winlator/cmod/XServerDisplayActivity.java"));
        int launch = activity.indexOf("AgvnAutoStart.atLaunch(this, shortcut);");
        assertTrue("before any setting of the game is read, and saved with the time of this start",
                launch > 0 && launch < activity.indexOf("shortcut.getExtra(\"cpuList\"")
                        && launch < activity.indexOf("shortcut.putExtra(\"lastRunAt\""));
    }

    /** The box that says so offers one tap, and no other settings: nothing of the game's is wrong. */
    @Test
    public void theLibrarySaysThatTheDriverWasChanged() throws Exception {
        AgvnDoctorTest.load();
        AgvnProblemCatalog.Problem told = AgvnDoctorTest.catalog.byId(AgvnOpenGlCheck.SWITCHED);
        assertEquals(Collections.singletonList(AgvnStartHang.FIX), told.fixes);
        assertFalse(AgvnFixes.changesSettings(told.fixes));
        assertEquals("never found by a game's end", Collections.singletonList("live"), told.when);
    }

    private boolean begins(long nowMs) {
        return AgvnAutoStart.begins(this::extra, this::put, nowMs);
    }

    private boolean asks(boolean own, long nowMs) {
        return AgvnAutoStart.asks(own, this::extra, this::put, nowMs);
    }

    private String extra(String name) {
        String value = game.get(name);
        return value != null ? value : "";
    }

    private void put(String name, String value) {
        if (value != null) game.put(name, value);
        else game.remove(name);
    }

    private static String read(File f) throws Exception {
        return f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).replace("\r\n", "\n") : "";
    }
}
