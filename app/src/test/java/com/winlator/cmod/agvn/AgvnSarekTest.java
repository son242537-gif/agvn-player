/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.ContextWrapper;

import com.winlator.cmod.contents.ContentProfile;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.core.KeyValueSet;

import org.junit.Test;

import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/** DXVK-Sarek as a fix: who is offered it, what a phone without it starts, and where the lists of fixes put it. */
public class AgvnSarekTest {
    private static final AgvnParts.Part PUBLISHED = new AgvnParts.Part("x", "agvn/x.wcp", 5, "ab", false);

    @Test
    public void offeredToAGameThatStartsWithTheOldDxvkOnceItsPartIsPublished() {
        assertTrue(AgvnSarek.offered("1.10.3", PUBLISHED));
        assertFalse("DXVK 2 runs on this phone", AgvnSarek.offered("2.3.1", PUBLISHED));
        assertFalse("it is on already", AgvnSarek.offered(AgvnSarek.VERSION, PUBLISHED));
        assertFalse("nothing to download yet",
                AgvnSarek.offered("1.10.3", new AgvnParts.Part("x", "agvn/x.wcp", 0, "", false)));
        // the phone's driver has Vulkan 1.1: 1.10.3 is what starts, whatever the game is set to
        String starts = AgvnDxvkPick.forLaunch("2.3.1", "System", 1 << 22 | 1 << 12);
        assertTrue(AgvnSarek.offered(starts, PUBLISHED));
    }

    @Test
    public void thePartsTwoValuesAreWrittenTogether() throws Exception {
        // the size alone would offer a download that is then thrown away as damaged
        AgvnParts.Part part = AgvnParts.SAREK;
        assertEquals(part.published(), part.sha256.matches("[0-9a-f]{64}"));
        File made = new File("agvn-downloads/" + part.file); // on the PC that made the package for the upload
        if (part.published() && made.isFile())
            assertTrue(AgvnPartFetch.verify(made, part.size, part.sha256, new AtomicBoolean()));
        assertTrue("its download is not swept away", Arrays.asList(AgvnParts.ALL).contains(part));
    }

    private static ContentsManager phoneWith(String installed) {
        return new ContentsManager(new ContextWrapper(null)) {
            @Override
            public ContentProfile getProfileByEntryName(String name) {
                return name.equals("dxvk-" + installed) ? new ContentProfile() : null;
            }
        };
    }

    private static String starts(String version, ContentsManager phone) {
        KeyValueSet config = new KeyValueSet("version=" + version + ",async=0");
        AgvnSarek.atLaunch(null, phone, config);
        assertEquals("0", config.get("async"));
        return config.get("version");
    }

    @Test
    public void aSarekThatIsNotOnThePhoneStartsAsTheOldDxvk() {
        ContentsManager none = phoneWith("");
        assertEquals("upstream's, no longer in the APK", "1.10.3", starts("1.11.1-sarek", none));
        assertEquals("not downloaded yet", "1.10.3", starts(AgvnSarek.VERSION, none));
        assertEquals(AgvnSarek.VERSION, starts(AgvnSarek.VERSION, phoneWith(AgvnSarek.VERSION)));
        String own = "Sarek-1.11.0-async"; // one the player installed
        assertEquals(own, starts(own, phoneWith(own)));
        for (String other : Arrays.asList("1.10.3", "2.3.1", "2.3.1-arm64ec-gplasync"))
            assertEquals(other, starts(other, none));
    }

    @Test
    public void theTrialIsOnOnlyWhenTheGameRanWithIt() {
        assertTrue(on("version=" + AgvnSarek.VERSION + ",async=0"));
        assertFalse("put back at the start, for want of the part", on("version=1.10.3,async=0"));
    }

    private static boolean on(String ran) {
        Map<String, String> settings = Collections.singletonMap("dxwrapperConfig", ran);
        return AgvnRepairCheck.on(AgvnSarek.ID, AgvnSarek.VERSION, settings, "dxvk", "version=1.10.3", "");
    }

    /** It costs a download, so it comes after what changes the same thing for nothing. */
    @Test
    public void theListsOfferItAfterWhatCostsNothing() throws Exception {
        AgvnProblemCatalog catalog;
        File json = new File("src/main/assets/" + AgvnProblemCatalog.ASSET);
        try (Reader in = Files.newBufferedReader(json.toPath(), StandardCharsets.UTF_8)) {
            catalog = AgvnProblemCatalog.parse(in);
        }
        for (AgvnProblemCatalog.Problem p : catalog.all()) {
            int sarek = p.fixes.indexOf(AgvnSarek.ID), ram = p.fixes.indexOf("bcn-cpu");
            assertEquals(p.id + ": what a Mali phone out of RAM is offered", ram >= 0, sarek == ram + 1 && ram >= 0);
            if (sarek >= 0 && ram < 0) assertEquals(p.id, "dxvk-other", p.fixes.get(sarek - 1));
        }
        for (String id : Arrays.asList("vulkan-crash", "gpu-refused", "report-black")) {
            assertNotNull(id, catalog.byId(id));
            assertTrue(id, catalog.byId(id).fixes.contains(AgvnSarek.ID));
        }
    }

    @Test
    public void theLibrarysStartBringsIt() throws Exception {
        String start = source("agvn/PreLaunchCheck.java");
        assertTrue(start.contains("AgvnSarek.prepare(activity, shortcut, checks)"));
        // the setting is one of the game's own, and the start reads it after a missing Sarek gave way
        String activity = source("XServerDisplayActivity.java");
        int read = activity.indexOf("this.dxwrapperConfig = DXVKConfigDialog.parseConfig(dxwrapperConfig);");
        int fitted = activity.indexOf("AgvnSarek.atLaunch(shortcut, contentsManager, this.dxwrapperConfig);");
        assertTrue(read > 0 && fitted > read);
        List<String> kept = Arrays.asList("fetched", "AgvnRepairCheck.notFetched(a, s, ID);", "setOld(s);");
        for (String word : kept) assertTrue(word, source("agvn/AgvnSarek.java").contains(word));
    }

    private static String source(String path) throws Exception {
        byte[] bytes = Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + path).toPath());
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
