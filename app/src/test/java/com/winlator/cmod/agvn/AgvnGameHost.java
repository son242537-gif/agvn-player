/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A file host on this computer for {@link AgvnGameFetchTest}: answers as Pixeldrain does (the facts at "/info", the
 * bytes with "Range"), and can cut a download off, refuse it, or send other bytes than it promised.
 */
final class AgvnGameHost implements Closeable {
    final byte[] file;
    /** Each of the first downloads ends after this many bytes; 0: all of them are whole. */
    volatile int cutAfter, cuts;
    /** An HTTP status to answer downloads with instead of the bytes; 0: none. */
    volatile int refuse;
    volatile String refusal = "";
    /** What every request asked for: "GET /f Range=bytes=100-". */
    final List<String> asked = Collections.synchronizedList(new ArrayList<>());
    private final ServerSocket server;

    AgvnGameHost(byte[] file) throws IOException {
        this.file = file;
        server = new ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"));
        Thread t = new Thread(() -> {
            while (!server.isClosed()) {
                try (Socket s = server.accept()) {
                    answer(s);
                } catch (IOException e) {
                    // the client left, or the server closed
                }
            }
        }, "AgvnGameHost");
        t.setDaemon(true);
        t.start();
    }

    /** The file's address, as {@link AgvnGameLink#api} is for a real one. */
    String api() {
        return "http://127.0.0.1:" + server.getLocalPort() + "/f";
    }

    String sha256() throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(file)) hex.append(String.format("%02x", b));
        return hex.toString();
    }

    AgvnGameLink.Info info(String name) throws Exception {
        AgvnGameLink.Info info = new AgvnGameLink.Info();
        info.name = name;
        info.size = file.length;
        info.sha256 = sha256();
        return info;
    }

    private void answer(Socket s) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.ISO_8859_1));
        String request = in.readLine(), range = null;
        if (request == null) return;
        for (String line; (line = in.readLine()) != null && !line.isEmpty(); ) {
            if (line.toLowerCase().startsWith("range:")) range = line.substring(6).trim();
        }
        String path = request.split(" ")[1];
        asked.add("GET " + path + (range != null ? " Range=" + range : ""));
        OutputStream out = s.getOutputStream();
        if (path.endsWith("/info")) {
            String json = "{\"success\":true,\"name\":\"Game.zip\",\"size\":" + file.length + ",\"hash_sha256\":\""
                    + hash() + "\",\"availability\":\"\",\"download_speed_limit\":0}";
            send(out, refuse == 404 ? 404 : 200, refuse == 404 ? refusal : json, null);
        } else if (refuse != 0) {
            send(out, refuse, refusal, null);
        } else {
            long from = range != null ? Long.parseLong(range.replaceAll("bytes=(\\d+)-.*", "$1")) : 0;
            if (from >= file.length) {
                send(out, 416, "", null);
                return;
            }
            int length = file.length - (int) from;
            int sent = cuts > 0 && cutAfter > 0 ? Math.min(cutAfter, length) : length;
            if (cuts > 0) cuts--;
            String part = "bytes " + from + "-" + (file.length - 1) + "/" + file.length;
            String head = "HTTP/1.1 " + (range != null ? "206 Partial Content" : "200 OK")
                    + "\r\nContent-Length: " + length + (range != null ? "\r\nContent-Range: " + part : "")
                    + "\r\nConnection: close\r\n\r\n";
            out.write(head.getBytes(StandardCharsets.ISO_8859_1));
            out.write(file, (int) from, sent);
            out.flush();
        }
    }

    private String hash() {
        try {
            return sha256();
        } catch (Exception e) {
            return "";
        }
    }

    private static void send(OutputStream out, int status, String body, String extra) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        out.write(("HTTP/1.1 " + status + " X\r\nContent-Type: application/json\r\nContent-Length: " + bytes.length
                + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
        out.write(bytes);
        out.flush();
    }

    @Override
    public void close() throws IOException {
        server.close();
    }
}
