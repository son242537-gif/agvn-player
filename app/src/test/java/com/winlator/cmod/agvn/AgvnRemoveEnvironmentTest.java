/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.R;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

/** What the question before an environment is removed says, and which saves lie in the environment. */
public class AgvnRemoveEnvironmentTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private File root, user, games;

    @Before
    public void folders() throws Exception {
        root = tmp.newFolder("xuser-1");
        user = new File(root, ".wine/drive_c/users/xuser");
        games = tmp.newFolder("AGVN");
    }

    private static void put(File dir, String path) throws Exception {
        File f = new File(dir, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), new byte[]{1});
    }

    private static AgvnSaveLocations.Location place(File dir, String zipPath) {
        return new AgvnSaveLocations.Location(dir, zipPath, null);
    }

    @Test
    public void theQuestionSaysWhatIsLostAndWhatStays() {
        assertEquals(Collections.singletonList(R.string.agvn_ui_app_env_remove_message), AgvnRemoveEnvironment.lines(0, 0, 0, 0, false));
        assertEquals("the game files stay", Arrays.asList(R.string.agvn_nc_lib_env_games, R.string.agvn_nc_lib_env_files_stay,
                R.string.agvn_nc_lib_env_move), AgvnRemoveEnvironment.lines(5, 0, 0, 0, false));
        assertEquals(Arrays.asList(R.string.agvn_nc_lib_env_games, R.string.agvn_nc_lib_env_saves, R.string.agvn_nc_lib_env_files_stay,
                R.string.agvn_nc_lib_env_move), AgvnRemoveEnvironment.lines(5, 3, 0, 0, false));
        assertEquals("but not those of a game on drive C:", Arrays.asList(R.string.agvn_nc_lib_env_games, R.string.agvn_nc_lib_env_saves,
                R.string.agvn_nc_lib_env_installed, R.string.agvn_nc_lib_env_move), AgvnRemoveEnvironment.lines(5, 3, 1, 0, false));
        assertEquals("all are on drive C:, and none of them can be moved", Arrays.asList(R.string.agvn_nc_lib_env_games,
                R.string.agvn_nc_lib_env_installed_all), AgvnRemoveEnvironment.lines(2, 0, 2, 0, false));
    }

    @Test
    public void afterTheCopyItSaysWhoseSavesAreSafeAndWhoseAreNot() {
        assertEquals(Arrays.asList(R.string.agvn_nc_lib_env_games, R.string.agvn_nc_lib_env_kept, R.string.agvn_nc_lib_env_files_stay,
                R.string.agvn_nc_lib_env_move), AgvnRemoveEnvironment.lines(5, 0, 0, 3, true));
        assertEquals(Arrays.asList(R.string.agvn_nc_lib_env_games, R.string.agvn_nc_lib_env_kept, R.string.agvn_nc_lib_env_not_kept,
                R.string.agvn_nc_lib_env_files_stay, R.string.agvn_nc_lib_env_move), AgvnRemoveEnvironment.lines(5, 1, 0, 2, true));
    }

    @Test
    public void onlySavesInTheEnvironmentGoWithIt() throws Exception {
        put(games, "Toeha/game/saves/1-1-LT1.save");
        AgvnSaveLocations.Location own = place(new File(games, "Toeha/game/saves"), "game/game/saves");
        assertFalse("beside the game, on the phone's storage", AgvnRemoveEnvironment.within(Collections.singletonList(own), root));

        AgvnSaveLocations.Location unity = place(new File(user, "AppData/LocalLow/Studio/Kana"), "profile/AppData/LocalLow/Studio/Kana");
        assertFalse("never played", AgvnRemoveEnvironment.within(Arrays.asList(own, unity), root));
        put(user, "AppData/LocalLow/Studio/Kana/Save/slot1.dat");
        assertTrue(AgvnRemoveEnvironment.within(Arrays.asList(own, unity), root));

        put(root, ".wine/drive_c/Games/Setup/savedata/data1.ksd");
        assertTrue("a game that was installed on drive C:", AgvnRemoveEnvironment.within(Collections.singletonList(
                place(new File(root, ".wine/drive_c/Games/Setup/savedata"), "game/savedata")), root));
    }

    @Test
    public void ofAGameWhosePlaceIsNotKnownAnySaveThereMayBeIts() throws Exception {
        put(user, "Desktop/Toeha.desktop");
        put(user, "AppData/Roaming/Microsoft/Windows/Templates/a.txt");
        put(user, "AppData/Local/Temp/b.tmp");
        assertFalse("Windows' own files and the library's cards", AgvnRemoveEnvironment.within(Collections.emptyList(), root));
        put(user, "Documents/Toeha/save.dat");
        assertTrue(AgvnRemoveEnvironment.within(Collections.emptyList(), root));
    }

    @Test
    public void theScreenAsksThisWayAndNoOther() throws Exception {
        String screen = source("ui/settings/ContainersSettingsActivity.kt");
        assertTrue(screen.contains("AgvnRemoveEnvironment.ask("));
        assertFalse("said \"and its files\", and removed it", screen.contains("manager.removeContainer"));
        assertTrue("its games are removed as the library removes one: with the home-screen icon",
                source("agvn/AgvnRemoveEnvironment.java").contains("ShortcutsFragment.removeShortcut("));
    }

    @Test
    public void aGameMovedAwayFirstSaysWhenItsSavesMayHaveStayed() throws Exception {
        String move = source("agvn/AgvnChangeEnvironment.java");
        int look = move.indexOf("boolean left = leavesSaves(s);"), go = move.indexOf("Shortcut moved = move(a, s, target, told);");
        assertTrue("while its card is still there", look > 0 && look < go);
        assertTrue(move.contains("if (moved != null && left) told.add(a.getString(R.string.agvn_nc_lib_move_saves_unknown"));
        assertTrue("and what became of the saves there", move.contains("return AgvnGameMove.move(a, s, target, told);"));
    }

    private static String source(String file) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
