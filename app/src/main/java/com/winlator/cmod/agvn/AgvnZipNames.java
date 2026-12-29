/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.agvn.AgvnUnpack7zzList.Entry;

import org.apache.commons.compress.archivers.zip.UnicodePathExtraField;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipExtraField;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.apache.commons.compress.utils.MultiReadOnlySeekableByteChannel;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.zip.CRC32;

/**
 * The file names of a ZIP that only 7-Zip can unpack (Deflate64, LZMA...). On a phone 7-Zip takes every name for UTF-8, so
 * the Shift-JIS and GBK names of an old ZIP came out broken; they are read here from the ZIP's own list, in the charset
 * {@link AgvnArchiveNames#charsetFor} finds. zip4j cannot: it does not open a ZIP with a method it does not know. Pure
 * Java (JVM-testable).
 */
final class AgvnZipNames {
    private AgvnZipNames() {}

    /** The names of {@code entries}, 7-Zip's list, in its order; null when 7-Zip reads them right, or the two lists differ. */
    static List<String> read(AgvnArchiveKind.Volumes volumes, List<Entry> entries) {
        for (Entry e : entries) if (e.link) return null; // no file of its own in the output
        List<File> parts = volumes.parts.isEmpty() ? Collections.singletonList(volumes.first) : volumes.parts;
        List<RandomAccessFile> files = new ArrayList<>();
        try {
            SeekableByteChannel[] channels = new SeekableByteChannel[parts.size()];
            for (int i = 0; i < channels.length; i++) {
                files.add(new RandomAccessFile(parts.get(i), "r"));
                channels[i] = files.get(i).getChannel();
            }
            SeekableByteChannel all = channels.length == 1 ? channels[0] : MultiReadOnlySeekableByteChannel.forSeekableByteChannels(channels);
            return read(new ZipFile(all, volumes.first.getName(), "ISO-8859-1", false, true), entries);
        } catch (IOException | RuntimeException e) {
            return null; // not a list Java can read: 7-Zip's names stand
        } finally {
            for (RandomAccessFile f : files) {
                try {
                    f.close();
                } catch (IOException ignored) {
                    // only read from
                }
            }
        }
    }

    private static List<String> read(ZipFile zip, List<Entry> entries) {
        List<ZipArchiveEntry> stored = Collections.list(zip.getEntries());
        if (stored.size() != entries.size()) return null;
        List<String> names = new ArrayList<>();
        List<byte[]> plain = new ArrayList<>();
        for (int i = 0; i < stored.size(); i++) {
            ZipArchiveEntry e = stored.get(i);
            if (e.getSize() != entries.get(i).size) return null;
            String name = e.getGeneralPurposeBit().usesUTF8ForNames() ? new String(e.getRawName(), StandardCharsets.UTF_8) : unicode(e);
            names.add(name);
            if (name == null) plain.add(e.getRawName());
        }
        Charset charset = AgvnArchiveNames.charsetFor(plain);
        if (charset.equals(StandardCharsets.UTF_8)) return null;
        for (int i = 0; i < names.size(); i++) if (names.get(i) == null) names.set(i, new String(stored.get(i).getRawName(), charset));
        return names;
    }

    /** The name in UTF-8 some programs (WinRAR, Info-ZIP) store beside the plain one, or null. */
    private static String unicode(ZipArchiveEntry e) {
        ZipExtraField extra = e.getExtraField(UnicodePathExtraField.UPATH_ID);
        if (!(extra instanceof UnicodePathExtraField)) return null;
        CRC32 crc = new CRC32();
        crc.update(e.getRawName());
        UnicodePathExtraField path = (UnicodePathExtraField) extra;
        return path.getNameCRC32() == crc.getValue() ? new String(path.getUnicodeName(), StandardCharsets.UTF_8) : null;
    }
}
