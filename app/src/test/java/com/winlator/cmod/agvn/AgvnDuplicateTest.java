/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** "Nhân bản" makes a game of its own, a change of environment moves the game, and removing one removes all of it. */
public class AgvnDuplicateTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File put(String path, String text, long date) throws Exception {
        File f = new File(tmp.getRoot(), path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        assertTrue(f.setLastModified(date));
        return f;
    }

    @Test
    public void theCopyHasPicturesAndAProfileOfItsOwn() throws Exception {
        put("icons/Toeha.user.png", "picked", 1000000);
        put("icons/Toeha.png.agvn", "1", 2000000);
        put("profiles/Toeha/agvn-profile.json", "{}", 3000000);
        put("icons/Toeha (2).user.png", "of a copy removed before", 4000000);
        AgvnNamedFiles.carry(tmp.getRoot(), "Toeha", "Toeha (2)", true);
        assertEquals("picked", read("icons/Toeha (2).user.png"));
        assertEquals("the icon is not made again over the picked one", "1", read("icons/Toeha (2).png.agvn"));
        assertEquals("{}", read("profiles/Toeha (2)/agvn-profile.json"));
        assertEquals("a profile edited in the game's folder since is still the newer one", 3000000,
                AgvnNamedFiles.profile(tmp.getRoot(), "Toeha (2)").lastModified());
        assertFalse("there was none", new File(tmp.getRoot(), "icons/Toeha (2).png").exists());
        assertEquals("the game keeps its own", "picked", read("icons/Toeha.user.png"));
    }

    @Test
    public void aGameOnTheDriveCOfItsEnvironmentRunsOnlyThere() throws Exception {
        File root = tmp.newFolder("xuser-1"), games = tmp.newFolder("AGVN");
        assertTrue(AgvnChangeEnvironment.inside(root, new File(root, ".wine/drive_c/Games/A/a.exe"), ""));
        assertTrue("a web game has no exe", AgvnChangeEnvironment.inside(root, new File(""), new File(root, ".wine/drive_c/W").getPath()));
        assertFalse(AgvnChangeEnvironment.inside(root, new File(games, "A/a.exe"), new File(games, "A").getPath()));
        assertFalse("another environment", AgvnChangeEnvironment.inside(root, new File(tmp.getRoot(), "xuser-10/.wine/drive_c/a.exe"), ""));
    }

    @Test
    public void theLibraryUsesOneWayForEach() throws Exception {
        String library = source("ShortcutsFragment.java"), editor = source("ui/shortcut/ShortcutEditorV2.kt");
        assertFalse("a copy under the same name and id", library.contains("cloneToContainer"));
        assertTrue(library.contains("AgvnDuplicate.start("));
        assertFalse("the game stayed where it was as well", editor.contains("cloneToContainer"));
        assertTrue(editor.contains("AgvnChangeEnvironment.start("));
        assertTrue("the games of a copied environment", source("container/ContainerManager.java").contains("AgvnDuplicate.split("));
    }

    private String read(String path) throws Exception {
        return new String(Files.readAllBytes(new File(tmp.getRoot(), path).toPath()), StandardCharsets.UTF_8);
    }

    private static String source(String file) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
