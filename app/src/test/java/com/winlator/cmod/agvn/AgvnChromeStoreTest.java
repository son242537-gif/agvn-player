/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.InflaterInputStream;

/**
 * localStorage of a Chromium profile, read and written ({@link AgvnChromeStore}, {@link AgvnLevelDb}). The sample is what
 * Chrome itself wrote in three starts, two tables and a log (29/12/2026); what this writes, Chrome read back then.
 */
public class AgvnChromeStoreTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static final String[][] SAMPLE = {
            {"000005.ldb", "eNq7w9vAoMzj6xriaJVRUlJgpa9vaGSuZwCEhlaGFqamZozsDKyMARzdT848vXj6g7jAHB4WVU5HZ2fX4OA4EwYGNlZjSRMdBn7GMNegYE9/P0"
                    + "ZGTmkBQwYNofiwIgYNBsb0xNzU+OI0RiZOnQxGVXMnVSOjRCBWNXY0VDV3keQRzc74nMjIzKlYwZDMkMHwXk6BIYwhk+G4XAmDAgPDDUmeu9w5"
                    + "+XnpjCycqjyMiUkK/5gZKEdJzAwyktxM+TkpjKxrXysYMgABIwgzpiTWwTgMBz4t3MDAyZzA+B8CGHqZ4HL/Amu/TmLimM8kzkAQhP9u6FYpdb"
                    + "8NAORNWLU="},
            {"000008.ldb", "eNpbwdjAoMzj6xriaJVRUlJgpa9vaGSuZwCEhlaGFqamZozcDKyMARy758x8efH0B3GBDh4WVU5HZ2fX4OA4EwYWLqCsqAkPgwZLfFg8gwYDY3"
                    + "pibmp8cRojB6txBgNjSXm+JDdDfk4KAycDHDCCMBfD10QYh+HAp4UbGDiZEhj/QwBDBVwqnPdrcy1HF6MYA2EQ/ruhW6XU/TYAIF0sfA=="},
            {"000009.log", "eNpjP9Ni18rAyMMAAcxAzCgbn1FSUmClr29oZK5nAISGVoYWpqZmDIw5icUlTIzGjIq+riGOjs7OrsHBVtjVcnIsePjkzcXTH8QZpUGKcSjjgS"
                    + "sT6OcBAMI8Je0="},
            {"CURRENT", "eNrzdfTzdHMNDtE1AAFzLgAjqQO2"},
            {"MANIFEST-000007", "eNornOlZlMXAyCiVk1qWmpOSpOdUWZJanlmc6pyfW5BYlFiSX8TOwPqaSdnXNcTRKqOkpMBKX9/QyFzPAAgNrQwtTE3NGNkZwEAlHrs8A2N+Tg"
                    + "ojK0SRyWab/WEMjEycnAzMXCzc7AwcVxnxGs5NhOEMnBBFAL+MLPQ="}};

    /** Chrome's sample as {@code dir}: of http://127.0.0.1:18556, one key deleted and one written twice. */
    static File sample(File dir) throws IOException {
        dir.mkdirs();
        for (String[] file : SAMPLE) {
            byte[] packed = Base64.getDecoder().decode(file[1]);
            Files.copy(new InflaterInputStream(new ByteArrayInputStream(packed)), new File(dir, file[0]).toPath());
        }
        return dir;
    }

    @Test
    public void whatChromeWrote() throws Exception {
        Map<String, String> values = AgvnChromeStore.open(sample(new File(tmp.getRoot(), "leveldb"))).values();
        assertEquals("[game_sf, khóa, last, long]", values.keySet().toString());
        assertEquals("two", values.get("game_sf"));
        assertEquals("half a letter stays as it is", "chữ Việt \ud800", values.get("khóa"));
        assertEquals(1500, values.get("long").length());
    }

    @Test
    public void whatIsWrittenIsAddedInALogOfItsOwn() throws Exception {
        File dir = sample(new File(tmp.getRoot(), "leveldb"));
        AgvnChromeStore store = AgvnChromeStore.open(dir);
        Map<String, String> values = store.values();
        String last = values.remove("last");
        values.put("game_sf", "ba");
        char[] large = new char[70_000]; // over three blocks of the log
        Arrays.fill(large, 'ữ');
        values.put("new", new String(large));
        values.put("none", "");
        byte[] table = Files.readAllBytes(new File(dir, "000005.ldb").toPath());
        store.put(values);
        values.put("last", last); // another game made with the same tool may have it
        assertEquals(values, AgvnChromeStore.open(dir).values());
        assertEquals(6, dir.list().length);
        assertEquals(true, new File(dir, "000010.log").isFile());
        assertArrayEquals(table, Files.readAllBytes(new File(dir, "000005.ldb").toPath()));
        store.put(values);
        assertEquals("nothing new, nothing written", 6, dir.list().length);
    }

    @Test
    public void aWebSitesPartIsNotTheGames() throws Exception {
        File dir = sample(new File(tmp.getRoot(), "leveldb"));
        AgvnLevelDb db = AgvnLevelDb.open(dir);
        Map<String, byte[]> more = new TreeMap<>();
        more.put("_https://ads.example\0\1id", new byte[5000]);
        more.put("META:file://", new byte[9000]);
        db.add(more);
        assertEquals(4, AgvnChromeStore.open(dir).values().size());
        more.clear();
        more.put("_file://\0\1a", AgvnChromeStore.bytes(new String(new char[9000]).replace('\0', 'x')));
        AgvnLevelDb.open(dir).add(more);
        assertEquals("[a]", AgvnChromeStore.open(dir).values().keySet().toString());
    }

    @Test
    public void aLogCutShortEndsBeforeTheCut() throws Exception {
        File dir = sample(new File(tmp.getRoot(), "leveldb")), log = new File(dir, "000009.log");
        byte[] all = Files.readAllBytes(log.toPath());
        Files.write(log.toPath(), Arrays.copyOf(all, all.length - 3));
        assertEquals("[game_sf, khóa, long]", AgvnChromeStore.open(dir).values().keySet().toString());
    }

    @Test
    public void damagedOrNone() throws Exception {
        assertNull(AgvnChromeStore.open(tmp.newFolder("none")));
        File dir = sample(new File(tmp.getRoot(), "leveldb")), table = new File(dir, "000005.ldb");
        byte[] all = Files.readAllBytes(table.toPath());
        all[20] ^= 1;
        Files.write(table.toPath(), all);
        try {
            AgvnChromeStore.open(dir);
            fail("read as if whole");
        } catch (IOException expected) {
            // the saves stay where they are
        }
    }

    @Test
    public void snappy() throws Exception { // its own example of a run, and one that points before the start
        assertEquals("ababababab", new String(AgvnLevelTable.unpack(new byte[]{10, 4, 'a', 'b', 7 << 2 | 2, 2, 0}), StandardCharsets.US_ASCII));
        try {
            AgvnLevelTable.unpack(new byte[]{10, 4, 'a', 'b', 7 << 2 | 2, 9, 0});
            fail();
        } catch (IOException expected) {
            // damaged
        }
    }
}
