/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.apache.commons.compress.utils.ChecksumVerifyingInputStream;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.NonWritableChannelException;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.zip.CRC32;

/**
 * The ZIP of an NW.js game ({@link AgvnWebPack}): package.nw, or the same joined to the end of the exe, where its own
 * list counts from the ZIP's first byte and not the exe's. Read with commons-compress, which takes a part of a file.
 */
final class AgvnWebPackZip implements AgvnArchiveReader {
    /** The end record of a ZIP, and the longest comment that may follow it. */
    private static final int END = 22, COMMENT = 0xFFFF;

    private final RandomAccessFile file;
    private final ZipFile zip;
    private final List<ZipArchiveEntry> entries;
    private final List<Item> items = new ArrayList<>();

    private AgvnWebPackZip(RandomAccessFile file, long start) throws IOException {
        this.file = file;
        // one char per byte, as AgvnUnpackZip: the names' charset is found for all of them together
        zip = ZipFile.builder().setSeekableByteChannel(new Part(file.getChannel(), start)).setCharset(StandardCharsets.ISO_8859_1).get();
        entries = Collections.list(zip.getEntries());
        List<byte[]> plain = new ArrayList<>();
        for (ZipArchiveEntry e : entries) if (!e.getGeneralPurposeBit().usesUTF8ForNames()) plain.add(e.getRawName());
        Charset charset = AgvnArchiveNames.charsetFor(plain);
        for (ZipArchiveEntry e : entries) {
            String name = e.getGeneralPurposeBit().usesUTF8ForNames() ? e.getName() : new String(e.getRawName(), charset);
            items.add(new Item(name, e.getSize(), e.isDirectory(), e.getGeneralPurposeBit().usesEncryption()));
        }
    }

    /** The ZIP that is {@code file} or ends it; null for none. */
    static AgvnWebPackZip open(File file) throws IOException {
        RandomAccessFile in = new RandomAccessFile(file, "r");
        try {
            long start = start(in);
            if (start >= 0) return new AgvnWebPackZip(in, start);
        } catch (IOException | RuntimeException e) {
            in.close();
            throw e;
        }
        in.close();
        return null;
    }

    /** Where the ZIP begins, by the end record; -1 for none. */
    private static long start(RandomAccessFile in) throws IOException {
        long length = in.length();
        byte[] tail = new byte[(int) Math.min(length, END + COMMENT)];
        in.seek(length - tail.length);
        in.readFully(tail);
        ByteBuffer b = ByteBuffer.wrap(tail).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for (int i = tail.length - END; i >= 0; i--) {
            if (b.getInt(i) != 0x06054b50 || i + END + (b.getShort(i + 20) & 0xFFFF) > tail.length) continue;
            long size = b.getInt(i + 12) & 0xFFFFFFFFL, offset = b.getInt(i + 16) & 0xFFFFFFFFL;
            if (offset == 0xFFFFFFFFL || size == 0xFFFFFFFFL) return 0; // over 4 GB: no exe is
            return Math.max(-1, length - tail.length + i - size - offset);
        }
        return -1;
    }

    @Override
    public List<Item> items() {
        return items;
    }

    @Override
    public InputStream open(int index) throws IOException {
        ZipArchiveEntry e = entries.get(index);
        return new ChecksumVerifyingInputStream(new CRC32(), zip.getInputStream(e), e.getSize(), e.getCrc());
    }

    @Override
    public AgvnUnpackException failure(Exception e, Item item, boolean verified) {
        return new AgvnUnpackException(Reason.DAMAGED, item != null ? item.path : null, 0, e);
    }

    @Override
    public void close() {
        try {
            zip.close();
            file.close();
        } catch (IOException ignored) {
            // nothing was written through it
        }
    }

    /** A file from {@code start} on. */
    private static final class Part implements SeekableByteChannel {
        private final FileChannel file;
        private final long start;
        private long position;

        Part(FileChannel file, long start) {
            this.file = file;
            this.start = start;
        }

        @Override
        public int read(ByteBuffer to) throws IOException {
            int n = file.read(to, start + position);
            if (n > 0) position += n;
            return n;
        }

        @Override
        public long position() {
            return position;
        }

        @Override
        public SeekableByteChannel position(long to) {
            position = to;
            return this;
        }

        @Override
        public long size() throws IOException {
            return file.size() - start;
        }

        @Override
        public int write(ByteBuffer from) {
            throw new NonWritableChannelException();
        }

        @Override
        public SeekableByteChannel truncate(long size) {
            throw new NonWritableChannelException();
        }

        @Override
        public boolean isOpen() {
            return file.isOpen();
        }

        @Override
        public void close() throws IOException {
            file.close();
        }
    }
}
