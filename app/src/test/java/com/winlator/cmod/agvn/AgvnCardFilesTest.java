/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** The files of a library card: their names, a copy of one, and another name for one. */
public class AgvnCardFilesTest {
    private static final String CARD = "[Desktop Entry]\nName=Toeha\nExec=env WINEPREFIX=\"/home/xuser-1/.wine\" wine \"/s/Toeha/Toeha.exe\"\n"
            + "Icon=Toeha\ncontainer_id:1\n\n[Extra Data]\nuuid=abc\nlastRunAt=17\nfavorite=1\nagvnMoveTo=3\nagvnControlsOwn=9\n"
            + "controlsProfile=9\nenvVars=Name=x\n";

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File one, two;

    @Before
    public void desktops() throws Exception {
        one = tmp.newFolder("one");
        two = tmp.newFolder("two");
        put(one, "Toeha.desktop", CARD);
    }

    private static File put(File dir, String name, String text) throws Exception {
        File f = new File(dir, name);
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    @Test
    public void aCopyGetsTheNextFreeNumberInEveryEnvironment() throws Exception {
        put(two, "TOEHA (2).desktop", CARD);
        put(two, "Setup.lnk", "");
        put(two, "Save.txt", "");
        new File(two, ".agvn-copy").mkdir();
        Set<String> taken = AgvnCardFiles.names(Arrays.asList(one, two, new File(two, "gone")));
        assertEquals("small letters: shared storage does not tell them apart",
                new HashSet<>(Arrays.asList("toeha", "toeha (2)", "setup")), taken);
        assertEquals("Toeha (3)", AgvnCardFiles.copyName("Toeha", taken));
        assertEquals("a copy of a copy counts on", "Toeha (3)", AgvnCardFiles.copyName("Toeha (2)", taken));
        assertEquals("a year is part of the name", "Toeha (2026) (2)", AgvnCardFiles.copyName("Toeha (2026)", taken));
        assertEquals("(2) (2)", AgvnCardFiles.copyName("(2)", taken));
    }

    @Test
    public void aCopyIsAGameOfItsOwn() throws Exception {
        File copy = new File(two, "Toeha (2).desktop");
        assertTrue(AgvnCardFiles.write(new File(one, "Toeha.desktop"), copy, 2, AgvnDuplicate.NOT_COPIED));
        String text = read(copy);
        assertTrue(text, text.startsWith("[Desktop Entry]\nName=Toeha (2)\nExec=env WINEPREFIX"));
        assertTrue("in its environment", text.contains("\ncontainer_id:2\n"));
        assertTrue("with the icon of the first", text.contains("\nIcon=Toeha\n"));
        Map<String, String> extras = AgvnReimport.extras(copy);
        for (String key : new String[]{"uuid", "lastRunAt", "agvnMoveTo", "agvnControlsOwn"}) assertFalse(key, extras.containsKey(key));
        assertEquals("the same keys, copied when they are edited", "9", extras.get("controlsProfile"));
        assertEquals("1", extras.get("favorite"));
        assertEquals("a setting that looks like a name", "Name=x", extras.get("envVars"));
        assertEquals("the game itself stays as it was", CARD, read(new File(one, "Toeha.desktop")));
    }

    @Test
    public void nothingIsMadeOfAnEmptyCard() throws Exception {
        File copy = new File(two, "X (2).desktop");
        assertFalse(AgvnCardFiles.write(put(one, "X.desktop", ""), copy, 2, Collections.emptySet()));
        assertFalse(AgvnCardFiles.write(new File(one, "none.desktop"), copy, 2, Collections.emptySet()));
        assertFalse(copy.exists());
    }

    @Test
    public void anotherNameTakesTheWindowsLinkAlong() throws Exception {
        put(one, "Toeha.lnk", "link");
        put(one, "Toeha.bat", "bat");
        File card = AgvnCardFiles.rename(new File(one, "Toeha.desktop"), "Truyen v1.2", 1);
        assertEquals(new File(one, "Truyen v1.2.desktop"), card);
        assertEquals("only the name is another", CARD.replace("Name=Toeha", "Name=Truyen v1.2"), read(card));
        assertEquals("a .lnk left behind made the old card again", new HashSet<>(Arrays.asList("Truyen v1.2.desktop", "Truyen v1.2.lnk",
                "Truyen v1.2.bat")), new HashSet<>(Arrays.asList(one.list())));
    }

    @Test
    public void aNameThatIsThereIsNeverWrittenOver() throws Exception {
        File other = put(one, "Kana.desktop", "other");
        assertNull(AgvnCardFiles.rename(new File(one, "Toeha.desktop"), "Kana", 1));
        assertEquals("other", read(other));
        assertEquals(CARD, read(new File(one, "Toeha.desktop")));
    }

    @Test
    public void anIconStaysWhileACardHasItsId() throws Exception {
        assertTrue(AgvnCardFiles.hasId(Arrays.asList(two, one), "abc"));
        assertFalse(AgvnCardFiles.hasId(Arrays.asList(two, one), "ab"));
        assertFalse(AgvnCardFiles.hasId(Collections.singletonList(new File(one, "none")), "abc"));
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }
}
