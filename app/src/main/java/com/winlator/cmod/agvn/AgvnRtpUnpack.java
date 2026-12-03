/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import org.tukaani.xz.LZMAInputStream;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Unpacks an official RPG Maker RTP from the installer its maker publishes, by the app's recipe for that very file
 * ({@link AgvnRtpRecipe}): the files of the RTP folder (pictures, sounds, fonts), each checked against its CRC-32.
 * The installer is read as data and never run; the libraries of RPG Maker's own player in it are left alone. The
 * files go into a folder beside the target first, so an RTP cut short is never taken for a whole one. Pure Java.
 */
final class AgvnRtpUnpack {
    interface Progress {
        void at(long done, long total);
    }

    private static final byte[] MARK = {'z', 'l', 'b', 0x1a};

    private AgvnRtpUnpack() {}

    /**
     * Unpacks {@code download} into {@code target} (AGVN-Player/RTP/&lt;name&gt;). Throws when anything is not as the
     * recipe says, {@link AgvnPartFetch.Stopped} when {@code cancel} is set.
     */
    static void unpack(File download, AgvnRtpRecipe r, File target, Progress progress, AtomicBoolean cancel)
            throws IOException {
        File fresh = new File(target.getPath() + ".part");
        delete(fresh);
        if (!fresh.mkdirs()) throw new IOException("cannot create " + fresh);
        try {
            read(download, r, fresh, progress, cancel);
        } catch (IOException | RuntimeException e) {
            delete(fresh);
            throw e instanceof IOException ? (IOException) e : new IOException(e);
        }
        settle(fresh, target);
    }

    private static void read(File download, AgvnRtpRecipe r, File fresh, Progress progress, AtomicBoolean cancel)
            throws IOException {
        try (ZipFile zip = r.entry.isEmpty() ? null : new ZipFile(download);
                InputStream raw = open(download, zip, r.entry)) {
            InputStream in = new BufferedInputStream(raw, 1 << 16);
            byte[] buffer = new byte[1 << 16];
            long done = 0;
            if (r.blocks()) { // NSIS: a block for each file
                AgvnRtpBlocks.read(in, r, fresh, buffer, progress, cancel);
                return;
            }
            skip(in, r.chunk);
            byte[] head = new byte[9];
            readFully(in, head, 9);
            int dict = int32(head, 5);
            boolean ours = head[0] == MARK[0] && head[1] == MARK[1] && head[2] == MARK[2] && head[3] == MARK[3]
                    && (head[4] & 0xff) == r.props && dict == r.dict;
            if (!ours) throw new IOException("the installer's data is not where the recipe says");
            // no length given: the stream goes on past the last file the recipe takes, and xz would call that damage
            InputStream stream = new LZMAInputStream(in, -1, head[4], dict);
            long at = 0;
            for (AgvnRtpRecipe.Item item : r.items) {
                skip(stream, item.offset - at);
                write(stream, item, fresh, buffer, cancel);
                at = item.offset + item.size;
                progress.at(done += item.size, r.bytes);
            }
        }
    }

    /** Writes {@code item} from {@code data} into {@code fresh}, checked against its CRC-32. */
    static void write(InputStream data, AgvnRtpRecipe.Item item, File fresh, byte[] buffer,
            AtomicBoolean cancel) throws IOException {
        File file = new File(fresh, item.path);
        File parent = file.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs()) throw new IOException("cannot create " + parent);
        CRC32 crc = new CRC32();
        try (OutputStream out = new BufferedOutputStream(new FileOutputStream(file), 1 << 16)) {
            for (long left = item.size; left > 0; ) {
                if (cancel.get()) throw new AgvnPartFetch.Stopped();
                int n = data.read(buffer, 0, (int) Math.min(buffer.length, left));
                if (n < 0) throw new IOException("the installer's data ends inside " + item.path);
                out.write(buffer, 0, n);
                crc.update(buffer, 0, n);
                left -= n;
            }
        }
        if (crc.getValue() != item.crc) throw new IOException("damaged in the installer: " + item.path);
    }

    static int int32(byte[] b, int at) {
        return (b[at] & 0xff) | (b[at + 1] & 0xff) << 8 | (b[at + 2] & 0xff) << 16 | (b[at + 3] & 0xff) << 24;
    }

    private static InputStream open(File download, ZipFile zip, String entry) throws IOException {
        if (zip == null) return new FileInputStream(download);
        ZipEntry e = zip.getEntry(entry);
        if (e == null) throw new IOException("the download holds no " + entry);
        return zip.getInputStream(e);
    }

    /** {@code fresh} becomes {@code target}; into a folder the player already has, only what is not there goes. */
    private static void settle(File fresh, File target) throws IOException {
        String[] there = target.list();
        if (there != null && there.length == 0 && !target.delete()) throw new IOException("cannot replace " + target);
        if (!target.exists()) {
            if (!fresh.renameTo(target)) throw new IOException("cannot move " + fresh + " to " + target);
            return;
        }
        merge(fresh, target);
        delete(fresh);
    }

    private static void merge(File from, File to) throws IOException {
        File[] children = from.listFiles();
        if (children == null) return;
        for (File c : children) {
            File t = new File(to, c.getName());
            if (c.isDirectory()) {
                if (!t.isDirectory() && !t.mkdirs()) throw new IOException("cannot create " + t);
                merge(c, t);
            } else if (!t.exists() && !c.renameTo(t)) {
                throw new IOException("cannot move " + c);
            }
        }
    }

    static void skip(InputStream in, long count) throws IOException {
        byte[] waste = new byte[1 << 16];
        for (long left = count; left > 0; ) {
            int n = in.read(waste, 0, (int) Math.min(waste.length, left));
            if (n < 0) throw new IOException("the installer's data ends early");
            left -= n;
        }
    }

    static void readFully(InputStream in, byte[] into, int count) throws IOException {
        for (int have = 0; have < count; ) {
            int n = in.read(into, have, count - have);
            if (n < 0) throw new IOException("the installer's data ends early");
            have += n;
        }
    }

    static void delete(File f) {
        File[] children = f.isDirectory() ? f.listFiles() : null;
        if (children != null) for (File c : children) delete(c);
        f.delete();
    }
}
