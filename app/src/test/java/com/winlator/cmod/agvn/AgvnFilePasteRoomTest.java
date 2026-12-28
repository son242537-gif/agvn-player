/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

/** Pasting where there is no room for it: said before anything is written, with what lacks. */
public class AgvnFilePasteRoomTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** "Hoa" in {@code dir}, on a storage of {@code total} bytes with {@code free} left. */
    private static File on(File dir, long free, long total) {
        File storage = new File(dir.getPath()) {
            @Override
            public long getUsableSpace() {
                return free;
            }

            @Override
            public long getTotalSpace() {
                return total;
            }
        };
        return new File(dir, "Hoa") {
            @Override
            public File getAbsoluteFile() {
                return this;
            }

            @Override
            public File getParentFile() {
                return storage;
            }
        };
    }

    /** The bytes the player is told to free; 0 when the copy was made. */
    private static long missing(File source, File dest) throws IOException {
        try {
            AgvnFilePaste.run(source, dest, false, new AgvnFilePaste.Listener() {
                @Override
                public void onProgress(long doneBytes, long totalBytes) {}

                @Override
                public boolean cancelled() {
                    return false;
                }
            });
            return 0;
        } catch (AgvnFilePaste.NoRoom e) {
            return e.missing;
        }
    }

    @Test
    public void aFullStorageIsNoStorageThatDoesNotTell() throws Exception {
        File games = tmp.newFolder("AGVN"), source = tmp.newFolder("Download", "Hoa");
        AgvnUnpackFixtures.write(new File(source, "Hoa.exe"), new byte[100]);
        assertEquals(60, missing(source, on(games, 40, 1000)));
        assertEquals("nothing left at all: it copied until the write failed, and said only that", 100, missing(source, on(games, 0, 1000)));
        assertEquals("nothing was written", 0, games.list().length);
        assertEquals("a storage that does not tell its room: tried", 0, missing(source, on(games, 0, 0)));
        assertEquals(100, new File(games, "Hoa/Hoa.exe").length());
    }
}
