/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;

/** A game that changes its environment does not take the place of another game's saves there without a question. */
public class AgvnChangeEnvironmentTest {
    private static final List<AgvnSaveLocations.Location> NONE = Collections.emptyList(),
            UNITY = place("profile/AppData/LocalLow/Studio/Kana"), RENPY = place("game/game/saves");
    private static final File KANA = new File("/storage/emulated/0/AGVN/Kana/Kana.exe"),
            KANA_2 = new File("/storage/emulated/0/AGVN/Kana v2/Kana v2.exe");

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static List<AgvnSaveLocations.Location> place(String zipPath) {
        return Collections.singletonList(new AgvnSaveLocations.Location(new File("xuser-1", zipPath), zipPath, null));
    }

    private static void put(File root, String path) throws Exception {
        File f = new File(root, ".wine/drive_c/users/xuser/" + path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), new byte[]{1});
    }

    @Test
    public void onlySavesThatTheMoveCouldReplaceCount() throws Exception {
        File root = tmp.newFolder("xuser-2");
        assertFalse("never played there", AgvnChangeEnvironment.savesAt(UNITY, root));
        put(root, "AppData/LocalLow/Studio/Other/slot1.dat");
        assertFalse("another game's", AgvnChangeEnvironment.savesAt(UNITY, root));
        assertFalse("a place that is not known", AgvnChangeEnvironment.savesAt(NONE, root));
        put(root, "AppData/LocalLow/Studio/Kana/slot1.dat");
        assertTrue("the copy \"Kana (2)\" was played there", AgvnChangeEnvironment.savesAt(UNITY, root));
        assertFalse("saves in the game's own folder stay there", AgvnChangeEnvironment.savesAt(RENPY, root));
    }

    @Test
    public void aCopyAndAnotherVersionSaveInTheGamesPlace() {
        assertTrue("\"Nhân bản\"", AgvnChangeEnvironment.share(KANA, NONE, KANA, NONE));
        assertTrue("another version", AgvnChangeEnvironment.share(KANA, UNITY, KANA_2, place("profile/AppData/LocalLow/studio/kana")));
        assertFalse(AgvnChangeEnvironment.share(KANA, UNITY, KANA_2, place("profile/AppData/LocalLow/Studio/Other")));
        assertFalse("each Ren'Py game has this one, in its own folder", AgvnChangeEnvironment.share(KANA, RENPY, KANA_2, RENPY));
        assertFalse("two web games: no exe", AgvnChangeEnvironment.share(new File(""), RENPY, new File(""), RENPY));
    }

    @Test
    public void thePlayerIsAskedBeforeAnythingMoves() throws Exception {
        String code = new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/AgvnChangeEnvironment.java").toPath()),
                StandardCharsets.UTF_8);
        int look = code.indexOf("asked ? null : sharer(s, target)"), go = code.indexOf("Shortcut moved = move(a, s, target, told);");
        assertTrue(look > 0 && look < go);
        assertTrue(code.substring(look, go).contains("R.string.agvn_nc_lib_move_shared"));
    }
}
