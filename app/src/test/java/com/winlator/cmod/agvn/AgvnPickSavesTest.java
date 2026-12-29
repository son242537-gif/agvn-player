/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

/** Where the file picker of "Nhập save" opens. */
public class AgvnPickSavesTest {
    private static final File STORAGE = new File("/storage/emulated/0");

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void theFolderOfTheGameIsNamedAsThePickerKnowsIt() {
        File saves = new File(STORAGE, "AGVN-Player/Saves/ゲーム 1.0 (Việt)");
        String id = AgvnPickSaves.documentId(saves, STORAGE);
        assertEquals("primary:AGVN-Player/Saves/ゲーム 1.0 (Việt)", id);
        assertEquals("the same folder when the picker reads it", saves,
                new File(AgvnUriPath.fromDocumentId(AgvnUriPath.EXTERNAL_STORAGE, id, "/storage/emulated/0")));
    }

    @Test
    public void aFolderThePickerCannotOpenIsLeftOut() {
        assertNull(AgvnPickSaves.documentId(null, STORAGE));
        assertNull("the app's own files", AgvnPickSaves.documentId(new File("/data/data/com.agvn.player/files"), STORAGE));
        assertNull("another user of the phone", AgvnPickSaves.documentId(new File("/storage/emulated/01/AGVN-Player"), STORAGE));
        assertNull("the storage itself: the picker opens where it always did", AgvnPickSaves.documentId(STORAGE, STORAGE));
    }

    @Test
    public void aGameWithoutABackupOpensTheFolderAboveIt() throws Exception {
        File app = tmp.newFolder("AGVN-Player"), game = new File(app, "Saves/Game");
        assertEquals(app, AgvnPickSaves.nearest(game));
        assertTrue(new File(app, "Saves").mkdir());
        assertEquals(new File(app, "Saves"), AgvnPickSaves.nearest(game));
        assertTrue(game.mkdir());
        assertEquals(game, AgvnPickSaves.nearest(game));
        assertNull(AgvnPickSaves.nearest(null));
    }
}
