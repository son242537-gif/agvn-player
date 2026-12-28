/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

public class AgvnSaveCopyTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File from, to;

    @Before
    public void twoFolders() throws Exception {
        from = tmp.newFolder("old");
        to = tmp.newFolder("new");
    }

    private static File write(File f, String text, long time) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        assertTrue(f.setLastModified(time));
        return f;
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private static InputStream text(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    private AgvnSaveLocations.Location old() {
        return new AgvnSaveLocations.Location(from, "game/save", null);
    }

    /** The copy fails, {@code save} is what it was, and there is nothing else in the new folder. */
    private void leavesTheSave(AgvnSaveCopy copy, String save) throws Exception {
        try (AgvnSaveCopy c = copy) {
            c.addAll(old(), to);
            c.finish(false);
            fail("the copy is not whole");
        } catch (IOException expected) {
            // said, not swallowed
        }
        assertArrayEquals(new String[]{"file1.rpgsave"}, to.list());
        assertEquals(save, read(new File(to, "file1.rpgsave")));
    }

    @Test
    public void copiesKeepTheirTimeSoTheNewestSaveStaysTheNewest() throws Exception {
        write(new File(from, "file1.rpgsave"), "last played", 1_700_000_900_000L);
        write(new File(from, "file2.rpgsave"), "older", 1_700_000_100_000L);
        write(new File(from, "deep/er/config.rpgsave"), "c", 1_600_000_000_000L);
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            copy.addAll(old(), to);
            assertEquals(3, copy.finish(false));
        }
        assertEquals("last played", read(new File(to, "file1.rpgsave")));
        assertEquals(1_700_000_900_000L, new File(to, "file1.rpgsave").lastModified());
        assertEquals(1_700_000_100_000L, new File(to, "file2.rpgsave").lastModified());
        assertEquals(1_600_000_000_000L, new File(to, "deep/er/config.rpgsave").lastModified());
        assertEquals(3, AgvnSaveCopy.files(new AgvnSaveLocations.Location(to, "game/save", null)).size());
    }

    @Test
    public void aFullPhoneIsSaidAndLeavesTheSavesAsTheyWere() throws Exception {
        write(new File(from, "file1.rpgsave"), "new one", 1_000_000L);
        write(new File(from, "file2.rpgsave"), "the one there is no room for", 2_000_000L);
        write(new File(to, "file1.rpgsave"), "mine", 3_000_000L);
        leavesTheSave(new AgvnSaveCopy() {
            @Override FileOutputStream open(File part) throws IOException {
                return new FileOutputStream(part) {
                    @Override public void write(byte[] b, int off, int len) throws IOException {
                        super.write(b, off, Math.min(len, 10));
                        if (len > 10) throw new IOException("write failed: ENOSPC (No space left on device)");
                    }
                };
            }
        }, "mine");
        leavesTheSave(new AgvnSaveCopy() { // cut short without a word
            @Override FileOutputStream open(File part) throws IOException {
                return new FileOutputStream(part) {
                    @Override public void write(byte[] b, int off, int len) throws IOException {
                        super.write(b, off, Math.min(len, 10));
                    }
                };
            }
        }, "mine");
    }

    @Test
    public void aLockedSaveIsSaidAndLeavesTheSavesAsTheyWere() throws Exception {
        Assume.assumeTrue("a lock stops other readers on Windows only", File.separatorChar == '\\');
        write(new File(from, "file0.rpgsave"), "can be read", 1_000_000L);
        File locked = write(new File(from, "file1.rpgsave"), "in use", 2_000_000L);
        write(new File(to, "file1.rpgsave"), "mine", 3_000_000L);
        try (RandomAccessFile open = new RandomAccessFile(locked, "rw"); FileLock lock = open.getChannel().lock()) {
            leavesTheSave(new AgvnSaveCopy(), "mine");
        }
    }

    @Test
    public void aPlaceThatCannotBeWrittenIsSaid() throws Exception {
        write(new File(from, "file1.rpgsave"), "new one", 1_000_000L);
        write(new File(from, "sub/file2.rpgsave"), "2", 2_000_000L);
        write(new File(to, "file1.rpgsave"), "mine", 3_000_000L);
        File sub = write(new File(to, "sub"), "a file where the folder goes", 1);
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            copy.addAll(old(), to);
            fail("no folder to write to");
        } catch (IOException expected) {
            assertEquals("mine", read(new File(to, "file1.rpgsave")));
        }
        assertTrue(sub.delete() && new File(to, "file1.rpgsave").delete() && new File(to, "file1.rpgsave").mkdir());
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            copy.add(new File(from, "file1.rpgsave"), new File(to, "file1.rpgsave"));
            fail("a folder has the save's name");
        } catch (IOException expected) {
            assertEquals(1, to.list().length);
        }
    }

    @Test
    public void savesPutOverOthersAreTheNewestInTheirOrder() throws Exception {
        long now = System.currentTimeMillis();
        File left = write(new File(to, "file9.rpgsave"), "played after the backup", now - 60_000);
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            copy.add(text("last"), new File(to, "file2.rpgsave"), 2_000_000L);
            copy.add(text("first"), new File(to, "file1.rpgsave"), 1_000_000L);
            assertEquals(2, copy.finish(true));
        }
        long first = new File(to, "file1.rpgsave").lastModified(), last = new File(to, "file2.rpgsave").lastModified();
        assertTrue(left.lastModified() < first && first < last && last <= System.currentTimeMillis());
    }

    @Test
    public void whatACopyCutShortLeftIsNoSave() throws Exception {
        write(new File(from, "file1.rpgsave"), "a", 1_000_000L);
        write(new File(from, "file2.rpgsave" + AgvnSaveCopy.PART), "half", 1_000_000L);
        assertEquals(Collections.singletonList(new File(from, "file1.rpgsave")), AgvnSaveCopy.files(old()));
        assertTrue(AgvnSaveCopy.files(new AgvnSaveLocations.Location(new File(from, "none"), "game", null)).isEmpty());
    }

    @Test
    public void oneSaveTwiceAndTheLongestNames() throws Exception {
        char[] name = new char[82];
        Arrays.fill(name, '\u4e00'); // three bytes each: 250 with ".sav", and a file name holds 255
        File longest = new File(to, new String(name) + ".sav");
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            copy.add(text("first"), new File(to, "file1.rpgsave"), 1_000_000L);
            copy.add(text("second"), new File(to, "file1.rpgsave"), 2_000_000L);
            copy.add(text("long"), longest, 3_000_000L);
            assertEquals(2, copy.finish(false));
        }
        assertEquals("second", read(new File(to, "file1.rpgsave")));
        assertEquals("long", read(longest));
        assertEquals(2, to.list().length);
    }

    @Test
    public void aFileTakesThePlaceOfTheOldOne() throws Exception {
        File zip = write(new File(to, "auto-latest.zip"), "old", 1), part = write(new File(to, "auto-latest.zip.tmp"), "new", 1);
        AgvnSaveCopy.replace(part, zip);
        assertEquals("new", read(zip));
        assertFalse(part.exists());
        try {
            AgvnSaveCopy.replace(part, zip); // nothing to put there: the backup that is there stays
            fail("there is no new file");
        } catch (IOException expected) {
            assertEquals("new", read(zip));
        }
    }
}
