package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

public class DriverSafetyTest {
    private static final String DENYLIST =
            "[{\"gpu\": \"Adreno \\\\(TM\\\\) 8\\\\d\\\\d\", \"hide\": [\"System\", \"v863\"]}]";
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void parseVulkanPatch() {
        assertEquals(289, DriverSafety.parseVulkanPatch("1.3.289"));
        assertEquals(0, DriverSafety.parseVulkanPatch("Unknown"));
        assertEquals(0, DriverSafety.parseVulkanPatch(null));
        assertEquals(0, DriverSafety.parseVulkanPatch("1.3"));
        assertEquals(128, DriverSafety.parseVulkanPatch("1.4.128-dev"));
    }

    @Test
    public void driverIsWrittenOffOnlyAfterTwoFailures() {
        assertEquals(0, DriverSafety.previousFailures(null));
        assertEquals("bad1", DriverSafety.failedState(DriverSafety.previousFailures(null)));
        assertEquals(1, DriverSafety.previousFailures("bad1"));
        assertEquals("bad", DriverSafety.failedState(DriverSafety.previousFailures("bad1")));
        assertEquals(1, DriverSafety.previousFailures("probing:1234:1"));
        assertEquals(0, DriverSafety.previousFailures("probing:1234"));
        assertEquals(0, DriverSafety.previousFailures("probing:1234:x"));
    }

    @Test
    public void denylistHidesSystemAndV863OnAdreno8xx() {
        DriverDenylist list = DriverDenylist.parse(DENYLIST);
        assertTrue(list.isDenylisted("Adreno (TM) 830", "System"));
        assertTrue(list.isDenylisted("Adreno (TM) 830", "system"));
        assertTrue(list.isDenylisted("Adreno (TM) 830", "v863"));
        assertFalse(list.isDenylisted("Adreno (TM) 830", "turnip26.2.0"));
    }

    @Test
    public void denylistKeepsOlderAdreno() {
        DriverDenylist list = DriverDenylist.parse(DENYLIST);
        assertFalse(list.isDenylisted("Adreno (TM) 740", "System"));
        assertFalse(list.isDenylisted("Mali-G78", "System"));
    }

    @Test
    public void brokenDenylistIsEmpty() {
        assertFalse(DriverDenylist.parse("not json").isDenylisted("Adreno (TM) 830", "System"));
        assertFalse(DriverDenylist.parse("[{\"gpu\": \"(\", \"hide\": [\"System\"]}]").isDenylisted("Adreno (TM) 830", "System"));
    }

    @Test
    public void systemIsHiddenOnlyWhileTurnipOpensTheGpu() {
        assertTrue(DriverSafety.hides(true, "System", () -> true)); // Adreno 830
        assertFalse(DriverSafety.hides(true, "System", () -> false)); // Adreno 845 and 850
        assertFalse(DriverSafety.hides(false, "System", () -> true));
        assertTrue(DriverSafety.hides(true, "v863", () -> false));
        int[] asked = {0};
        assertTrue(DriverSafety.hides(true, "system", () -> asked[0]++ == 1)); // one failed probe is not an answer
    }

    @Test
    public void aDriverWhoseFilesAreGoneIsNotUsable() throws IOException {
        File drivers = tmp.newFolder("adrenotools");
        assertTrue("the phone's own needs no files", DriverSafety.onPhone(drivers, "System"));
        assertFalse("never installed here", DriverSafety.onPhone(drivers, "Turnip 27"));
        File driver = new File(drivers, "Turnip 27"), meta = new File(driver, "meta.json");
        assertTrue(driver.mkdir());
        assertFalse("an empty folder is no driver", DriverSafety.onPhone(drivers, "Turnip 27"));
        assertTrue(meta.createNewFile());
        assertTrue(DriverSafety.onPhone(drivers, "Turnip 27"));
        assertTrue(meta.delete() && driver.delete());
        assertFalse("removed again", DriverSafety.onPhone(drivers, "Turnip 27"));
        assertFalse("no folder of drivers at all", DriverSafety.onPhone(new File(drivers, "gone"), "Turnip 27"));
    }

    /**
     * The native probe hands adrenotools the driver's paths only when it has them all, and never the phone's own driver
     * in a missing one's place: it would then pass for usable, and start on System where System draws nothing.
     */
    @Test
    public void theNativeProbeOpensNoDriverThatIsNotThere() throws IOException {
        String c = new String(java.nio.file.Files.readAllBytes(new File("src/main/cpp/winlator/vulkan.c").toPath()),
                java.nio.charset.StandardCharsets.UTF_8);
        int from = c.indexOf("static void init_vulkan("), open = c.indexOf("adrenotools_open_libvulkan(", from);
        String before = c.substring(from, open);
        for (String unset : new String[]{"char *tmpdir;", "char *library_name;", "char *native_library_dir;"})
            assertFalse(unset, before.contains(unset));
        assertTrue(before.contains("vulkan_handle = NULL;"));
        assertTrue(before.contains("if (!tmpdir || !native_library_dir || !library_name || !library_name[0])"));
        assertFalse(before.contains("init_original_vulkan"));
    }

    /** Preferences that keep strings in {@code kept}. */
    private static SharedPreferences prefs(Map<String, Object> kept) {
        ClassLoader loader = DriverSafetyTest.class.getClassLoader();
        Object editor = Proxy.newProxyInstance(loader, new Class<?>[]{SharedPreferences.Editor.class}, (self, m, a) -> {
            if (m.getName().equals("putString")) kept.put((String) a[0], a[1]);
            return m.getReturnType() == SharedPreferences.Editor.class ? self : null;
        });
        return (SharedPreferences) Proxy.newProxyInstance(loader, new Class<?>[]{SharedPreferences.class}, (self, m, a) ->
                m.getName().equals("edit") ? editor : kept.getOrDefault((String) a[0], a[1]));
    }

    @Test
    public void aReplacedDriverIsToldOnceForAGameItsDriverAndTheAppVersion() {
        SharedPreferences told = prefs(new HashMap<>());
        assertTrue(DriverSafety.tell(told, "game.desktop", "v863 > turnip26.2.0 @ 162"));
        assertFalse("the next start", DriverSafety.tell(told, "game.desktop", "v863 > turnip26.2.0 @ 162"));
        assertTrue("another game", DriverSafety.tell(told, "other.desktop", "v863 > turnip26.2.0 @ 162"));
        assertTrue("another driver", DriverSafety.tell(told, "game.desktop", "System > turnip26.2.0 @ 162"));
        assertTrue("a new app version", DriverSafety.tell(told, "game.desktop", "System > turnip26.2.0 @ 163"));
        assertFalse(DriverSafety.tell(told, "game.desktop", "System > turnip26.2.0 @ 163"));
    }
}
