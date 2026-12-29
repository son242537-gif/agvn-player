/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

/** How "Chạy nhẹ" answers the page ({@link AgvnHtmlResponse}): parts of a file, charsets, its limit on connections. */
public class AgvnHtmlFilesTest {
    private static final String TAG = "<script src=\"" + AgvnHtmlFiles.COMPAT_PATH + "\"></script>";

    @Test
    public void aPageThatIsNotUtf8KeepsItsOwnCharset() {
        Charset sjis = Charset.forName("Shift_JIS");
        byte[] utf8Page = "<html><head><meta charset=\"UTF-8\"><title>ゲーム</title></head></html>".getBytes(StandardCharsets.UTF_8);
        byte[] sjisPage = "<html><head><meta charset=\"Shift_JIS\"><title>ゲーム</title></head></html>".getBytes(sjis);
        byte[] oldPage = "<head><meta http-equiv=\"Content-Type\" content=\"text/html; charset=gbk\">中</head>".getBytes(Charset.forName("GBK"));
        assertTrue(AgvnHtmlResponse.utf8(utf8Page));
        assertFalse(AgvnHtmlResponse.utf8(sjisPage));
        assertTrue("plain ASCII", AgvnHtmlResponse.utf8("var a = 1;".getBytes(StandardCharsets.US_ASCII)));
        assertEquals("as every text file was served", "UTF-8", AgvnHtmlResponse.charset("text/html", utf8Page));
        assertNull("the page's own <meta> decides", AgvnHtmlResponse.charset("text/html", sjisPage));
        assertNull(AgvnHtmlResponse.charset("text/html", oldPage));
        // a page that names no charset, or names UTF-8 with a stray byte in it, is read as before: the browser would guess
        assertEquals("UTF-8", AgvnHtmlResponse.charset("text/html", "<html><title>ゲーム</title></html>".getBytes(sjis)));
        assertEquals("UTF-8", AgvnHtmlResponse.charset("text/html", "<meta charset=\"utf-8\"><title>ゲーム</title>".getBytes(sjis)));
        // a script or style sheet that is not UTF-8 names none: it is read as its page is written
        assertNull(AgvnHtmlResponse.charset("application/javascript", "var s = 'ゲーム';".getBytes(sjis)));
        assertNull(AgvnHtmlResponse.charset("text/css", "/* 日本語 */".getBytes(sjis)));
        assertEquals("UTF-8", AgvnHtmlResponse.charset("application/javascript", "var s = 'ゲーム';".getBytes(StandardCharsets.UTF_8)));
        assertTrue(AgvnHtmlResponse.checked("text/html", 10) && AgvnHtmlResponse.checked("application/javascript", 10)
                && AgvnHtmlResponse.checked("text/css", 10));
        assertFalse("XMLHttpRequest reads JSON as UTF-8 whatever is named", AgvnHtmlResponse.checked("application/json", 10));
        assertFalse(AgvnHtmlResponse.checked("image/png", 10));
        assertFalse("too large to read whole: served as before", AgvnHtmlResponse.checked("application/javascript", AgvnHtmlResponse.MAX_CHECKED + 1));

        // html-compat.js's tag goes in and every other byte stays
        byte[] served = AgvnHtmlResponse.withCompat(sjisPage, null);
        assertEquals("<html><head>" + TAG + "<meta charset=\"Shift_JIS\"><title>ゲーム</title></head></html>", new String(served, sjis));
        assertEquals("a UTF-8 page as before", AgvnHtmlFiles.inject(new String(utf8Page, StandardCharsets.UTF_8)),
                new String(AgvnHtmlResponse.withCompat(utf8Page, "UTF-8"), StandardCharsets.UTF_8));
    }

    @Test
    public void aPageSavedAsUtf16StaysReadable() {
        // Notepad's "Unicode": the browser knows it by its first two bytes, whatever charset is named
        String page = "\uFEFF<title>Trò chơi</title><p>ゲーム", served = "\uFEFF" + TAG + "<title>Trò chơi</title><p>ゲーム";
        for (Charset utf16 : new Charset[]{StandardCharsets.UTF_16LE, StandardCharsets.UTF_16BE}) {
            byte[] bytes = page.getBytes(utf16);
            assertEquals(utf16.name(), served,
                    new String(AgvnHtmlResponse.withCompat(bytes, AgvnHtmlResponse.charset("text/html", bytes)), utf16));
        }
        byte[] marked = AgvnHtmlResponse.withCompat(page.getBytes(StandardCharsets.UTF_8), "UTF-8");
        assertEquals("UTF-8's own mark stays first too", served, new String(marked, StandardCharsets.UTF_8));
    }

    @Test
    public void aPageTooLargeToBeReadWholeKeepsEveryByte() throws Exception {
        // the opening page of an Electron game with its pictures inside it, over 16 MB, ended at the 16th (12/2026)
        StringBuilder story = new StringBuilder("<!doctype html><html><head><meta charset=\"utf-8\"></head><body>");
        while (story.length() < AgvnHtmlResponse.START) story.append("ゲーム");
        int split = 0;
        for (String shift : new String[]{"", " ", "  "}) { // the first part ends between two letters, or inside one
            byte[] page = (shift + story + "<script>start()</script></body></html>").getBytes(StandardCharsets.UTF_8);
            byte[] start = Arrays.copyOf(page, AgvnHtmlResponse.START);
            if (!AgvnHtmlResponse.utf8(start)) split++;
            InputStream rest = new ByteArrayInputStream(page, start.length, page.length - start.length);
            InputStream served = AgvnHtmlResponse.largePage(start, rest);
            assertEquals("WebView takes this for its length", page.length + TAG.length(), served.available());
            assertArrayEquals("as one read whole", AgvnHtmlResponse.withCompat(page, "UTF-8"), all(served));
        }
        assertEquals(2, split);
        assertEquals("UTF-8", AgvnHtmlResponse.named("<html><head><title>".getBytes(StandardCharsets.US_ASCII)));
        assertEquals("UTF-8", AgvnHtmlResponse.named("<meta charset='UTF-8'>".getBytes(StandardCharsets.US_ASCII)));
        assertNull("no letter of it seen yet", AgvnHtmlResponse.named("<meta charset=gbk>".getBytes(StandardCharsets.US_ASCII)));
    }

    /** A game that is one page of a folder, its pictures in it (a Twine story), was read whole however large, as text too. */
    @Test
    public void aFolderGamesLargePageIsNotReadIntoMemory() throws Exception {
        java.io.File page = java.io.File.createTempFile("agvn-story", ".html");
        try (java.io.RandomAccessFile file = new java.io.RandomAccessFile(page, "rw")) {
            file.setLength(1L << 30); // more than the memory of these tests; the disk is not written
            org.junit.Assert.assertNotNull(AgvnHtmlFiles.serve(page.getParentFile(), page.getName(), "/" + page.getName(), "compat();", null, null));
        } finally { // nothing reads the answer to its end here, so the file is closed with it, by the garbage collector
            for (int i = 0; i < 100 && !page.delete(); i++) {
                System.gc();
                Thread.sleep(50);
            }
        }
    }

    @Test
    public void thePageConnectsOnlyWhereTheAppIsAsked() {
        // WebView shows the app http(s) requests (shouldInterceptRequest) and not WebSockets: ws: and wss: are not in the
        // list, nor is 'self', which would allow one to the page's own host, and nothing but connections is limited (no
        // default-src, script-src, img-src, media-src)
        String csp = AgvnHtmlResponse.HEADERS.get("Content-Security-Policy");
        assertEquals("connect-src data: blob: http: https:", csp);
        assertFalse(csp.contains("ws:") || csp.contains("wss:") || csp.contains("*"));
        assertEquals(1, csp.split(";").length);
        assertEquals("*", AgvnHtmlResponse.HEADERS.get("Access-Control-Allow-Origin"));
    }

    private static byte[] all(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[7];
        for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        return out.toByteArray();
    }

    /** A "%" in a file's own name (OMORI's "RUN%(8).png") no longer leaves the whole path undecoded. */
    @org.junit.Test
    public void aPercentThatIsNoEscapeStaysWhileTheRestIsDecoded() {
        org.junit.Assert.assertEquals("/img/a b.png", AgvnHtmlFiles.decode("/img/a%20b.png"));
        org.junit.Assert.assertEquals("/img/a+b.png", AgvnHtmlFiles.decode("/img/a+b.png"));
        org.junit.Assert.assertEquals("/img/RUN%(8).png", AgvnHtmlFiles.decode("/img/RUN%(8).png"));
        org.junit.Assert.assertEquals("/hình ảnh/RUN%(8) a.png",
                AgvnHtmlFiles.decode("/h%C3%ACnh%20%E1%BA%A3nh/RUN%(8)%20a.png"));
        org.junit.Assert.assertEquals("/a/100%.png", AgvnHtmlFiles.decode("/a/100%.png"));
        org.junit.Assert.assertEquals("/a/50%2.png", AgvnHtmlFiles.decode("/a/50%2.png"));
        org.junit.Assert.assertEquals("/a/%zz", AgvnHtmlFiles.decode("/a/%zz"));
        org.junit.Assert.assertEquals("", AgvnHtmlFiles.decode(""));
        org.junit.Assert.assertEquals("/絵/立ち絵.png", AgvnHtmlFiles.decode("/%E7%B5%B5/%E7%AB%8B%E3%81%A1%E7%B5%B5.png"));
    }
}
