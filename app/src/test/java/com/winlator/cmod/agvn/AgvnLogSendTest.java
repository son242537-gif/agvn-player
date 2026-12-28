/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.R;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** "Gửi cho AGVN" (01/12/2026): what the player is shown of the zip, and how its headers reach the relay. */
public class AgvnLogSendTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void headersAreOneLineOfPercentEncodedUtf8() {
        // the relay decodes them (tools/agvn/nhat-ky-worker/worker.mjs, clean)
        assertEquals("Kim%20Dung%20Qu%E1%BA%A7n%20Hi%E1%BB%87p%20Truy%E1%BB%87n%205",
                AgvnLogSend.header("Kim Dung Quần Hiệp Truyện 5", 80));
        assertEquals("v%C3%A0o%20l%C3%A0%20v%C4%83ng%20Zalo%2009xx",
                AgvnLogSend.header(" vào là văng\r\nZalo 09xx ", 500));
        assertEquals("cut to the length the relay keeps", "aaaaa", AgvnLogSend.header("aaaaaaaa", 5));
        assertEquals("", AgvnLogSend.header(null, 80));
        assertEquals("0.1.116-thu118%20%28118%29", AgvnLogSend.header("0.1.116-thu118 (118)", 40));
        assertEquals("the summary keeps its lines", "GPU%3A%20Adreno%0Aend%3D1", AgvnLogSend.encoded("GPU: Adreno\nend=1"));
    }

    @Test
    public void theRelaysAnswerHoldsTheCodeOfTheLog() {
        assertEquals("K7M2QX", AgvnLogSend.code("ok K7M2QX"));
        assertEquals("K7M2QX", AgvnLogSend.code("ok K7M2QX\n"));
        assertEquals("a relay from before the codes", "", AgvnLogSend.code("ok"));
        assertEquals("a page of some network's own", "", AgvnLogSend.code("<html><body>ok LOGIN</body></html>"));
        assertEquals("", AgvnLogSend.code(""));
    }

    @Test
    public void whatIsWrongWithTheGameLeadsTheNote() {
        assertEquals("Game đứng hình, treo. Zalo 09xx", AgvnLogSend.note("Game đứng hình, treo", " Zalo 09xx "));
        assertEquals("Game đứng hình, treo", AgvnLogSend.note("Game đứng hình, treo", " "));
        assertEquals("the app's set-up: not asked", "dừng ở 60%", AgvnLogSend.note("", "dừng ở 60%"));
        assertEquals("", AgvnLogSend.note("", ""));
    }

    @Test
    public void thePlayerSeesTheFilesThatGo() throws Exception {
        File zip = tmp.newFile("AGVN-nhat-ky-Game-20261201-163005.zip");
        List<String> files = new ArrayList<>();
        for (int i = 1; i <= 11; i++) files.add("20261201-1630" + String.format("%02d", i) + "/su-kien.txt");
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip))) {
            for (String name : files) {
                out.putNextEntry(new ZipEntry(name));
                out.write("x".getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        List<String> names = AgvnLogSend.names(zip);
        assertEquals(files, names);
        String shown = AgvnLogSend.listing(names, "… và %1$d tệp khác");
        assertTrue(shown, shown.startsWith("20261201-163001/su-kien.txt\n20261201-163002/su-kien.txt\n"));
        assertTrue(shown, shown.endsWith("20261201-163008/su-kien.txt\n… và 3 tệp khác"));
        assertEquals("app/logcat.txt\napp/thiet-bi.txt",
                AgvnLogSend.listing(Arrays.asList("app/logcat.txt", "app/thiet-bi.txt"), "… và %1$d tệp khác"));
        assertEquals("not a zip: nothing listed", 0, AgvnLogSend.names(tmp.newFile("broken.zip")).size());
        assertTrue("under Discord's 10 MB for a file", AgvnLogSend.MAX_BYTES < 10L << 20);
        assertTrue(AgvnLogSend.ENDPOINT.startsWith("https://") && AgvnLogSend.ENDPOINT.endsWith(".agvn.io/"));
    }

    @Test
    public void aSendThatFailedSaysWhy() {
        assertEquals("no network, or the relay is not there", R.string.agvn_logs_to_agvn_no_network,
                AgvnLogSend.reason(AgvnLogSend.NO_ANSWER));
        assertEquals(R.string.agvn_logs_to_agvn_big, AgvnLogSend.reason(413));
        assertEquals("too many logs this hour", R.string.agvn_logs_to_agvn_often, AgvnLogSend.reason(429));
        assertEquals("Discord refused, or the relay has no webhook", R.string.agvn_logs_to_agvn_refused,
                AgvnLogSend.reason(502));
        assertEquals(R.string.agvn_logs_to_agvn_refused, AgvnLogSend.reason(503));
    }
}
