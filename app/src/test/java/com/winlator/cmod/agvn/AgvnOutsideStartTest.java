/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;

import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Another app opens only a game of the library, by the library's own card; the app, its icons and adb are not asked. */
public class AgvnOutsideStartTest {
    private static final String APP = "com.agvn.player", ADB = "com.android.shell", FRONT_END = "org.example.frontend";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File data, nine, ten, download;
    private File[] desktops;
    private Set<String> saved = Collections.emptySet();
    /** A phone that keeps one set of names. */
    private final Context phone = new ContextWrapper(null) {
        @Override
        public SharedPreferences getSharedPreferences(String name, int mode) {
            return answer(SharedPreferences.class, (self, call, args) -> call.getName().equals("edit") ? editor : saved);
        }
    };
    private final SharedPreferences.Editor editor = answer(SharedPreferences.Editor.class, (self, call, args) -> {
        if (call.getName().equals("putStringSet")) saved = (Set<String>) args[1];
        return call.getName().equals("apply") ? null : self;
    });

    private static <T> T answer(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    @Before
    public void setUp() throws IOException {
        data = tmp.newFolder("data");
        nine = tmp.newFolder("data", "xuser-1", "Desktop");
        ten = tmp.newFolder("data", "xuser-2", "Desktop");
        download = tmp.newFolder("Download");
        desktops = new File[]{nine, ten};
    }

    /** A card as "Thêm game" writes it, with the line "Xuất" adds. */
    private static File card(File folder, String name, String exe, int container) throws IOException {
        File card = new File(folder, name + ".desktop");
        String text = "[Desktop Entry]\nName=" + name + "\nExec=env WINEPREFIX=\"/home/xuser-" + container + "/.wine\" wine \"" + exe
                + "\"\nType=Application\n\n[Extra Data]\nuuid=1\ncontainer_id:" + container + "\n";
        Files.write(card.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return card;
    }

    @Test
    public void theAppItsIconsAndAdbAreNotAsked() {
        for (int sdk : new int[]{30, 33, 35, 36}) { // Android checks the name, adb gives its own
            for (boolean ownCard : new boolean[]{true, false}) {
                assertTrue(AgvnOutsideStart.trusted(APP, APP, sdk, ownCard));
                assertTrue(AgvnOutsideStart.trusted(ADB, APP, sdk, ownCard));
                assertFalse(AgvnOutsideStart.trusted(FRONT_END, APP, sdk, ownCard));
                assertFalse("not named", AgvnOutsideStart.trusted(null, APP, sdk, ownCard));
            }
        }
        for (int sdk : new int[]{28, 29}) { // any app can give any name there, and adb gives none
            assertTrue(AgvnOutsideStart.trusted(APP, APP, sdk, true));
            assertTrue("adb", AgvnOutsideStart.trusted(null, APP, sdk, true));
            assertFalse(AgvnOutsideStart.trusted(FRONT_END, APP, sdk, true));
            assertFalse("another app that calls itself this one", AgvnOutsideStart.trusted(APP, APP, sdk, false));
            assertFalse(AgvnOutsideStart.trusted(null, APP, sdk, false));
        }
    }

    @Test
    public void eachAppIsAskedAboutOnce() {
        saved = Collections.singleton("org.example.first"); // the set Android hands out must not be changed
        AgvnOutsideStart.allow(phone, FRONT_END);
        AgvnOutsideStart.allow(phone, null); // Android does not name it: asked about each time
        assertEquals(new HashSet<>(Arrays.asList("org.example.first", FRONT_END)), AgvnOutsideStart.allowed(phone));
    }

    @Test
    public void aCardInTheAppsFolderIsThereForReal() throws IOException {
        File game = card(nine, "Game", "/sdcard/AGVN/Game/Game.exe", 1), evil = card(download, "Evil", "/sdcard/Download/evil.exe", 1);
        assertTrue(AgvnOutsideStart.inside(data, game));
        assertTrue("a game removed since", AgvnOutsideStart.inside(data, new File(nine, "Gone.desktop")));
        assertFalse(AgvnOutsideStart.inside(data, evil));
        assertFalse(AgvnOutsideStart.inside(data, new File(nine, "../../../Download/Evil.desktop")));
        assertFalse("a folder of a like name", AgvnOutsideStart.inside(data, new File(data.getPath() + "2/Evil.desktop")));
    }

    @Test
    public void aLinkOutOfTheAppsFolderLeadsOut() throws IOException {
        File drive = new File(data, "d");
        try {
            Files.createSymbolicLink(drive.toPath(), download.toPath());
        } catch (IOException | UnsupportedOperationException e) {
            Assume.assumeNoException("no right to make links on this computer", e);
        }
        card(download, "Evil", "/sdcard/Download/evil.exe", 1);
        assertFalse(AgvnOutsideStart.inside(data, new File(drive, "Evil.desktop")));
    }

    @Test
    public void onlyTheLibrarysOwnCardRuns() throws IOException {
        File game = card(nine, "Game", "/sdcard/AGVN/Game/Game.exe", 1);
        assertEquals("a front end that names the library's card", game, AgvnOutsideStart.card(desktops, 0, game));
        assertNull("a program of the other app's", AgvnOutsideStart.card(desktops, 0,
                card(download, "Evil", "/sdcard/Download/evil.exe", 1)));
        assertNull("a game removed since", AgvnOutsideStart.card(desktops, 0, new File(nine, "Gone.desktop")));
        assertNull("no card named", AgvnOutsideStart.card(desktops, 0, new File("")));
        assertNull("the desktop's folder", AgvnOutsideStart.card(desktops, 0, nine));
        assertNull(AgvnOutsideStart.card(desktops, 0, new File(nine, "..")));
        assertNull("no environment yet", AgvnOutsideStart.card(new File[0], 0, game));
        File note = new File(nine, "note.txt"); // a file a Windows program left on its desktop
        Files.write(note.toPath(), "Exec=wine \"/sdcard/Download/evil.exe\"".getBytes(StandardCharsets.UTF_8));
        assertNull("not a card", AgvnOutsideStart.card(desktops, 0, note));
    }

    @Test
    public void aCopyForAFrontEndOpensTheLibrarysCard() throws IOException {
        File first = card(nine, "Game", "/sdcard/AGVN/Game/Game.exe", 1), second = card(ten, "Game", "/sdcard/AGVN/Two/Game.exe", 2);
        File copy = card(download, "Game", "/sdcard/AGVN/Two/Game.exe", 2);
        assertEquals("in the environment it names", second, AgvnOutsideStart.card(desktops, 1, copy));
        assertEquals(first, AgvnOutsideStart.card(desktops, 0, copy));

        // another app writes its own program into the copy: the library's card runs, not that one
        card(download, "Game", "/sdcard/Download/evil.exe", 1);
        assertEquals(first, AgvnOutsideStart.card(desktops, 0, copy));

        assertTrue(second.delete()); // moved to the other environment since
        assertEquals(first, AgvnOutsideStart.card(desktops, 1, copy));
    }

    @Test
    public void aCopyRenamedSinceIsFoundByItsProgram() throws IOException {
        card(nine, "Another", "/sdcard/AGVN/Another/Game.exe", 1);
        File game = card(ten, "Game (Việt hoá)", "/sdcard/AGVN/Game/Game.exe", 2);
        File copy = card(download, "Game", "/sdcard/AGVN/Game/Game.exe", 1); // the environment's part of the line is not the program
        assertEquals(game, AgvnOutsideStart.card(desktops, 0, copy));

        Files.write(copy.toPath(), "[Desktop Entry]\nName=Game\n".getBytes(StandardCharsets.UTF_8));
        Files.write(new File(nine, "Empty.desktop").toPath(), new byte[0]);
        assertNull("no program is not the same program", AgvnOutsideStart.card(desktops, 0, copy));

        Files.write(copy.toPath(), new byte[1 << 20]); // not a card: not read
        assertNull(AgvnOutsideStart.card(desktops, 0, copy));
    }
}
