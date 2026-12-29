/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.R;

import org.tukaani.xz.XZInputStream;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Puts the APK of an update together from the installed one and a patch, the few MB in which they differ, so that the
 * phone does not download again what it has. The result is the published APK to the byte, its signature too, or it is
 * not used and the whole APK is downloaded. The release script makes a patch for each of the last versions
 * (tools/agvn/ban-va.py, which describes the file); a phone on an older one downloads the whole APK. Pure Java.
 */
final class AgvnUpdatePatch {
    interface Steps extends AgvnPartFetch.Progress {
        /** The patch is here and the new APK is being put together. */
        void building(long done, long size);

        /** The patch does not do, for this reason: the whole APK is downloaded instead. */
        void wholeInstead(IOException why);
    }

    private static final byte[] MAGIC = "AGVNVA1\n".getBytes(StandardCharsets.US_ASCII);
    private static final int OLD = 1, BYTES = 2;
    /** What unpacking may take of the app's memory, in KiB: the script's patches need 9 MB. */
    private static final int MEMORY = 64 * 1024;
    /** The version whose patch did not do since the app started: it is not tried again. */
    private static volatile int failed;

    private AgvnUpdatePatch() {}

    /** The patch a phone at version {@code code} does with, or null: there is none, or less is left of the whole APK. */
    static AgvnUpdateInfo.Patch choose(AgvnUpdateInfo info, long code, File installed, File apk) {
        AgvnUpdateInfo.Patch patch = info.versionCode == failed ? null : info.patchFrom(code, installed.length());
        return patch != null && left(file(apk), patch.size) < left(apk, info.size) ? patch : null;
    }

    /** Where the patch for {@code apk} is downloaded to. */
    static File file(File apk) {
        return new File(apk.getPath() + ".va");
    }

    /** The APK while it is being put together. */
    static File built(File apk) {
        return new File(apk.getPath() + ".moi");
    }

    static long left(File file, long size) {
        return size - Math.min(file.length(), size);
    }

    /**
     * Downloads the patch and makes {@code apk} whole with it. When the patch does not do, it says so to {@code steps}
     * and leaves {@code apk} as it was. Throws when the player stopped it, without a network or room, which the
     * whole APK would lack too, and when the host has a fault of the moment.
     */
    static void build(File installed, AgvnUpdateInfo.Patch patch, AgvnUpdateInfo info, File apk, AgvnUpdateFetch fetch,
            Steps steps) throws IOException {
        File file = file(apk), built = built(apk);
        try {
            fetch.download(patch.url, patch.size, file, steps);
            if (!fetch.verify(file, patch.size, patch.sha256)) {
                file.delete();
                throw new AgvnPartFetch.Refused(0);
            }
        } catch (AgvnPartFetch.Refused e) {
            // the host is busy or out of order for now: that says nothing against the patch, and the player may try again
            if (e.status == 429 || e.status >= 500) throw e;
            failed = info.versionCode;
            steps.wholeInstead(e);
            return;
        }
        try {
            if (!join(installed, file, built, info.size, fetch, steps).equals(info.sha256))
                throw new IOException("the installed APK is not the one the patch was made for");
            Files.move(built.toPath(), apk.toPath(), StandardCopyOption.REPLACE_EXISTING);
            file.delete();
        } catch (IOException e) {
            if (e instanceof AgvnPartFetch.Stopped || AgvnPartDialog.why(e) == R.string.agvn_part_write) throw e;
            failed = info.versionCode;
            steps.wholeInstead(e);
        } finally {
            built.delete();
        }
    }

    /** Writes the new APK of {@code size} bytes; its SHA-256. */
    private static String join(File installed, File patch, File built, long size, AgvnUpdateFetch fetch, Steps steps)
            throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
        byte[] buf = new byte[256 * 1024];
        long done = 0;
        try (RandomAccessFile old = new RandomAccessFile(installed, "r");
             InputStream file = new BufferedInputStream(new FileInputStream(patch), buf.length);
             OutputStream out = new FileOutputStream(built)) {
            for (byte b : MAGIC) if (file.read() != b) throw new IOException("not a patch");
            DataInputStream in = new DataInputStream(new XZInputStream(file, MEMORY));
            for (int kind; (kind = in.readUnsignedByte()) != 0; ) {
                if (kind != OLD && kind != BYTES) throw new IOException("a piece of kind " + kind);
                if (kind == OLD) old.seek(in.readLong());
                for (long left = in.readLong(); left > 0; ) {
                    if (fetch.isCancelled()) throw new AgvnPartFetch.Stopped();
                    int n = (int) Math.min(left, buf.length);
                    if (done + n > size) throw new IOException("over " + size + " bytes");
                    if (kind == OLD) old.readFully(buf, 0, n);
                    else in.readFully(buf, 0, n);
                    out.write(buf, 0, n);
                    digest.update(buf, 0, n);
                    left -= n;
                    done += n;
                    steps.building(done, size);
                }
            }
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : digest.digest()) hex.append(String.format("%02x", b));
        return hex.toString();
    }
}
