/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.agvn.AgvnRgssRuby.OnError;
import com.winlator.cmod.xenvironment.ImageFs;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Which Ruby runs an RPG Maker game: when the old one is offered, kept and given up, and what it loads. */
public class AgvnRgssRubyTest {
    @Test
    public void eachEngineHasItsRuby() {
        assertEquals("mkxp-z-18", AgvnRgssRuby.library(1)); // XP
        assertEquals("mkxp-z-18", AgvnRgssRuby.library(2)); // VX
        assertEquals("mkxp-z-19", AgvnRgssRuby.library(3)); // VX Ace
        assertEquals("1.8.7", AgvnRgssRuby.version(2));
        assertEquals("1.9.3", AgvnRgssRuby.version(3));
    }

    @Test
    public void aScriptErrorOnRuby3OffersTheOldRubyOnce() {
        assertEquals(OnError.OFFER, AgvnRgssRuby.onError("", false, true, true, 3, 0));
        assertEquals(OnError.OFFER, AgvnRgssRuby.onError(null, false, true, true, 3, 0));
        // it did not help before: never offered again
        assertEquals(OnError.NONE, AgvnRgssRuby.onError(AgvnRgssRuby.NO, false, true, true, 3, 0));
        // not a script error (a missing RTP, a DLL only Windows has): Ruby is not what is wrong
        assertEquals(OnError.NONE, AgvnRgssRuby.onError("", false, false, true, 3, 0));
        // an APK built without the old-Ruby libraries offers nothing it cannot do
        assertEquals(OnError.NONE, AgvnRgssRuby.onError("", false, true, false, 3, 0));
    }

    @Test
    public void theOldRubyStaysOnlyWhenItTookTheGameFurther() {
        // Ruby 3.1 stopped after 4 s (a script that does not load); the old Ruby stopped at the same place
        assertEquals(OnError.GIVE_UP, AgvnRgssRuby.onError(AgvnRgssRuby.TRY, true, true, true, 5, 4));
        assertEquals(OnError.GIVE_UP, AgvnRgssRuby.onError(AgvnRgssRuby.TRY, true, false, true, 4 + 14, 4));
        // it ran the game 15 s further before an error of its own
        assertEquals(OnError.KEEP, AgvnRgssRuby.onError(AgvnRgssRuby.TRY, true, true, true, 4 + 15, 4));
        // once kept, a later error changes nothing: the dialog offers the logs and Windows as for any game
        assertEquals(OnError.KEEP, AgvnRgssRuby.onError(AgvnRgssRuby.OLD, true, true, true, 1, 4));
    }

    @Test
    public void aTrialThatNeverReachesItsEndIsOver() {
        // the first two starts of a trial run the old Ruby
        assertEquals(AgvnRgssRuby.TRY, AgvnRgssRuby.atStart(AgvnRgssRuby.TRY, 0, 0));
        assertEquals(AgvnRgssRuby.TRY, AgvnRgssRuby.atStart(AgvnRgssRuby.TRY, 1, 0));
        // both ended without a second written down (the process died): Ruby 3.1 again, and no offer
        assertEquals(AgvnRgssRuby.NO, AgvnRgssRuby.atStart(AgvnRgssRuby.TRY, 2, 0));
        // sessions the player ended count their time, and the trial goes on until it has run far enough
        assertEquals(AgvnRgssRuby.TRY, AgvnRgssRuby.atStart(AgvnRgssRuby.TRY, 5, 40));
        assertEquals(AgvnRgssRuby.OLD, AgvnRgssRuby.atStart(AgvnRgssRuby.OLD, 9, 0));
        assertEquals(AgvnRgssRuby.NO, AgvnRgssRuby.atStart(AgvnRgssRuby.NO, 0, 0));
        assertEquals("", AgvnRgssRuby.atStart(null, 0, 0));
        assertTrue(AgvnRgssRuby.old(AgvnRgssRuby.TRY));
        assertTrue(AgvnRgssRuby.old(AgvnRgssRuby.OLD));
        assertFalse(AgvnRgssRuby.old(AgvnRgssRuby.NO));
        assertFalse(AgvnRgssRuby.old(""));
        assertFalse(AgvnRgssRuby.old(null));
    }

    /** Every script of both lists is in the APK's assets, and the old Rubies get none written for Ruby 3. */
    @Test
    public void thePreloadScriptsAreThere() {
        File assets = new File("src/main/assets/agvn/mkxp-z");
        for (String name : AgvnRgssFiles.PRELOAD) assertTrue(name, new File(assets, name).isFile());
        List<String> shared = Arrays.asList("agvn_fast.rb", "agvn_screen.rb", "agvn_scaling.rb", "agvn_env.rb",
                "mkxp_wrap.rb", "win32_wrap.rb", "agvn_images.rb", "agvn_images_tktk.rb", "agvn_images_trgssx.rb");
        assertTrue("left out of a list", Arrays.asList(AgvnRgssFiles.PRELOAD).containsAll(shared)
                && Arrays.asList(AgvnRgssFiles.PRELOAD_OLD).containsAll(shared));
        for (String name : AgvnRgssFiles.PRELOAD_OLD) {
            assertTrue(name, new File(assets, name).isFile());
            assertTrue(name + " is Ruby 3's", name.startsWith("old/") || shared.contains(name));
        }
        assertEquals("old/agvn_old.rb", AgvnRgssFiles.PRELOAD_OLD[0]); // the others use it
        String[] inFolder = new File(assets, "old").list();
        assertEquals("a script of old/ that is never loaded", inFolder.length,
                Arrays.stream(AgvnRgssFiles.PRELOAD_OLD).filter(n -> n.startsWith("old/")).count());
    }

    /** What a script asks to tell the engines apart: an old Ruby gives the engine's own number, Ruby 3.1 its own. */
    @Test
    public void onlyTheOldRubiesGiveTheEnginesNumber() throws Exception {
        assertTrue(script("old/agvn_old.rb").contains("RUBY_VERSION = (AgvnOld::ENCODINGS ? '1.9.2' : '1.8.1')"));
        for (String name : AgvnRgssFiles.PRELOAD)
            assertFalse(name, Pattern.compile("RUBY_VERSION\\s*=[^=]|:RUBY_VERSION").matcher(script(name)).find());
    }

    /** Windows' folders are looked for in the user's folder of the app's Windows drives, and the user is that one. */
    @Test
    public void windowsFoldersAreTheContainersUsers() throws Exception {
        assertTrue(script("agvn_env.rb").contains("USER = '/users/" + ImageFs.USER + "'"));
        assertTrue(script("agvn_env.rb").contains("'USERNAME' => '" + ImageFs.USER + "'"));
    }

    private static String script(String name) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/assets/agvn/mkxp-z", name).toPath()),
                StandardCharsets.UTF_8);
    }

    /** scripts/agvn/mkxp-z/old-ruby/test-old-preload.rb, run with both old Rubies, loads the list the app loads. */
    @Test
    public void theRubyTestLoadsTheSameList() throws Exception {
        File test = new File("../scripts/agvn/mkxp-z/old-ruby/test-old-preload.rb");
        String text = new String(Files.readAllBytes(test.toPath()), StandardCharsets.UTF_8);
        Matcher order = Pattern.compile("ORDER = %w\\[([^\\]]+)\\]").matcher(text);
        assertTrue(order.find());
        List<String> names = new ArrayList<>(Arrays.asList(order.group(1).trim().split("\\s+")));
        assertEquals(Arrays.asList(AgvnRgssFiles.PRELOAD_OLD), names);
    }

    /** The libraries are in the APK, each the build its pin names (app/agvn-rgss.gradle checks the hashes). */
    @Test
    public void bothLibrariesArePinned() throws Exception {
        String pins = new String(Files.readAllBytes(new File("../scripts/agvn/pins.txt").toPath()),
                StandardCharsets.UTF_8);
        for (int rgss : new int[]{1, 3}) {
            String library = AgvnRgssRuby.library(rgss);
            assertTrue(new File("src/main/jniLibs/arm64-v8a/lib" + library + ".so").isFile());
            String pin = library.replace("mkxp-z-", "mkxpz") + "_so_sha256";
            assertTrue(pin, Pattern.compile("(?m)^" + pin + "=[0-9a-f]{64}$").matcher(pins).find());
            String license = "src/main/assets/agvn/mkxp-z-ruby-" + AgvnRgssRuby.version(rgss).substring(0, 3)
                    + "-license.txt";
            assertTrue(license, new File(license).length() > 2000);
        }
    }
}
