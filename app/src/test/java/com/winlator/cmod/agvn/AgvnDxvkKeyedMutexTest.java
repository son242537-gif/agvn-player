/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * DXVK's d3d11.dll with and without the name of the keyed mutex extension (Electra's green movies, 10/12/2026), and the
 * wait that goes with the lock (its stripes). tools/agvn/tests/test_dxvk_wait.py looks into the app's own two builds.
 */
public class AgvnDxvkKeyedMutexTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static byte[] dll(String... names) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[5000]);
        for (String n : names) {
            out.write((n + "\0").getBytes(StandardCharsets.US_ASCII));
            out.write(new byte[300]);
        }
        return out.toByteArray();
    }

    /** A dll of {@code build} (AgvnDxvkKeyedMutex.WAIT): the extension's name, then its places in the machine code. */
    private static byte[] dll(String[][] build) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(dll("VK_KHR_win32_keyed_mutex"));
        for (String[] place : build) {
            out.write(AgvnDxvkKeyedMutex.bytes(place)[0]);
            out.write(new byte[200]);
        }
        return out.toByteArray();
    }

    private static int differ(byte[] a, byte[] b) {
        assertEquals(a.length, b.length);
        int n = 0;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) n++;
        return n;
    }

    /** Without the extension ReleaseSync left out the wait too: the movies had stripes where the picture moved. */
    @Test
    public void theWaitComesWithoutTheLockAndAllGoesBack() throws Exception {
        int[] changed = {3, 12}; // x64: jmp, xor eax, eax; arm64ec: three instructions
        for (int b = 0; b < AgvnDxvkKeyedMutex.WAIT.length; b++) {
            byte[] made = dll(AgvnDxvkKeyedMutex.WAIT[b]);
            File f = new File(tmp.newFolder(), "d3d11.dll");
            Files.write(f.toPath(), made);
            String said = AgvnDxvkKeyedMutex.set(f, true, true);
            assertTrue(said, said.contains("không dùng khoá") && said.contains("chờ GPU ghi xong từng khung phim"));
            byte[] now = Files.readAllBytes(f.toPath());
            String text = new String(now, StandardCharsets.ISO_8859_1);
            for (String[] place : AgvnDxvkKeyedMutex.WAIT[b]) {
                byte[][] forms = AgvnDxvkKeyedMutex.bytes(place);
                assertEquals("found by its first byte", forms[0][0], forms[1][0]);
                assertTrue(differ(forms[0], forms[1]) > 0);
                assertTrue(text.contains(new String(forms[1], StandardCharsets.ISO_8859_1)));
            }
            assertTrue(differ(made, now) > 1 && differ(made, now) <= 1 + changed[b]);
            assertEquals("the same game again", said, AgvnDxvkKeyedMutex.set(f, true, true));
            assertArrayEquals(now, Files.readAllBytes(f.toPath()));
            // AGVN_MOVIE_WAIT=0: only the letter, as before
            said = AgvnDxvkKeyedMutex.set(f, true, false);
            assertTrue(said, said.contains("không chờ"));
            assertEquals(1, differ(made, Files.readAllBytes(f.toPath())));
            // a container the app left with the letter alone gets the wait at the game's next start
            assertTrue(AgvnDxvkKeyedMutex.set(f, true, true).contains("từng khung phim"));
            assertArrayEquals(now, Files.readAllBytes(f.toPath()));
            assertNull(AgvnDxvkKeyedMutex.set(f, false, false)); // another game
            assertArrayEquals(made, Files.readAllBytes(f.toPath()));
            assertFalse(new File(f.getPath() + AgvnDxvkKeyedMutex.MARK).exists());
        }
    }

    /** Past the closed way out, the call would lead nowhere: both places are changed, or none. */
    @Test
    public void onePlaceAloneIsNotChanged() throws Exception {
        for (String[][] build : AgvnDxvkKeyedMutex.WAIT) {
            String[][][] wrong = {{build[0]}, {build[1]}, {build[0], build[1], build[1]}};
            for (String[][] places : wrong) {
                byte[] made = dll(places);
                File f = new File(tmp.newFolder(), "d3d11.dll");
                Files.write(f.toPath(), made);
                assertTrue(AgvnDxvkKeyedMutex.set(f, true, true).contains("không chờ"));
                assertEquals("the letter only", 1, differ(made, Files.readAllBytes(f.toPath())));
            }
        }
    }

    @Test
    public void oneLetterGoesAndComesBack() throws Exception {
        byte[] made = dll("VK_KHR_win32_surface", "VK_KHR_win32_keyed_mutex", "VK_KHR_swapchain");
        File f = new File(tmp.newFolder(), "d3d11.dll"), mark = new File(f.getPath() + AgvnDxvkKeyedMutex.MARK);
        Files.write(f.toPath(), made);
        assertNull("another game's start, nothing changed before", AgvnDxvkKeyedMutex.set(f, false, false));
        assertNotNull(AgvnDxvkKeyedMutex.set(f, true, true));
        byte[] off = Files.readAllBytes(f.toPath());
        assertEquals("one byte", 1, differ(made, off));
        String text = new String(off, StandardCharsets.ISO_8859_1);
        assertTrue(text.contains("VK_KHR_win32_keyed_muteX\0") && !text.contains("VK_KHR_win32_keyed_mutex\0"));
        assertTrue(text.contains("VK_KHR_win32_surface\0"));
        assertTrue(mark.exists());
        assertNotNull("the same game again", AgvnDxvkKeyedMutex.set(f, true, true));
        assertArrayEquals(off, Files.readAllBytes(f.toPath()));
        assertTrue(mark.exists());
        // the next start of any other game in the container
        assertNull(AgvnDxvkKeyedMutex.set(f, false, false));
        assertArrayEquals(made, Files.readAllBytes(f.toPath()));
        assertFalse(mark.exists());
    }

    @Test
    public void aDllThatIsNotThisDxvkIsLeftAsItIs() throws Exception {
        File dir = tmp.newFolder();
        File wined3d = new File(dir, "d3d11.dll");
        byte[] other = dll("wined3d", "VK_KHR_swapchain");
        Files.write(wined3d.toPath(), other);
        assertNull(AgvnDxvkKeyedMutex.set(wined3d, true, true));
        assertArrayEquals(other, Files.readAllBytes(wined3d.toPath()));
        assertFalse(new File(wined3d.getPath() + AgvnDxvkKeyedMutex.MARK).exists());
        File twice = new File(tmp.newFolder(), "d3d11.dll");
        byte[] two = dll("VK_KHR_win32_keyed_mutex", "VK_KHR_win32_keyed_mutex");
        Files.write(twice.toPath(), two);
        assertNull("named twice: not the file this was read from", AgvnDxvkKeyedMutex.set(twice, true, true));
        assertArrayEquals(two, Files.readAllBytes(twice.toPath()));
        assertNull("no file", AgvnDxvkKeyedMutex.set(new File(dir, "none.dll"), true, true));
        // DXVK unpacked anew over a changed copy: the mark alone is cleared
        File fresh = new File(tmp.newFolder(), "d3d11.dll"), mark = new File(fresh.getPath() + AgvnDxvkKeyedMutex.MARK);
        byte[] made = dll("VK_KHR_win32_keyed_mutex");
        Files.write(fresh.toPath(), made);
        assertTrue(mark.createNewFile());
        assertNull(AgvnDxvkKeyedMutex.set(fresh, false, false));
        assertFalse(mark.exists());
        assertArrayEquals(made, Files.readAllBytes(fresh.toPath()));
    }

    @Test
    public void theAppsOwnDxvkNamesTheExtensionOnceAndTheStartPutsItBack() throws Exception {
        File activity = new File("src/main/java/com/winlator/cmod/XServerDisplayActivity.java");
        String start = new String(Files.readAllBytes(activity.toPath()), StandardCharsets.UTF_8);
        int unpacked = start.indexOf("                setupWineSystemFiles();");
        int set = start.indexOf("AgvnDxvkKeyedMutex.apply(container,");
        int wine = start.indexOf("setupXEnvironment();", set);
        // after DXVK is unpacked, before Wine starts, at every game's start
        assertTrue(unpacked > 0 && set > unpacked && wine > set);
        String electra = new String(Files.readAllBytes(
                new File("src/main/java/com/winlator/cmod/agvn/AgvnElectra.java").toPath()), StandardCharsets.UTF_8);
        assertTrue(electra.contains("if (turnip && shared && !AgvnGpuAlloc.hidden(left)) {"));
        assertTrue(electra.indexOf("noLock = false;") < electra.indexOf("noLock = true;"));
        // the wait unless the game's variables say AGVN_MOVIE_WAIT=0, and the session's events tell what the dll does
        assertTrue(electra.contains("waits = !\"0\".equals(env.get(WAIT));"));
        assertTrue(electra.contains("return n == null ? null : n + dll;"));
        assertEquals("", AgvnDxvkKeyedMutex.takeNote());
    }
}
