/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static com.winlator.cmod.agvn.AgvnRenpyPhone.read;
import static com.winlator.cmod.agvn.AgvnRenpyPhone.write;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/** Whose copies a game is offered: its own, those of its name from before, and never those of another game. */
public class AgvnSaveFolderTest {
    private static final String A = "aaaaaaaa-1111-4111-8111-111111111111", B = "bbbbbbbb-2222-4222-8222-222222222222";
    private static final long THEN = 1_700_000_000_000L;

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File saves, one, two;

    @Before
    public void aLibraryWithTwoEnvironments() throws Exception {
        saves = tmp.newFolder("Saves");
        one = tmp.newFolder("xuser-1");
        two = tmp.newFolder("xuser-2");
    }

    private static File card(File desktop, String name, String id) throws Exception {
        File card = new File(desktop, name + ".desktop");
        write(card, "[Desktop Entry]\nName=" + name + "\nType=Application\n\n[Extra Data]\nuuid=" + id + "\n");
        return card;
    }

    private AgvnSaveFolder of(String game, String id) {
        return new AgvnSaveFolder(saves, game, id, Arrays.asList(one, two));
    }

    private static File copy(File dir, String name, long time) throws Exception {
        File zip = new File(dir, name);
        write(zip, name);
        assertTrue(zip.setLastModified(time));
        return zip;
    }

    @Test
    public void aGameHasTheFolderOfItsNameWithWhatIsThereAlready() throws Exception {
        card(one, "Red Moon", A);
        File dir = new File(saves, "Red Moon"), old = copy(dir, "auto-latest.zip", THEN), older = copy(dir, "Red Moon_1600000000000.zip", THEN - 9_000);
        AgvnSaveFolder folder = of("Red Moon", A);
        assertEquals(dir, folder.dir());
        assertEquals(dir, folder.claim());
        assertEquals(Arrays.asList(old, older), of("Red Moon", A).zips());
        assertFalse("the only game of the name", of("Red Moon", A).shared(old));
        assertEquals("what the storage does not take in a name", new File(saves, "a_b_ c_"), of("a:b? c*", A).dir());
        assertEquals(new File(saves, "Game"), of("", A).dir());
    }

    /** Two environments, a game in each, one name: "Khôi phục" of one put the other's saves in. */
    @Test
    public void ofTwoGamesOfOneNameEachHasItsOwn() throws Exception {
        card(one, "Game", A);
        card(two, "Game", B);
        File before = copy(new File(saves, "Game"), "Game_1700000000000.zip", THEN);
        assertTrue(of("Game", A).shared(before) && of("Game", B).shared(before));

        File first = of("Game", A).claim(), ofA = copy(first, "Game_tu-dong_20261229-010203.zip", System.currentTimeMillis() + 60_000);
        assertEquals(new File(saves, "Game"), first);
        File second = of("Game", B).claim(), ofB = copy(second, "Game-bbbbbbbb_tu-dong_20261229-010204.zip", System.currentTimeMillis() + 90_000);
        assertEquals(new File(saves, "Game-bbbbbbbb"), second);

        assertEquals(Arrays.asList(ofA, before), of("Game", A).zips());
        assertEquals(Arrays.asList(ofB, before), of("Game", B).zips());
        for (File zip : of("Game", A).zips()) assertEquals(zip.getName(), zip.equals(before), of("Game", A).shared(zip));
        for (File zip : of("Game", B).zips()) assertEquals(zip.getName(), zip.equals(before), of("Game", B).shared(zip));
        assertEquals("it keeps its folder", second, of("Game", B).dir());
        assertEquals(first, of("Game", A).dir());
    }

    @Test
    public void aGameAddedAgainFindsTheCopiesOfItsName() throws Exception {
        File card = card(one, "Red Moon", A), dir = of("Red Moon", A).claim(), note = new File(dir, ".agvn-game");
        File copy = copy(dir, "Red Moon_save_20261229-010203.zip", THEN);
        assertTrue(note.setLastModified(THEN - 5_000));
        assertTrue(card.delete());
        card(two, "Red Moon", B);
        assertEquals(dir, of("Red Moon", B).claim());
        assertEquals(B, read(note).trim());
        assertEquals("since when it is one game's, whichever", THEN - 5_000, note.lastModified());
        assertEquals(Arrays.asList(copy), of("Red Moon", B).zips());
        assertFalse(of("Red Moon", B).shared(copy));
        card(one, "Red Moon", A); // back again, with its old id: the folder has gone to the other
        assertEquals(new File(saves, "Red Moon-aaaaaaaa"), of("Red Moon", A).dir());
    }

    @Test
    public void aCardWithoutAnIdHasTheFolderOfItsNameToo() throws Exception {
        card(one, "Red Moon", "");
        File dir = new File(saves, "Red Moon");
        assertEquals(dir, of("Red Moon", "").claim());
        assertFalse(new File(dir, ".agvn-game").exists()); // nothing to know it by yet
    }

    @Test
    public void theCopiesGoAlongWithANewName() throws Exception {
        card(one, "Red Moon", A);
        File copy = copy(of("Red Moon", A).claim(), "Red Moon_save_20261229-010203.zip", THEN);
        AgvnSaveFolder old = of("Red Moon", A);
        assertTrue(new File(one, "Red Moon.desktop").renameTo(new File(one, "Blue Moon.desktop")));
        old.rename("Blue Moon", false);
        assertFalse(copy.exists());
        List<File> now = of("Blue Moon", A).zips();
        assertEquals(1, now.size());
        assertEquals(new File(saves, "Blue Moon/Red Moon_save_20261229-010203.zip"), now.get(0));

        // two of a name: the second one takes what is its own, and the first one's folder stays as it is
        card(one, "Blue Moon", A);
        card(two, "Blue Moon", B);
        File own = copy(of("Blue Moon", B).claim(), "Blue Moon-bbbbbbbb_tu-dong_20261229-010203.zip", System.currentTimeMillis() + 60_000);
        of("Blue Moon", B).rename("Green Moon", true);
        assertFalse(own.exists());
        assertEquals(1, new File(saves, "Green Moon").listFiles((dir, name) -> name.endsWith(".zip")).length);
        assertTrue(now.get(0).isFile());
    }
}
