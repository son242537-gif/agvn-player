/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.EnvVars;

import org.junit.After;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Wine's requests to Android (port 20000), as winebrowser.exe and user32 of Proton 9 and 10 send them, and what else may
 * come in: any app on the phone can connect. A bad length or an address no app opens closed the whole app before.
 */
public class AgvnWinePortTest {
    private static final String PAGES = "WINE_OPEN_WITH_ANDROID_BROWSER=1",
            CLIPBOARD = "WINE_FROM_ANDROID_CLIPBOARD=1 WINE_TO_ANDROID_CLIPBOARD=1";

    /** What the phone was asked for, in order. */
    private final List<String> asked = Collections.synchronizedList(new ArrayList<>());
    private CharSequence copied;
    private RuntimeException refuses;
    private ServerSocket server;
    private Thread serving;

    private final AgvnWinePort.Phone phone = new AgvnWinePort.Phone() {
        @Override
        public void openPage(String url) {
            asked.add(url);
            if (refuses != null) throw refuses;
        }

        @Override
        public CharSequence copied() {
            if (refuses != null) throw refuses;
            return copied;
        }

        @Override
        public void copy(String text) {
            asked.add("copy " + text);
        }
    };

    private void open(String switches) throws IOException {
        AgvnWinePort port = new AgvnWinePort(new EnvVars(switches), phone);
        server = new ServerSocket(0, 0, AgvnLoopback.address());
        serving = new Thread(() -> port.serve(server));
        serving.start();
    }

    @After
    public void close() throws Exception {
        if (server == null) return;
        server.close();
        serving.join(5000);
        assertFalse("the port ends with the game", serving.isAlive());
    }

    private static byte[] request(int code, byte[] data) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        DataOutputStream ints = new DataOutputStream(out);
        ints.writeInt(code);
        if (code == 2) ints.writeInt(13);
        ints.writeInt(data.length);
        ints.write(data);
        return out.toByteArray();
    }

    private static byte[] ints(int... values) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int v : values) new DataOutputStream(out).writeInt(v);
        return out.toByteArray();
    }

    private static byte[] page(String url) throws IOException {
        return request(1, url.getBytes(StandardCharsets.UTF_8));
    }

    /** One connection of a program: sends {@code bytes}, then reads to the end. */
    private byte[] send(byte[] bytes) throws IOException {
        try (Socket socket = new Socket(AgvnLoopback.address(), server.getLocalPort())) {
            socket.setSoTimeout(10_000);
            socket.getOutputStream().write(bytes);
            socket.shutdownOutput();
            ByteArrayOutputStream got = new ByteArrayOutputStream();
            byte[] part = new byte[4096];
            for (int n; (n = socket.getInputStream().read(part)) > 0; ) got.write(part, 0, n);
            return got.toByteArray();
        } catch (java.net.SocketException dropped) { // closed with bytes of ours unread
            return new byte[0];
        }
    }

    @Test
    public void shutUntilASwitchIsOn() {
        assertFalse(new AgvnWinePort(new EnvVars(), phone).wanted());
        assertFalse(new AgvnWinePort(new EnvVars("WINEDEBUG=-all WINE_OPEN_WITH_ANDROID_BROWSER=0"), phone).wanted());
        for (String one : new String[]{PAGES, "WINE_FROM_ANDROID_CLIPBOARD=1", "WINE_TO_ANDROID_CLIPBOARD=1"})
            assertTrue(one, new AgvnWinePort(new EnvVars(one), phone).wanted());
    }

    @Test
    public void aPageAndTheClipboardAsWineAsks() throws Exception {
        open(PAGES + " " + CLIPBOARD);
        copied = "dán: đ";
        send(page("https://agvn.io/?q=trò chơi"));
        send(request(2, "chép: đ\0".getBytes(StandardCharsets.UTF_16LE)));
        byte[] answer = send(ints(3));
        assertEquals(Arrays.asList("https://agvn.io/?q=trò chơi", "copy chép: đ"), asked);
        assertArrayEquals(ints(13, 14), Arrays.copyOf(answer, 8));
        assertEquals("dán: đ\0", new String(answer, 8, answer.length - 8, StandardCharsets.UTF_16LE));
    }

    @Test
    public void aBadRequestIsDroppedAndTheNextOneServed() throws Exception {
        open(PAGES + " " + CLIPBOARD);
        send(new byte[]{0, 0}); // cut short
        send(ints(1, -1)); // these four closed the app
        send(ints(1, Integer.MAX_VALUE));
        send(ints(2, 13, -5));
        send(ints(2, 13, Integer.MAX_VALUE));
        send(ints(1, AgvnWinePort.MAX_ADDRESS + 1));
        send(ints(2, 13, AgvnWinePort.MAX_COPY + 1));
        send(ints(77, 4, 4));
        send(request(1, new byte[0]));
        assertEquals(Collections.emptyList(), asked);
        send(page("https://agvn.io/"));
        assertEquals(Collections.singletonList("https://agvn.io/"), asked);
    }

    @Test
    public void aPhoneThatRefusesDoesNotEndThePort() throws Exception {
        open(PAGES + " " + CLIPBOARD);
        refuses = new IllegalStateException("no browser");
        send(page("https://agvn.io/1"));
        assertArrayEquals("Wine always gets a text to read", AgvnWinePort.paste(""), send(ints(3)));
        refuses = null;
        assertArrayEquals("nothing copied, or a picture", AgvnWinePort.paste(null), send(ints(3)));
        send(page("https://agvn.io/2"));
        assertEquals(Arrays.asList("https://agvn.io/1", "https://agvn.io/2"), asked);
    }

    @Test
    public void onlyWhatItsSwitchAllows() throws Exception {
        copied = "mật khẩu";
        open(PAGES);
        assertEquals("the clipboard is not shared", 0, send(ints(3)).length);
        send(request(2, "x\0".getBytes(StandardCharsets.UTF_16LE)));
        close();
        open(CLIPBOARD);
        send(page("https://agvn.io/"));
        assertEquals(Collections.emptyList(), asked);
    }

    @Test
    public void aSilentConnectionLetsTheNextOneIn() throws Exception {
        open(PAGES);
        try (Socket silent = new Socket(AgvnLoopback.address(), server.getLocalPort())) {
            long start = System.nanoTime();
            send(page("https://agvn.io/"));
            assertEquals(Collections.singletonList("https://agvn.io/"), asked);
            assertTrue((System.nanoTime() - start) / 1_000_000 < AgvnWinePort.SILENT_MS + 5000);
            assertTrue(silent.isConnected());
        }
    }

    @Test
    public void onlyWebPagesAreOpened() {
        assertEquals("http://agvn.io", AgvnWinePort.page("http://agvn.io\0".getBytes(StandardCharsets.UTF_8)));
        assertEquals("https://AGVN.io/A", AgvnWinePort.page("HTTPS://AGVN.io/A".getBytes(StandardCharsets.UTF_8)));
        for (String other : new String[]{"", "https://", "file:///data/data/x", "content://sms", "intent://x#Intent;end",
                "tel:113", "mailto:a@b.c", "javascript:alert(1)", "agvn.io", "https://a\nb", "market://details?id=x"})
            assertNull(other, AgvnWinePort.page(other.getBytes(StandardCharsets.UTF_8)));
    }
}
