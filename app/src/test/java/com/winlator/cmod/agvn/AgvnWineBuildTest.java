/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * An older and a newer build of Proton 10 or 11 on one phone: a game on the older one is still on Proton 10, it is
 * offered the newer one when its problem shows, and has its way back.
 */
public class AgvnWineBuildTest {
    private static final String NINE = "proton-9.0-arm64ec", TEN = "Proton-10.0-4-arm64ec-", ELEVEN = "Proton-11.0-3-arm64ec-";
    /** What a phone has once AgvnNewParts.PROTON10 is on, and what it has today. */
    private static final AgvnWineBuild TURNED_ON = new AgvnWineBuild(TEN, 9, 21), TODAY = new AgvnWineBuild(TEN, 9, 9);

    @Test
    public void everyBuildOfAWineIsThatWine() {
        assertEquals(9, TURNED_ON.of(TEN + 9)); // counted as Proton 9 once the app knew only the other's name
        assertEquals(21, TURNED_ON.of(TEN + 21));
        assertEquals("a build the player put in", 21, TODAY.of(TEN + 21));
        assertEquals(TEN + 21, TURNED_ON.identifier());
        assertEquals(TEN + 9, TODAY.identifier());
        for (String other : new String[] {NINE, ELEVEN + 18, TEN, TEN + "9x", TEN + "99999999999", "", null}) {
            assertEquals(other, 0, TURNED_ON.of(other));
        }
        // the app's own two, and the first builds: the ones players have since 0.1.27 and 0.1.119
        for (AgvnWineBuild b : new AgvnWineBuild[] {AgvnWine10.BUILDS, AgvnWine11.BUILDS}) {
            assertEquals(b.now, b.of(b.identifier()));
            assertTrue(b.now >= b.first);
        }
        assertEquals(9, AgvnWine10.BUILDS.of("Proton-10.0-4-arm64ec-9"));
        assertEquals(9, AgvnWine10.BUILDS.first);
        assertEquals(18, AgvnWine11.BUILDS.of("Proton-11.0-3-arm64ec-18"));
        assertEquals(18, AgvnWine11.BUILDS.first);
    }

    @Test
    public void aGameThatCameBackIsOfferedTheNextBuildOnly() {
        assertEquals("as every game that went back keeps it today", "1", TODAY.failedOn(TEN + 9));
        assertTrue(TODAY.failed("1"));
        assertFalse("it never went back", TODAY.failed(""));
        // the newer build is not the one it failed on
        assertFalse(TURNED_ON.failed("1"));
        assertEquals("21", TURNED_ON.failedOn(TEN + 21));
        assertTrue(TURNED_ON.failed("21"));
        assertFalse(new AgvnWineBuild(TEN, 9, 22).failed("21"));
        assertTrue("back to an app that offers the first one: no", TODAY.failed("21"));
    }

    @Test
    public void aGameGoesBackToWhereItCameFrom() {
        // from Proton 9 (container 1), or from the older build (2), to the newer (3)
        assertTrue(TURNED_ON.goesBack(1, NINE, "1", 3));
        assertTrue(TURNED_ON.goesBack(2, TEN + 9, "2", 3));
        assertFalse("another container", TURNED_ON.goesBack(1, NINE, "2", 3));
        assertFalse("its own: it went back already", TURNED_ON.goesBack(2, TEN + 9, "2", 2));
        assertFalse("not from one newest build to another", TURNED_ON.goesBack(4, TEN + 21, "4", 3));
        assertFalse("moved before the app kept it", TURNED_ON.goesBack(1, NINE, "", 3));
        // from Proton 10 to 11
        assertTrue(new AgvnWineBuild(ELEVEN, 18, 18).goesBack(2, TEN + 9, "2", 5));
    }

    @Test
    public void theNewerBuildIsOfferedForWhatAnotherWineMayCure() {
        List<String> crash = Arrays.asList("dxvk-other", "wine-old", "reset", "send-logs"), settings = Arrays.asList("dxvk-other", "reset");
        assertTrue(TURNED_ON.offered(TEN + 9, "", "crash", crash));
        assertTrue("it came back from the older one meanwhile", TURNED_ON.offered(TEN + 9, "1", "crash", crash));
        assertFalse("no problem of its Wine", TURNED_ON.offered(TEN + 9, "", "slow", settings));
        assertFalse("it failed there", TURNED_ON.offered(TEN + 9, "21", "crash", crash));
        assertFalse("it is there", TURNED_ON.offered(TEN + 21, "", "crash", crash));
        assertFalse("wine-new is this game's way", TURNED_ON.offered(NINE, "", "crash", crash));
        assertFalse(TURNED_ON.offered(ELEVEN + 18, "", "crash", crash));
        assertFalse("nothing newer to offer today", TODAY.offered(TEN + 9, "", "crash", crash));
        // broken text, which names wine-11: only from a build that takes no language
        List<String> text = Arrays.asList("locale-ja", "wine-11", "reset");
        assertTrue(TURNED_ON.offered(TEN + 9, "", AgvnWine11Fix.TEXT, text));
        assertFalse(TURNED_ON.offered(TEN + 19, "", AgvnWine11Fix.TEXT, text));
        assertFalse(new AgvnWineBuild(ELEVEN, 18, 21).offered(ELEVEN + 18, "", AgvnWine11Fix.TEXT, text));
        assertTrue(new AgvnWineBuild(ELEVEN, 18, 21).offered(ELEVEN + 18, "", AgvnWine11Fix.SOUND, text));
    }

    /** Proton 10 before build 16 runs every game in English, so no language of the app's helps there. */
    @Test
    public void whichWineTakesTheGamesLanguage() throws Exception {
        assertTrue(AgvnWine10.ignoresLanguage(TEN + 9));
        assertTrue(AgvnWine10.ignoresLanguage(TEN + 15));
        for (String takes : new String[] {TEN + 16, TEN + 19, TEN + 21, NINE, ELEVEN + 18, null}) {
            assertFalse(takes, AgvnWine10.ignoresLanguage(takes));
        }
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        // "Đổi sang tiếng Nhật" would change nothing there, and an old game's folder is told in the English code page
        assertTrue(source(dir + "AgvnRepairFixes.java").contains("if (AgvnWine10.ignoresLanguage(s.container.getWineVersion())) return null;"));
        assertTrue(source(dir + "AgvnPathLink.java").contains("if (AgvnWine10.ignoresLanguage(container.getWineVersion())) locale = \"\";"));
    }

    @Test
    public void itIsADownloadSoItComesAfterWhatCostsNothing() {
        assertEquals(2, AgvnWineBuild.place(fixes("dxvk-other", "wine-old", "wine-11", "reset", "send-logs")));
        assertEquals(1, AgvnWineBuild.place(fixes("wine-old", "send-logs")));
        assertEquals(1, AgvnWineBuild.place(fixes("dxvk-other")));
        assertEquals(0, AgvnWineBuild.place(Collections.emptyList()));
    }

    /** Going back is kept with the build it failed on, and a move to a newer one with where the game came from. */
    @Test
    public void theMovesKeepWhatTheWayBackNeeds() throws Exception {
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        assertTrue(source(dir + "AgvnFixApply.java").contains(
                "(eleven ? AgvnWine11.BUILDS : AgvnWine10.BUILDS).failedOn(s.container.getWineVersion()));"));
        String ten = source(dir + "AgvnWine10Fix.java");
        assertTrue(ten.contains("s.putExtra(AgvnWine10.EXTRA_FROM, String.valueOf(s.container.id));"));
        assertEquals("one place asks for the move", 1, ten.split("AgvnGameMove\\.EXTRA_TO", -1).length - 1);
        assertTrue(source(dir + "AgvnMovieWatch.java").contains("AgvnWine10Fix.request(s, ten);"));
        // "Vẫn còn lỗi" takes the move back, not where the game came from
        assertEquals(Arrays.asList("agvnMoveTo", "agvnWine11Wanted"), AgvnRepairEnd.moveExtras(AgvnWine11Fix.ID));
    }

    private static List<AgvnFixes.Fix> fixes(String... ids) {
        List<AgvnFixes.Fix> fixes = new ArrayList<>();
        for (String id : ids) fixes.add(new AgvnFixes.Fix(id, id, null));
        return fixes;
    }

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }
}
