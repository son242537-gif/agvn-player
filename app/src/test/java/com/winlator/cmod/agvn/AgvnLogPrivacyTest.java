/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** What a log package must not hold goes, and what a game is repaired from stays to the letter. */
public class AgvnLogPrivacyTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void whatIsThePlayersOwnGoes() {
        gone("signed in as <email>.", "signed in as nguyen.van-a+game@gmail.com.");
        gone("content://docs/document/<email>/x", "content://docs/document/son%40mail.example.vn/x");
        gone("Account {name=<account>, type=com.google}", "Account {name=0912 345 678, type=com.google}");
        gone("wss://<login>@play.example.com/room", "wss://son:mat-khau@play.example.com/room");
        gone("GET https://x.example/a?id=7&access_token=<token>&lang=vi", "GET https://x.example/a?id=7&access_token=eyJh.b-c_d&lang=vi");
        gone("https://x.example/a.zip?X-Amz-Signature=<token> 403", "https://x.example/a.zip?X-Amz-Signature=0af3c9 403");
        gone("http://localhost/cb#code=<token>&state=1", "http://localhost/cb#code=4/0AX4XfWh2ab-Q&state=1");
        gone("wlan0 <mac> up, dongle <mac>", "wlan0 a4:5e:60:c2:01:9f up, dongle A4-5E-60-C2-01-9F");
    }

    @Test
    public void addressesOfANetworkGo() {
        gone("err:winsock:connect <ip>:8080 refused", "err:winsock:connect 113.161.72.5:8080 refused");
        gone("Local address <ip>, gateway: <ip>", "Local address 10.0.0.12, gateway: 10.0.0.1");
        gone("found <ip>", "found 192.168.1.23");
        gone("http://<ip>/update", "http://45.12.3.9/update");
        gone("inet6 <ip>/64 and <ip>", "inet6 fe80::a65e:60ff:fec2:19f/64 and 2402:800:6310:c2f:0:0:0:1");
    }

    @Test
    public void whoseHomeFolderItIsGoes() {
        gone("File \"C:\\Users\\<user>\\Desktop\\Game\\game\\script.rpy\", line 12",
                "File \"C:\\Users\\Nguyễn Văn A\\Desktop\\Game\\game\\script.rpy\", line 12");
        gone("L\"C:\\\\Users\\\\<user>\\\\Saved Games\"", "L\"C:\\\\Users\\\\John Smith\\\\Saved Games\"");
        gone("(at D:/Users/<user>/Unity/Assets/Player.cs:41)", "(at D:/Users/dev01/Unity/Assets/Player.cs:41)");
        gone("no folder C:\\Users\\<user>", "no folder C:\\Users\\son");
        gone("/home/<user>/build/godot/core/os.cpp:77", "/home/juan/build/godot/core/os.cpp:77");
        gone("file:///Users/<user>/game/main.js", "file:///Users/mei/game/main.js");
    }

    @Test
    public void whatAGameIsRepairedFromStays() {
        for (String line : new String[]{
                "Driver 31.0.15.123, DXVK 2.3.1.0, game version 1.0.0.12, Windows 10.0.19041.1, v1.2.3.4",
                "client version 3.2.0.1 (server 3.2.0.0)",
                "listening on 127.0.0.1:20000 and 0.0.0.0:0, tcp://127.0.0.1:9222/x",
                "C:\\users\\xuser\\AppData\\LocalLow\\Studio\\Game\\Player.log",
                "/data/user/0/com.agvn.player/files/imagefs/home/xuser-2/.wine/drive_c/users/xuser/Temp",
                "Z:\\home\\xuser\\x C:/Users/Public/Documents/a.txt C:\\users\\steamuser",
                "/storage/emulated/0/Download/Game 1.0/www/img/home/title/bg.png",
                "img/pictures/button@2x.png not found, loadPlugin@http://localhost/js/rmmz_core.js:12, eval@rmmz_core.js:12",
                "android.hardware.graphics.mapper@4.0-impl-qti-display.so, memcpy@GLIBC_2.17, View@1f2e3d",
                "springAnimation ready to cancel:x@com.miui.internal.Anim$InternalListener.onCancel",
                "file:///www/index.html?v=12&key2=a&author=An&keyboard=1&code=404",
                "SyntaxError: Unexpected token = in JSON; exit code 0xC0000005 at 0033:00007ff6:1234abcd",
                "12-29 10:15:00.123  1234  5678 W libc: 26:12:29:10:15:00:01 std::vector fade::add 2026::12",
                "26-12-29-10-15-00 43510100-0000-0000-0000-000000000000",
                "Tiếng Việt, 日本語, \u0000 và hết"}) assertEquals(line, bytes(line));
    }

    /** The files of Windows games may be UTF-16; one shortened in its middle has text of the app's own there. */
    @Test
    public void readsUtf16FromAnyByteOn() throws IOException {
        ByteArrayOutputStream in = new ByteArrayOutputStream(), want = new ByteArrayOutputStream();
        String kept = "\uFEFFログ start\r\n", cut = "\n[bớt]\n"; // an odd number of bytes in UTF-8
        assertEquals(1, cut.getBytes(StandardCharsets.UTF_8).length % 2);
        String mail = "mail an@example.com 語\r\n", clean = "mail <email> 語\r\n";
        for (Object[] o : new Object[][]{{in, mail}, {want, clean}}) {
            ByteArrayOutputStream out = (ByteArrayOutputStream) o[0];
            out.write(kept.getBytes(StandardCharsets.UTF_16LE));
            for (int i = 0; i < 9000; i++) out.write(((String) o[1]).getBytes(StandardCharsets.UTF_16LE)); // over one block
            out.write(cut.getBytes(StandardCharsets.UTF_8));
            out.write(((String) o[1]).getBytes(StandardCharsets.UTF_16LE));
        }
        assertArrayEquals(want.toByteArray(), copy(in.toByteArray()));
    }

    @Test
    public void bytesOfAnyOtherKindComeOutAsTheyWent() throws IOException {
        byte[] all = new byte[700_000];
        for (int i = 0; i < all.length; i++) all[i] = (byte) (i * 7 + i / 251);
        assertArrayEquals(all, copy(all));
        assertEquals(0, copy(new byte[0]).length);
    }

    /** A page of data in one line, as a web game's console has: the time grows with the length, not its square. */
    @Test(timeout = 20_000)
    public void aVeryLongLineIsNoTrap() throws IOException {
        StringBuilder sb = new StringBuilder("@ ? = : ://");
        while (sb.length() < 3_000_000) sb.append("iVBORw0KGgoAAAANSUhEUg1a2b3c4d");
        byte[] line = sb.toString().getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(line, copy(line));
    }

    /** Both packages: "Gửi nhật ký" of a game, and the export of the settings and of the crash prompt. */
    @Test
    public void bothPackagesAreFiltered() throws IOException {
        File session = new File(tmp.newFolder("Game"), "20261229-101500");
        assertTrue(session.mkdirs());
        Files.write(new File(session, "Player.log").toPath(), "hi an@example.com\n".getBytes(StandardCharsets.UTF_8));
        File live = tmp.newFolder("live"), zip = new File(tmp.getRoot(), "a.zip"), other = new File(tmp.getRoot(), "b.zip");
        Files.write(new File(live, "logcat.txt").toPath(), "to 192.168.1.5".getBytes(StandardCharsets.UTF_8));
        assertEquals(2, AgvnLogShare.zip(new File[]{session}, live, zip));
        assertEquals("hi <email>\n", entry(zip, "20261229-101500/Player.log"));
        assertEquals("to <ip>", entry(zip, "logcat.txt"));
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(other))) {
            DiagnosticsExporter.put(out, "logcat.txt", "to 192.168.1.5".getBytes(StandardCharsets.UTF_8));
        }
        assertEquals("to <ip>", entry(other, "logcat.txt"));
    }

    private static String entry(File zip, String name) throws IOException {
        try (ZipFile z = new ZipFile(zip)) {
            return new String(z.getInputStream(z.getEntry(name)).readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void gone(String want, String line) {
        assertFalse(want.equals(line));
        assertEquals(want, bytes(line));
    }

    private static String bytes(String line) {
        try {
            return new String(copy(line.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static byte[] copy(byte[] data) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        AgvnLogPrivacy.copy(new ByteArrayInputStream(data), out);
        return out.toByteArray();
    }
}
