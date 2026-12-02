/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import org.tukaani.xz.LZMA2Options;
import org.tukaani.xz.LZMAOutputStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * An installer made for the RTP tests, laid out as the maker's Inno Setup installers are: a program, the "zlb" mark,
 * the LZMA properties and one LZMA stream that holds a library the app leaves alone, the RTP's files and more after
 * them. {@link #recipe} is what scripts/agvn/rtp/make-recipe.py would write for it.
 */
final class AgvnRtpMade {
    static final int CHUNK = 777, DICT = 1 << 20;
    /** The RTP's files, in the order they lie in the stream. */
    final Map<String, byte[]> files = new LinkedHashMap<>();
    /** The download: the installer, or a .zip that holds it as {@link #entry}. */
    final byte[] download;
    final String entry;
    private final StringBuilder lines = new StringBuilder();
    private long end, bytes;

    AgvnRtpMade(String entry) throws IOException {
        this.entry = entry;
        Random random = new Random(11);
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        stream.write(some(random, 1000)); // RGSS102E.dll
        add(stream, "Audio/BGM/001-Battle01.mid", some(random, 40_000));
        add(stream, "Graphics/Titles/001-Title01.jpg", some(random, 90_000));
        stream.write(some(random, 500)); // what the installer keeps between its files
        add(stream, "Graphics/Windowskins/001-Blue01.png", some(random, 3));
        add(stream, "Fonts/empty.ttf", new byte[0]);
        end = stream.size();
        stream.write(some(random, 300)); // unins000.exe, which the recipe never reads

        ByteArrayOutputStream installer = new ByteArrayOutputStream();
        installer.write(some(random, CHUNK));
        installer.write(new byte[]{'z', 'l', 'b', 0x1a, 93, 0, 0, DICT >> 16, 0});
        LZMA2Options options = new LZMA2Options();
        options.setLcLp(3, 0);
        options.setPb(2); // (pb * 5 + lp) * 9 + lc = 93, as the maker's installers have it
        options.setDictSize(DICT);
        try (LZMAOutputStream lzma = new LZMAOutputStream(installer, options, false)) {
            lzma.write(stream.toByteArray());
        }
        installer.write(some(random, 64));
        if (entry.isEmpty()) {
            download = installer.toByteArray();
        } else {
            ByteArrayOutputStream zip = new ByteArrayOutputStream();
            try (ZipOutputStream out = new ZipOutputStream(zip)) {
                out.putNextEntry(new ZipEntry("RTP/readme.txt"));
                out.write(some(random, 50));
                out.putNextEntry(new ZipEntry(entry));
                out.write(installer.toByteArray());
            }
            download = zip.toByteArray();
        }
    }

    private void add(ByteArrayOutputStream stream, String path, byte[] content) throws IOException {
        CRC32 crc = new CRC32();
        crc.update(content);
        lines.append(stream.size()).append('\t').append(content.length).append('\t')
                .append(String.format("%08x", crc.getValue())).append('\t').append(path).append('\n');
        stream.write(content);
        files.put(path, content);
        bytes += content.length;
    }

    private static byte[] some(Random random, int count) {
        byte[] b = new byte[count];
        random.nextBytes(b);
        for (int i = 0; i < count; i += 3) b[i] = 'a'; // not all noise, so LZMA has matches to make
        return b;
    }

    String sha256() throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(download)) hex.append(String.format("%02x", b));
        return hex.toString();
    }

    /** The recipe's text, with {@code chunk} for where the mark is. */
    String recipe(long chunk) throws Exception {
        return "# made for the tests\nid=made\nname=Standard\nfile=made_rtp.bin\nsize=" + download.length + "\nsha256="
                + sha256() + "\nentry=" + entry + "\nchunk=" + chunk + "\nprops=93\ndict=" + DICT + "\nstream=" + end
                + "\nfiles=" + files.size() + "\nbytes=" + bytes + "\n" + lines;
    }

    AgvnRtpRecipe parsed() throws Exception {
        return AgvnRtpRecipe.parse(recipe(CHUNK));
    }
}
