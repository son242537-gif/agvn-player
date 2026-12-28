/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.winlator.cmod.core.EnvVars;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * The port where Wine asks Android to open a web page, to keep what a game copied, or for what the phone copied. It is
 * open only while one of the two switches in the settings asks for it ("Mở trình duyệt Android từ Wine", "Chia sẻ bộ
 * nhớ tạm Android với Wine"), and answers only what those allow: Wine reads the same variables before it asks. It
 * listens on the phone itself ({@link AgvnLoopback}).
 * <p>
 * A connection carries one request, its numbers big-endian: 1, a length and a page's address in UTF-8 (winebrowser.exe);
 * 2, a clipboard format, a length and the text the game copied; or 3, answered with format, length and text (user32). A
 * request that is unknown, cut short, too long or not allowed is dropped, and the next one is served. What was copied and
 * which page was opened never go to a log.
 */
public final class AgvnWinePort {
    /** Android's side of a request. */
    public interface Phone {
        void openPage(String url);

        /** The text the phone copied last; null when there is none. */
        CharSequence copied();

        void copy(String text);
    }

    public static final int PORT = 20000;
    private static final int OPEN_PAGE = 1, COPY = 2, PASTE = 3;
    /** CF_UNICODETEXT: the one clipboard format Wine and the phone share. */
    private static final int UNICODE_TEXT = 13;
    static final int MAX_ADDRESS = 8 * 1024;
    /** In bytes; Android refuses more than about a megabyte in one call, the clipboard's too. */
    static final int MAX_COPY = 512 * 1024;
    /** Wine sends a request in one go: a connection that stays silent this long is not Wine's. */
    static final int SILENT_MS = 3000;

    private final Phone phone;
    private final boolean pages, copies, pastes;

    /** {@code env}: what the game starts with, the two switches in it (GuestProgramLauncherComponent). */
    public AgvnWinePort(EnvVars env, Phone phone) {
        this.phone = phone;
        pages = on(env, "WINE_OPEN_WITH_ANDROID_BROWSER");
        copies = on(env, "WINE_TO_ANDROID_CLIPBOARD");
        pastes = on(env, "WINE_FROM_ANDROID_CLIPBOARD");
    }

    /** As Wine reads a switch: on when atoi() of its value is not 0. */
    private static boolean on(EnvVars env, String name) {
        return env.get(name).trim().matches("[-+]?0*[1-9].*");
    }

    /** False when Wine will ask nothing: the port stays shut. */
    public boolean wanted() {
        return pages || copies || pastes;
    }

    /** Answers one connection after the other until {@code server} is closed, as the game ends. */
    public void serve(ServerSocket server) {
        while (true) {
            Socket accepted;
            try {
                accepted = server.accept();
            } catch (IOException e) {
                return;
            }
            try (Socket socket = accepted) {
                socket.setSoTimeout(SILENT_MS);
                answer(new DataInputStream(socket.getInputStream()), socket.getOutputStream());
            } catch (IOException | RuntimeException e) { // also what Android throws: no browser, a text it refuses
                Log.w("AGVN", "a request of Wine's was dropped: " + e.getClass().getSimpleName());
            }
        }
    }

    private void answer(DataInputStream in, OutputStream out) throws IOException {
        int request = in.readInt();
        if (request == OPEN_PAGE && pages) {
            String url = page(read(in, MAX_ADDRESS));
            if (url != null) phone.openPage(url);
            else Log.w("AGVN", "Wine asked for an address that is no web page: not opened");
        } else if (request == COPY && copies) {
            int format = in.readInt();
            byte[] text = read(in, MAX_COPY);
            if (format == UNICODE_TEXT) phone.copy(new String(text, StandardCharsets.UTF_16LE).replace("\0", ""));
        } else if (request == PASTE && pastes) {
            CharSequence text = null;
            try {
                text = phone.copied();
            } catch (RuntimeException e) {
                Log.w("AGVN", "the phone's clipboard could not be read", e);
            }
            out.write(paste(text)); // always: without an answer Wine takes what its memory held for the length
        } else {
            Log.w("AGVN", "Wine's port got request " + request + ", not one its switches allow");
        }
    }

    /** The next part of a request, its length first; one longer than {@code max} is not read. */
    private static byte[] read(DataInputStream in, int max) throws IOException {
        int length = in.readInt();
        if (length < 0 || length > max) throw new IOException("a length of " + length);
        byte[] data = new byte[length];
        in.readFully(data);
        return data;
    }

    /** The web page {@code utf8} names, its scheme in small letters as Android looks for a browser; null for no page. */
    static String page(byte[] utf8) {
        String url = new String(utf8, StandardCharsets.UTF_8).trim();
        String small = url.toLowerCase(Locale.ROOT);
        int host = small.startsWith("http://") ? 7 : small.startsWith("https://") ? 8 : 0;
        if (host == 0 || url.length() == host) return null;
        for (int i = host; i < url.length(); i++) if (Character.isISOControl(url.charAt(i))) return null;
        return small.substring(0, host) + url.substring(host);
    }

    /** The answer to a paste, in one piece: Wine takes the text with a single read. */
    static byte[] paste(CharSequence text) {
        byte[] data = ((text != null ? text.toString() : "") + "\0").getBytes(StandardCharsets.UTF_16LE);
        return ByteBuffer.allocate(8 + data.length).putInt(UNICODE_TEXT).putInt(data.length).put(data).array();
    }
}
