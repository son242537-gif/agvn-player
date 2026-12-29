/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONException;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** The files the library is read from, when a phone goes off or is full while one is written. */
public class AgvnLibraryFileTest {
    private static final String ENTRY = "[Desktop Entry]\nName=Hầm ngục 2\nExec=env WINEPREFIX=\"/w\" wine \"/g/Game.exe\"\nType=Application\n"
            + "\n[Extra Data]\nagvnEngine=UNITY\nlastRunAt=1700000000000\n";
    private static final String SETTINGS = "{\"id\":1,\"name\":\"a \\\"}\\\\\",\"extraData\":{\"x\":\"{\"},\"wineVersion\":\"proton-10\"}";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** Writes {@code file}, whose copy the test makes, or leaves out, itself. */
    private static void write(File file, String text) {
        file.getParentFile().mkdirs();
        AgvnLibraryFile.WAITING.add(file);
        assertTrue(AgvnLibraryFile.write(file, text));
    }

    private static void save(File file, String text) {
        write(file, text);
        AgvnLibraryFile.keep(file);
    }

    private static void put(File f, byte[] data) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), data);
    }

    private static byte[] cut(String text, int length) {
        return Arrays.copyOf(text.getBytes(StandardCharsets.UTF_8), length);
    }

    private static String text(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private File entry(String name) {
        return new File(tmp.getRoot(), "xuser-1/.wine/drive_c/users/xuser/Desktop/" + name + ".desktop");
    }

    private File settings(int id) {
        return new File(tmp.getRoot(), "xuser-" + id + "/.container");
    }

    @Test
    public void anEmptyOrCutFileIsAnsweredFromItsCopy() throws Exception {
        for (File file : new File[]{settings(7), entry("Hầm ngục 2")}) {
            String last = file.getName().equals(".container") ? SETTINGS : ENTRY;
            save(file, last.replace("1", "3"));
            save(file, last);
            assertEquals(last, text(file));
            assertEquals(last, AgvnLibraryFile.read(file));
            for (int length = 0; length < last.getBytes(StandardCharsets.UTF_8).length; length++) {
                String cut = new String(cut(last, length), StandardCharsets.UTF_8);
                if (cut.contains("\nExec=") && cut.endsWith("\n")) continue; // right at the end of a line: nothing tells
                put(file, cut(last, length));
                assertEquals("cut at " + length, last, AgvnLibraryFile.read(file));
            }
            put(file, new byte[4096]); // the file system had its length, not yet its data
            assertEquals(last, AgvnLibraryFile.read(file));
            write(file, last); // the next save makes it whole
            assertEquals(last, text(file));
            assertTrue(file.delete());
            assertEquals("", AgvnLibraryFile.read(file)); // deleted: the copy does not bring it back
        }
    }

    @Test
    public void theCopyIsMadeByItself() throws Exception {
        File file = settings(1);
        assertTrue(file.getParentFile().mkdir());
        assertTrue(AgvnLibraryFile.write(file, "{\"name\":\"a\"}"));
        assertTrue(AgvnLibraryFile.write(file, SETTINGS));
        for (int i = 0; i < 200 && !AgvnLibraryFile.copyOf(file).isFile(); i++) Thread.sleep(50);
        assertEquals(SETTINGS, text(AgvnLibraryFile.copyOf(file)));
    }

    @Test
    public void aGameKeepsItsExeAndItsSettings() throws Exception {
        File file = entry("Game");
        save(file, ENTRY);
        put(file, new byte[0]);
        assertEquals("/g/Game.exe", AgvnHtmlGame.exeIn(file).getPath().replace(File.separatorChar, '/'));
        assertEquals("UNITY", AgvnHtmlGame.readExtras(file).get("agvnEngine"));
        assertTrue(AgvnDesktopExtras.put(file, Collections.singletonMap("lastRunAt", "9")));
        assertEquals(ENTRY.replace("1700000000000", "9"), text(file)); // it had lost its Exec line for good
        // broken before there was a copy: what is left of it is read
        File old = entry("Old");
        put(old, cut(ENTRY, 60));
        assertEquals(new String(cut(ENTRY, 60), StandardCharsets.UTF_8), AgvnLibraryFile.read(old));
    }

    @Test
    public void oneBrokenEnvironmentHidesNoOther() throws Exception {
        put(settings(1), cut(SETTINGS, 40)); // cut before there was a copy
        save(settings(2), SETTINGS);
        put(settings(2), new byte[0]);
        put(settings(3), new byte[0]);
        put(settings(40), "{}".getBytes(StandardCharsets.UTF_8));
        put(new File(tmp.getRoot(), "xuser-old/.container"), "{}".getBytes(StandardCharsets.UTF_8));
        put(new File(tmp.getRoot(), "xuser/.container"), "{}".getBytes(StandardCharsets.UTF_8));
        Map<Integer, String> loaded = new TreeMap<>();
        AgvnLibraryFile.environments(tmp.getRoot(), (id, settings) -> {
            if (!AgvnLibraryFile.whole(".container", settings)) throw new JSONException("Unterminated object");
            loaded.put(id, settings);
        });
        assertEquals("{2=" + SETTINGS + ", 40={}}", loaded.toString());
        AgvnLibraryFile.environments(new File(tmp.getRoot(), "none"), (id, settings) -> loaded.clear());
        assertEquals(2, loaded.size());
    }

    @Test
    public void aFailedWriteLeavesTheFileAndTheSameTextWritesNothing() throws Exception {
        File file = entry("Game");
        save(file, ENTRY);
        assertTrue(file.setLastModified(1_700_000_000_000L));
        assertTrue(AgvnLibraryFile.write(file, ENTRY));
        assertEquals(1_700_000_000_000L, file.lastModified());
        assertTrue(new File(AgvnLibraryFile.partOf(file), "x").mkdirs()); // the side file cannot be written
        assertFalse(AgvnLibraryFile.write(file, ENTRY + "more=1\n"));
        assertEquals(ENTRY, text(file));
        // an environment deleted while a game of it ran is not made again
        assertFalse(AgvnLibraryFile.write(settings(9), SETTINGS));
        assertFalse(settings(9).getParentFile().exists());
    }

    @Test
    public void theCopyIsNoSecondGame() throws Exception {
        File a = entry("A"), b = entry("B"), desktop = a.getParentFile();
        save(a, ENTRY);
        save(b, ENTRY);
        String[] there = desktop.list();
        Arrays.sort(there);
        assertArrayEquals(new String[]{AgvnLibraryFile.COPIES, "A.desktop", "B.desktop"}, there);
        put(new File(desktop, "notes.txt"), new byte[1]);
        // a copy of all that may be saves in the Windows user folder, of a game that is not known, has no game's entry
        put(new File(desktop.getParentFile(), "Documents/Studio/1.sav"), new byte[1]);
        File zip = new File(tmp.getRoot(), "all.zip");
        AgvnSaveOwners owners = new AgvnSaveOwners(new AgvnSaveOwners.Game("A", new File("A.exe"), null, ""), Collections.emptyList());
        assertEquals(1, new AgvnSaveSet("A", Collections.emptyList(), desktop.getParentFile(), () -> owners, new File("none"), null).write(zip));
        assertEquals(Arrays.asList(AgvnSaveTransfer.MARKER, "profile/Documents/Studio/1.sav"), AgvnSaveTransfer.names(AgvnSaveTransfer.file(zip)));

        // A is deleted, and another game gets its name: the copy of the first one does not answer for that
        assertTrue(a.delete());
        write(a, ENTRY.replace("UNITY", "RENPY"));
        put(a, new byte[0]);
        assertEquals("", AgvnLibraryFile.read(a));
        // the copy of a deleted game goes when the next one is made
        assertTrue(a.delete());
        save(b, ENTRY);
        save(a, ENTRY);
        assertTrue(b.delete());
        save(a, ENTRY.replace("UNITY", "RENPY"));
        assertArrayEquals(new String[]{"A.desktop"}, AgvnLibraryFile.copyOf(a).getParentFile().list());
        assertEquals(ENTRY.replace("UNITY", "RENPY"), text(AgvnLibraryFile.copyOf(a)));
    }
}
