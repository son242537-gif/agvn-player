/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Test;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** A version goes to a share of the phones first, and a phone on a bad version does not wait (AgvnUpdateTurn). */
public class AgvnUpdateTurnTest {
    /** A made-up version file with {@code extra} lines. */
    private static AgvnUpdateInfo version(int code, String... extra) {
        AgvnUpdateInfo info = AgvnUpdateInfo.parse("versionCode=" + code + "\nversionName=0.1.150\napk="
                + AgvnUpdateInfo.APK_PREFIX + "v0.1.150/AGVN-Player.apk\nsize=5\nsha256=" + "ab".repeat(32) + "\n"
                + String.join("\n", extra) + "\nnotes=x\n");
        assertNotNull("a phone reads the file whatever these lines hold", info);
        return info;
    }

    /** The numbers, of 0 to 99, that hear of {@code info} by themselves. */
    private static Set<Integer> told(AgvnUpdateInfo info) {
        return IntStream.range(0, 100).filter(info::isTurnOf).boxed().collect(Collectors.toSet());
    }

    @Test
    public void theShareIsHowManyPhonesOfAHundredAreTold() {
        assertEquals("a file without the line, as every one before it", 100, told(version(166)).size());
        for (int share : new int[] {0, 1, 20, 99, 100})
            assertEquals(share, told(version(166, "share=" + share)).size());
        for (String wrong : new String[] {"share=", "share=20%", "share=many", "share=-5", "share=99999999999"})
            assertEquals(wrong, 100, told(version(166, wrong)).size());
    }

    @Test
    public void aLargerShareKeepsThePhonesThatAreInAndEachVersionStartsWithOthers() {
        Set<Integer> first = told(version(166, "share=20"));
        assertTrue(told(version(166, "share=50")).containsAll(first));
        Set<Integer> next = told(version(167, "share=20"));
        next.retainAll(first);
        assertTrue("the same phones do not find every fault: " + next, next.isEmpty());
    }

    @Test
    public void aPhoneDrawsOnceAndKeepsItsNumber() {
        Map<String, Object> kept = new HashMap<>();
        boolean told = AgvnUpdateTurn.hasCome(prefs(kept), version(166, "share=50"), "0.1.148");
        int draw = (Integer) kept.get(AgvnUpdateTurn.PREF_DRAW);
        assertTrue("" + draw, draw >= 0 && draw < 100);
        assertEquals(version(166, "share=50").isTurnOf(draw), told);
        for (int code = 166; code < 200; code++) {
            AgvnUpdateInfo info = version(code, "share=50");
            assertEquals(info.isTurnOf(draw), AgvnUpdateTurn.hasCome(prefs(kept), info, "0.1.148"));
        }
        assertEquals("the same number still", Map.of(AgvnUpdateTurn.PREF_DRAW, draw), kept);
    }

    @Test
    public void aPhoneOnABadVersionIsToldAtOnce() {
        AgvnUpdateInfo info = version(166, "share=0", "bad=0.1.149, 0.1.150-thu165");
        assertTrue(AgvnUpdateTurn.hasCome(prefs(Map.of()), info, "0.1.149"));
        assertTrue(AgvnUpdateTurn.hasCome(prefs(Map.of()), info, "0.1.150-thu165"));
        for (String good : new String[] {"0.1.14", "0.1.1490", "0.1.150", "0.1.148"})
            assertFalse(good, AgvnUpdateTurn.hasCome(prefs(Map.of(AgvnUpdateTurn.PREF_DRAW, 0)), info, good));
        assertFalse("a file without the line", version(166).isBad("0.1.149"));
    }

    @Test
    public void aPhoneThatAskedForNewVersionsOrSawThisOneDoesNotWait() {
        AgvnUpdateInfo info = version(166, "share=0");
        SharedPreferences asked = prefs(Map.of(AgvnUpdateDialogs.PREF_BETA, true));
        SharedPreferences saw = prefs(Map.of(AgvnUpdateBadge.PREF_FOUND_CODE, 166));
        SharedPreferences sawAnother = prefs(Map.of(AgvnUpdateBadge.PREF_FOUND_CODE, 165, AgvnUpdateTurn.PREF_DRAW, 0));
        assertTrue(AgvnUpdateTurn.hasCome(asked, info, "0.1.149"));
        assertTrue(AgvnUpdateTurn.hasCome(saw, info, "0.1.149"));
        assertFalse(AgvnUpdateTurn.hasCome(sawAnother, info, "0.1.149"));
    }

    @Test
    public void onlyThePlayersOwnTapPassesTheShareBy() throws Exception {
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        assertTrue(source(dir + "AgvnUpdateDialogs.java")
                .contains("info = manual ? AgvnUpdater.fetch(activity) : AgvnUpdateTurn.fetch(activity);"));
        String job = source(dir + "AgvnUpdateJob.java");
        assertTrue(job.contains("AgvnUpdateTurn.fetch(ctx)") && !job.contains("AgvnUpdater.fetch("));
    }

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    /** Preferences that keep in {@code kept} what is put into them. */
    private static SharedPreferences prefs(Map<String, Object> kept) {
        ClassLoader loader = AgvnUpdateTurnTest.class.getClassLoader();
        Object editor = Proxy.newProxyInstance(loader, new Class<?>[]{SharedPreferences.Editor.class}, (self, m, a) -> {
            if (m.getName().startsWith("put")) kept.put((String) a[0], a[1]);
            return m.getReturnType() == SharedPreferences.Editor.class ? self : null;
        });
        return (SharedPreferences) Proxy.newProxyInstance(loader, new Class<?>[]{SharedPreferences.class},
                (self, m, a) -> m.getName().equals("edit") ? editor : kept.getOrDefault((String) a[0], a[1]));
    }
}
