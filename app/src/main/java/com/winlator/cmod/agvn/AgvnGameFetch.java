/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The network half of "Tải game từ đường dẫn" ({@link AgvnGameLink}): asks the host about a file, downloads it into
 * a part file, and checks what arrived. A download that is cut off goes on from where it was, by itself for a few
 * tries and again whenever the player asks; games are several GB and phones lose their network. Sends the host
 * nothing but the request: no account, nothing about the phone. Pure Java.
 */
final class AgvnGameFetch {
    interface Progress {
        void at(long have, long size);
    }

    /** The host answered, and the answer is no: {@link #reason} is its word for why ("not_found", a captcha…). */
    static final class Refused extends IOException {
        final int status;
        final String reason;

        Refused(int status, String reason) {
            super("refused: " + status + " " + reason);
            this.status = status;
            this.reason = reason;
        }
    }

    /** The player stopped it. */
    static final class Stopped extends IOException {
        Stopped() {
            super("stopped");
        }
    }

    /** The file on the host is not the one the download began with. */
    static final String CHANGED = "changed";
    static final int TIMEOUT_MS = 30_000;
    /** Tries in a row that bring nothing before the download gives up; the wait before each grows by this. */
    static final int TRIES = 5;
    static long waitMs = 3_000;

    private AgvnGameFetch() {}

    /** What the host says about the file at {@code api}. */
    static AgvnGameLink.Info info(String api) throws IOException {
        HttpURLConnection c = open(api + "/info");
        try {
            int status = c.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) throw new Refused(status, AgvnGameLink.refusal(body(c)));
            return AgvnGameLink.info(body(c));
        } finally {
            c.disconnect();
        }
    }

    /** Downloads the file into {@code part}, going on from what is there. Returns when all of it is there. */
    static void download(String api, AgvnGameLink.Info info, File part, Progress progress, AtomicBoolean cancel)
            throws IOException {
        int failed = 0;
        while (true) {
            long before = part.length();
            try {
                if (attempt(api, info, part, progress, cancel)) return;
            } catch (Refused | Stopped e) {
                throw e;
            } catch (IOException e) {
                failed = part.length() > before ? 1 : failed + 1; // one that brought something starts the count again
                if (failed >= TRIES) throw e;
            }
            for (long waited = 0; waited < waitMs * failed; waited += 100) {
                if (cancel.get()) throw new Stopped();
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    throw new Stopped();
                }
            }
        }
    }

    /** One request: true when the part file is whole after it. Throws when the connection ends early. */
    private static boolean attempt(String api, AgvnGameLink.Info info, File part, Progress progress,
            AtomicBoolean cancel) throws IOException {
        if (part.length() > info.size && !part.delete()) throw new IOException("part file cannot be replaced");
        long have = part.length();
        if (have == info.size) return true;
        HttpURLConnection c = open(api);
        try {
            if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
            int status = c.getResponseCode();
            if (status == 416) { // the part no longer fits the file: from the start
                part.delete();
                throw new IOException("range refused");
            }
            if (status != HttpURLConnection.HTTP_OK && status != HttpURLConnection.HTTP_PARTIAL)
                throw new Refused(status, AgvnGameLink.refusal(body(c)));
            boolean append = status == HttpURLConnection.HTTP_PARTIAL
                    && startsAt(c.getHeaderField("Content-Range"), have);
            if (!append) have = 0;
            try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(part, append)) {
                byte[] buf = new byte[256 * 1024];
                for (int n; (n = in.read(buf)) != -1; ) {
                    if (cancel.get()) throw new Stopped();
                    if (have + n > info.size) throw new Refused(status, CHANGED);
                    out.write(buf, 0, n);
                    have += n;
                    progress.at(have, info.size);
                }
            }
            if (have < info.size) throw new IOException("cut off at " + have + " of " + info.size);
            return true;
        } finally {
            c.disconnect();
        }
    }

    /** "bytes 1000-4999/5000" begins at {@code have}: the host sent what was asked for. */
    static boolean startsAt(String contentRange, long have) {
        return contentRange != null && contentRange.trim().toLowerCase(java.util.Locale.ROOT)
                .startsWith("bytes " + have + "-");
    }

    /** The downloaded file is the host's: its size, and its SHA-256 where the host gave one. */
    static boolean verify(File file, AgvnGameLink.Info info, Progress progress, AtomicBoolean cancel)
            throws IOException {
        if (file.length() != info.size) return false;
        if (info.sha256.isEmpty()) return true;
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
        long done = 0;
        try (InputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[1 << 20];
            for (int n; (n = in.read(buf)) != -1; ) {
                if (cancel.get()) throw new Stopped();
                digest.update(buf, 0, n);
                progress.at(done += n, info.size);
            }
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : digest.digest()) hex.append(String.format("%02x", b));
        return hex.toString().equals(info.sha256);
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(TIMEOUT_MS);
        c.setInstanceFollowRedirects(true);
        c.setUseCaches(false);
        // Android's own agent names the phone's model and build: nothing about the device goes out
        c.setRequestProperty("User-Agent", "AGVN-Player");
        c.setRequestProperty("Accept-Encoding", "identity"); // the bytes counted are the file's
        return c;
    }

    /** The answer's text (an error's too), 64 KB at most. */
    private static String body(HttpURLConnection c) {
        try (InputStream in = c.getResponseCode() >= 400 ? c.getErrorStream() : c.getInputStream()) {
            if (in == null) return "";
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; out.size() < 65536 && (n = in.read(buf)) != -1; ) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }
}
