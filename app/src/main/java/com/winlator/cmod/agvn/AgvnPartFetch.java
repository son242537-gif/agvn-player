/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Downloads one file of known size and SHA-256 into a part file, for {@link AgvnParts}. A download that is cut off
 * goes on from where it was, by itself for a few tries and again whenever the player asks: the files are tens of MB
 * and phones lose their network. Sends nothing but the request: no account, nothing about the phone. Pure Java.
 */
final class AgvnPartFetch {
    interface Progress {
        void at(long have, long size);
    }

    /** The host answered, and the answer is no (its HTTP status), or it sent more than the file holds (0). */
    static final class Refused extends IOException {
        final int status;

        Refused(int status) {
            super("refused: " + status);
            this.status = status;
        }
    }

    /** The player stopped it. */
    static final class Stopped extends IOException {
        Stopped() {
            super("stopped");
        }
    }

    /** The host no longer has the bytes after the part the phone holds: the part goes, and the download starts over. */
    static final class StartOver extends IOException {
        StartOver() {
            super("range refused");
        }
    }

    static final int TIMEOUT_MS = 30_000;
    /** Tries in a row that bring nothing before the download gives up; the wait before each grows by this. */
    static final int TRIES = 5;
    static long waitMs = 3_000;

    private AgvnPartFetch() {}

    /** Downloads {@code url} into {@code part}, going on from what is there. Returns when all of it is there. */
    static void download(String url, long size, File part, Progress progress, AtomicBoolean cancel)
            throws IOException {
        int failed = 0, startedOver = 0;
        while (true) {
            long before = part.length();
            try {
                attempt(url, size, part, progress, cancel);
                return;
            } catch (Refused e) {
                // not the file the app knows: its bytes are of no use to a later try
                if (e.status == 0 && part.exists() && !part.delete()) part.deleteOnExit();
                throw e;
            } catch (Stopped e) {
                throw e;
            } catch (StartOver e) {
                // once, for a part that is stale; again, and the host's file is not the one the app knows: without
                // this a shorter file there was downloaded over and over (it grows, is refused, grows again)
                if (++startedOver > 1) throw new Refused(0);
                failed = 1;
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

    /** One request; returns when the part file is whole, throws when the connection ends early. */
    private static void attempt(String url, long size, File part, Progress progress, AtomicBoolean cancel)
            throws IOException {
        if (part.length() > size && !part.delete()) throw new IOException("part file cannot be replaced");
        long have = part.length();
        if (have == size) return;
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(TIMEOUT_MS);
            c.setReadTimeout(TIMEOUT_MS);
            c.setInstanceFollowRedirects(true); // GitHub sends release files from another https host
            c.setUseCaches(false);
            // Android's own agent names the phone's model and build: nothing about the device goes out
            c.setRequestProperty("User-Agent", "AGVN-Player");
            c.setRequestProperty("Accept-Encoding", "identity"); // the bytes counted are the file's
            if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
            int status = c.getResponseCode();
            if (status == 416) { // the part no longer fits the file: from the start
                part.delete();
                throw new StartOver();
            }
            if (status != HttpURLConnection.HTTP_OK && status != HttpURLConnection.HTTP_PARTIAL) {
                throw new Refused(status);
            }
            boolean append = status == HttpURLConnection.HTTP_PARTIAL
                    && startsAt(c.getHeaderField("Content-Range"), have);
            // the host says how large its file is: another size is another file, known before a byte is fetched
            long whole = append ? total(c.getHeaderField("Content-Range"))
                    : status == HttpURLConnection.HTTP_OK ? c.getContentLengthLong() : -1;
            if (whole >= 0 && whole != size) throw new Refused(0);
            if (!append) have = 0;
            try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(part, append)) {
                byte[] buf = new byte[256 * 1024];
                for (int n; (n = in.read(buf)) != -1; ) {
                    if (cancel.get()) throw new Stopped();
                    if (have + n > size) throw new Refused(0);
                    out.write(buf, 0, n);
                    have += n;
                    progress.at(have, size);
                }
            }
            if (have < size) throw new IOException("cut off at " + have + " of " + size);
        } finally {
            c.disconnect();
        }
    }

    /** The whole file's size in "bytes 1000-4999/5000"; -1 when the host does not say ("bytes 1000-4999/*"). */
    static long total(String contentRange) {
        int slash = contentRange == null ? -1 : contentRange.lastIndexOf('/');
        try {
            return slash < 0 ? -1 : Long.parseLong(contentRange.substring(slash + 1).trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** "bytes 1000-4999/5000" begins at {@code have}: the host sent what was asked for. */
    static boolean startsAt(String contentRange, long have) {
        return contentRange != null && contentRange.trim().toLowerCase(Locale.ROOT).startsWith("bytes " + have + "-");
    }

    /** {@code file} has the size and the SHA-256 (lower-case hex) it should. */
    static boolean verify(File file, long size, String sha256, AtomicBoolean cancel) throws IOException {
        if (file.length() != size) return false;
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
        try (InputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[1 << 20];
            for (int n; (n = in.read(buf)) != -1; ) {
                if (cancel.get()) throw new Stopped();
                digest.update(buf, 0, n);
            }
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : digest.digest()) hex.append(String.format("%02x", b));
        return hex.toString().equals(sha256);
    }
}
