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

/** Proton 11, the third Wine: the name the app knows it by, who is offered it, and what else had to learn of it. */
public class AgvnWine11Test {
    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void theNameTheAppKnowsItBy() {
        // ContentsManager.getEntryName: type, versionName and versionCode of the package's profile.json
        assertEquals(AgvnNewParts.PROTON11 ? "Proton-11.0-3-arm64ec-21" : "Proton-11.0-3-arm64ec-18", AgvnWine11.IDENTIFIER);
        // WineInfo.fromIdentifier takes "-<versionCode>" off and reads proton-<version>-<arch>
        String wine = AgvnWine11.IDENTIFIER.replaceFirst("-\\d+$", "").toLowerCase(java.util.Locale.ROOT);
        assertEquals("proton-11.0-3-arm64ec", wine);
        assertTrue(wine.matches("^(wine|proton)-([0-9.]+)-?([0-9.]+)?-(x86|x86_64|arm64ec)$"));
        // the same for Proton 10's code
        assertEquals("proton-10.0-4-arm64ec", AgvnWine10.IDENTIFIER.replaceFirst("-\\d+$", "").toLowerCase());
    }

    /**
     * WineInfo cut two characters off the name, a one-digit code. Proton 11's is 18: the name no longer matched, and
     * the game would have run on the first Wine's files inside Proton 11's container.
     */
    @Test
    public void wineInfoTakesAVersionCodeOfAnyLengthOff() throws Exception {
        String wineInfo = source("src/main/java/com/winlator/cmod/core/WineInfo.java");
        assertFalse(wineInfo.contains("identifier.length() - 2"));
        assertTrue(wineInfo.contains("identifier.replaceFirst(\"-\\\\d+$\", \"\")"));
    }

    @Test
    public void offeredWhenItsProblemShowsAndNothingCheaperIsLeft() {
        // on Proton 10 and still failing: Proton 11 is the next Wine
        assertTrue(AgvnWine11Fix.offered(true, false, false, false));
        // on Proton 9: Proton 10 comes first (it costs no download), except for sound the player reports
        assertFalse(AgvnWine11Fix.offered(false, false, false, false));
        assertTrue(AgvnWine11Fix.offered(false, false, false, true));
        // on Proton 11 already, or back from it: not offered again
        assertFalse(AgvnWine11Fix.offered(false, true, false, true));
        assertFalse(AgvnWine11Fix.offered(true, false, true, true));
        assertFalse(AgvnWine11Fix.offered(false, false, true, true));
    }

    /**
     * Proton 11 costs a download and 1.3 GB, so in every list it comes after Proton 10 and after each fix that costs
     * nothing; only going back, a reset, Windows and the logs come after it.
     */
    @Test
    public void theCatalogOffersItLastAmongTheFixesThatMayCure() throws Exception {
        AgvnProblemCatalog catalog;
        File json = new File("src/main/assets/" + AgvnProblemCatalog.ASSET);
        try (java.io.Reader in = Files.newBufferedReader(json.toPath(), StandardCharsets.UTF_8)) {
            catalog = AgvnProblemCatalog.parse(in);
        }
        List<String> after = Arrays.asList("wine-old", "reset", "run-windows", "send-logs");
        int withNew = 0, withEleven = 0;
        for (AgvnProblemCatalog.Problem p : catalog.all()) {
            int ten = p.fixes.indexOf(AgvnWine10Fix.ID), eleven = p.fixes.indexOf(AgvnWine11Fix.ID);
            if (ten >= 0) withNew++;
            boolean own = Arrays.asList(AgvnWine11Fix.SOUND, AgvnWine11Fix.TEXT).contains(p.id);
            if (ten >= 0 || own) assertTrue(p.id + " offers Proton 11", eleven > ten);
            else assertEquals(p.id, -1, eleven);
            if (eleven < 0) continue;
            withEleven++;
            for (String later : p.fixes.subList(eleven + 1, p.fixes.size())) {
                assertTrue(p.id + ": " + later + " costs less than Proton 11, after it", after.contains(later));
            }
        }
        assertEquals(7, withNew);
        assertEquals(8, withEleven);
        // Ren'Py's own sound levels first: for a "Chạy nhẹ" game, which Wine's ways do not reach (AgvnRenpyVolume)
        assertEquals(Arrays.asList("renpy-volume", AgvnMidiFix.FIX, "audio-other", AgvnDirectAudio.FIX, AgvnEngineRules.MOVIE,
                "wine-new", "wine-11"), catalog.byId(AgvnWine11Fix.SOUND).fixes.subList(0, 7));
    }

    /** The code that asked "is this game on Proton 9?" by "not on Proton 10" now asks for neither newer Wine. */
    @Test
    public void protonNineMeansNeitherNewerWine() throws Exception {
        String dir = "src/main/java/com/winlator/cmod/agvn/";
        List<String> askers = Arrays.asList("AgvnMedia32.java", "AgvnMediaFoundation.java", "AgvnWine10Fix.java");
        for (String name : askers) {
            String text = source(dir + name);
            assertTrue(name, text.contains("AgvnWine10.newer(s.container)"));
            assertFalse(name, text.contains("AgvnWine10.runs(s.container)"));
        }
        String watch = source(dir + "AgvnMovieWatch.java");
        assertTrue(watch.contains("!AgvnWine10.newer(s.container)")); // Proton 10 is offered from Proton 9 only
        assertTrue(watch.contains("AgvnWine10.runs(s.container) && !AgvnWine11.failed(s)"));
    }

    /**
     * A build that offers Proton 11 must find it on the release the app downloads it from: the publish script stops
     * until the maintainer has put the package there (docs/agvn/proton-11.md).
     */
    @Test
    public void thePublishScriptStopsUntilThePackageIsOnTheRelease() throws Exception {
        String script = source("../tools/agvn/dang-ban-cap-nhat.ps1");
        String file = AgvnWine11.ASSET.substring(AgvnWine11.ASSET.lastIndexOf('/') + 1);
        assertTrue(script.contains("gh release view " + AgvnParts.TAG + " --repo $Repo --json assets"));
        assertTrue(script.contains("$parts -notmatch '" + file.replace(".", "\\.") + "'"));
        assertTrue(script.contains(AgvnParts.TAG + " chưa có tệp " + file));
        assertTrue(source("../docs/agvn/proton-11.md").contains("gh release create " + AgvnParts.TAG));
    }

    /**
     * WINE_FAST_YIELD=1 makes every yield a short sleep, and returns before Proton 11's own way (since build 17): a real
     * yield, and a rest only for a thread that has yielded 50,000 times in a row (sleep0_throttle in ntdll's sync.c). The
     * older ones have no such rest and keep the variable; a player's own value still goes to Wine.
     */
    @Test
    public void protonElevenKeepsItsOwnWayForAThreadThatYields() throws Exception {
        String start = source("src/main/java/com/winlator/cmod/XServerDisplayActivity.java");
        String only = "if (!envVars.has(\"WINE_FAST_YIELD\") && !com.winlator.cmod.agvn.AgvnWine11.runs(container)) {";
        int at = start.indexOf(only);
        assertTrue(at > 0);
        assertEquals("set in one place", at, start.lastIndexOf("envVars.has(\"WINE_FAST_YIELD\")") - "if (!".length());
        assertTrue("after the container's and the game's own", at > start.indexOf("envVars.putAll(shortcut.getExtra(\"envVars\"))"));
    }

    @Test
    public void neverInTheApkAndItsRoomIsSaid() {
        assertEquals("agvn/proton-11.0-3-arm64ec.wcp", AgvnWine11.ASSET);
        assertEquals(117_421_572L, AgvnParts.PROTON11.size);
        // unpacked it is 746 MB (measured on the package with AgvnWine10.skip), and a container comes on top
        assertTrue(AgvnWine11.NEEDED_BYTES > AgvnWine11.UNPACKED_BYTES + (400L << 20));
        assertTrue(AgvnWine11.UNPACKED_BYTES > AgvnWine10.UNPACKED_BYTES);
        // the same layout as Proton 10's package: the loader bin/wine points to stays, the import libraries go
        assertFalse(AgvnWine10.skip("lib/wine/aarch64-unix/wine"));
        assertFalse(AgvnWine10.skip("bin/wine"));
        assertTrue(AgvnWine10.skip("lib/wine/aarch64-windows/libcompiler-rt.a"));
    }
}
