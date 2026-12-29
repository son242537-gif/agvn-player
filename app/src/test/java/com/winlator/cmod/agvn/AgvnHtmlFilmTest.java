/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Collections;
import java.util.Map;

/** Parts of a film ({@link AgvnHtmlFilm}): for the test page alone. */
public class AgvnHtmlFilmTest {
    @Rule
    public final TemporaryFolder tmp = new TemporaryFolder();

    private static Map<String, String> range(String value) {
        return Collections.singletonMap("range", value);
    }

    @Test
    public void noGamesRequestIsAnsweredInParts() throws Exception {
        File root = tmp.newFolder("game");
        Files.write(new File(root, "a.mp4").toPath(), new byte[100]);
        assertNull(AgvnHtmlFilm.serve(root, "/a.mp4", null, range("bytes=10-")));
        assertNull(AgvnHtmlFilm.serve(root, "/a.mp4", "t=5", range("bytes=10-")));
        assertNull(AgvnHtmlFilm.serve(root, "/a.mp4", "agvn-part=", range("bytes=10-")));
        assertNull("no Range: whole, as every file", AgvnHtmlFilm.serve(root, "/a.mp4", "agvn-part=whole", Collections.emptyMap()));
        assertNull(AgvnHtmlFilm.serve(root, "/none.mp4", "agvn-part=whole", range("bytes=10-")));
    }

    @Test
    public void thePartAskedFor() {
        assertArrayEquals(new long[]{10, 99}, AgvnHtmlFilm.part(range("bytes=10-"), 100));
        assertArrayEquals(new long[]{10, 19}, AgvnHtmlFilm.part(range("bytes=10-19"), 100));
        assertArrayEquals("no further than the file", new long[]{0, 99}, AgvnHtmlFilm.part(range("bytes=0-500"), 100));
        assertNull("past its end", AgvnHtmlFilm.part(range("bytes=100-"), 100));
        assertNull("several parts", AgvnHtmlFilm.part(range("bytes=1-2,5-6"), 100));
        assertNull("the last ones", AgvnHtmlFilm.part(range("bytes=-5"), 100));
        assertNull(AgvnHtmlFilm.part(null, 100));
    }

    @Test
    public void theStreamEndsWithThePart() throws Exception {
        File file = tmp.newFile("b.bin");
        byte[] all = new byte[256];
        for (int i = 0; i < all.length; i++) all[i] = (byte) i;
        Files.write(file.toPath(), all);
        try (InputStream in = AgvnHtmlFilm.stream(file, 5, 9)) {
            assertEquals(5, in.available());
            assertEquals(5, in.read());
            assertEquals(1, in.skip(1));
            byte[] rest = new byte[20];
            assertEquals(3, in.read(rest, 0, 20));
            assertArrayEquals(new byte[]{7, 8, 9}, java.util.Arrays.copyOf(rest, 3));
            assertEquals(0, in.available());
            assertEquals(-1, in.read());
            assertEquals(-1, in.read(rest, 0, 20));
            assertEquals(0, in.skip(4));
        }
    }
}
