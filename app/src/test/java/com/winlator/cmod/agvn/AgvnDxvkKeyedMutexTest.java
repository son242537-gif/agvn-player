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

/** DXVK's d3d11.dll with and without the name of the keyed mutex extension (Electra's green movies, 10/12/2026). */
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

    @Test
    public void oneLetterGoesAndComesBack() throws Exception {
        byte[] made = dll("VK_KHR_win32_surface", "VK_KHR_win32_keyed_mutex", "VK_KHR_swapchain");
        File f = new File(tmp.newFolder(), "d3d11.dll"), mark = new File(f.getPath() + AgvnDxvkKeyedMutex.MARK);
        Files.write(f.toPath(), made);
        assertNull("another game's start, nothing changed before", AgvnDxvkKeyedMutex.set(f, false));
        assertNotNull(AgvnDxvkKeyedMutex.set(f, true));
        byte[] off = Files.readAllBytes(f.toPath());
        assertEquals(made.length, off.length);
        int differ = 0;
        for (int i = 0; i < made.length; i++) if (made[i] != off[i]) differ++;
        assertEquals("one byte", 1, differ);
        String text = new String(off, StandardCharsets.ISO_8859_1);
        assertTrue(text.contains("VK_KHR_win32_keyed_muteX\0") && !text.contains("VK_KHR_win32_keyed_mutex\0"));
        assertTrue(text.contains("VK_KHR_win32_surface\0"));
        assertTrue(mark.exists());
        assertNull("the same game again", AgvnDxvkKeyedMutex.set(f, true));
        assertTrue(mark.exists());
        // the next start of any other game in the container
        assertNotNull(AgvnDxvkKeyedMutex.set(f, false));
        assertArrayEquals(made, Files.readAllBytes(f.toPath()));
        assertFalse(mark.exists());
    }

    @Test
    public void aDllThatIsNotThisDxvkIsLeftAsItIs() throws Exception {
        File dir = tmp.newFolder();
        File wined3d = new File(dir, "d3d11.dll");
        byte[] other = dll("wined3d", "VK_KHR_swapchain");
        Files.write(wined3d.toPath(), other);
        assertNull(AgvnDxvkKeyedMutex.set(wined3d, true));
        assertArrayEquals(other, Files.readAllBytes(wined3d.toPath()));
        assertFalse(new File(wined3d.getPath() + AgvnDxvkKeyedMutex.MARK).exists());
        File twice = new File(tmp.newFolder(), "d3d11.dll");
        byte[] two = dll("VK_KHR_win32_keyed_mutex", "VK_KHR_win32_keyed_mutex");
        Files.write(twice.toPath(), two);
        assertNull("named twice: not the file this was read from", AgvnDxvkKeyedMutex.set(twice, true));
        assertArrayEquals(two, Files.readAllBytes(twice.toPath()));
        assertNull("no file", AgvnDxvkKeyedMutex.set(new File(dir, "none.dll"), true));
        // DXVK unpacked anew over a changed copy: the mark alone is cleared
        File fresh = new File(tmp.newFolder(), "d3d11.dll"), mark = new File(fresh.getPath() + AgvnDxvkKeyedMutex.MARK);
        byte[] made = dll("VK_KHR_win32_keyed_mutex");
        Files.write(fresh.toPath(), made);
        assertTrue(mark.createNewFile());
        assertNull(AgvnDxvkKeyedMutex.set(fresh, false));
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
    }
}
