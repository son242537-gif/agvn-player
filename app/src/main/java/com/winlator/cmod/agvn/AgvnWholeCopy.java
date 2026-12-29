/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;
import java.util.zip.CheckedInputStream;
import java.util.zip.CheckedOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * The file of "Sao lưu cả thư viện", for a new phone or an app that is put on again: of every game its saves (a zip of
 * "Xuất save"), the pictures the player gave it, its settings ({@link AgvnWholeGame}) and all key sets. No game, driver,
 * cache or log is in it. Pure Java.
 * <pre>
 *   agvn-library.txt          that it is one, and the phone it was made on
 *   keys/&lt;id&gt;.icp             key sets; keys/own-&lt;n&gt;.icp: the keys the light game n was given on its screen
 *   games/&lt;n&gt;/game.txt       and save.zip, icon.png, cover.png, banner.png, page.png
 * </pre>
 */
final class AgvnWholeCopy {
    static final String MARKER = "agvn-library.txt";
    static final String SAVES = "save.zip";
    private static final String GAME = "game.txt", PHONE = "phone=";
    /** No text in it is larger. */
    private static final int LARGEST_TEXT = 4 << 20;

    private AgvnWholeCopy() {}

    /** Writes one, a game after the other. */
    static final class Writer implements Closeable {
        private final CheckedOutputStream sum;
        private final ZipOutputStream out;
        int games;
        long size;

        Writer(OutputStream to, String phone) throws IOException {
            sum = new CheckedOutputStream(to, new CRC32()) {
                @Override public void write(int b) throws IOException {
                    super.write(b);
                    size++;
                }

                @Override public void write(byte[] b, int off, int len) throws IOException {
                    super.write(b, off, len);
                    size += len;
                }
            };
            out = new ZipOutputStream(sum);
            text(MARKER, "AGVN Player library\n" + PHONE + phone + "\n");
        }

        void keys(String name, String json) throws IOException {
            text("keys/" + name + ".icp", json);
        }

        /** {@code files}: its saves and pictures, by their names here; those that are not there are left out. */
        void game(AgvnWholeGame game, Map<String, File> files) throws IOException {
            String dir = "games/" + games++ + "/";
            text(dir + GAME, game.text());
            for (Map.Entry<String, File> file : files.entrySet()) if (file.getValue().isFile()) {
                out.putNextEntry(new ZipEntry(dir + file.getKey()));
                Files.copy(file.getValue().toPath(), out);
                out.closeEntry();
            }
        }

        private void text(String name, String text) throws IOException {
            out.putNextEntry(new ZipEntry(name));
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }

        @Override
        public void close() throws IOException {
            out.close();
        }

        /** After {@link #close}: true when {@code written} is, byte for byte, what was written. */
        boolean is(InputStream written) throws IOException {
            try (CheckedInputStream in = new CheckedInputStream(written, new CRC32())) {
                byte[] buffer = new byte[64 * 1024];
                while (in.read(buffer) != -1) { /* counted */ }
                return in.getChecksum().getValue() == sum.getChecksum().getValue();
            }
        }
    }

    /** One that was made, open to be read. */
    static final class Reader implements Closeable {
        private final ZipFile in;
        final String phone;
        final List<AgvnWholeGame> games = new ArrayList<>();
        /** The key sets by their names. */
        final Map<String, String> keys = new LinkedHashMap<>();

        private Reader(ZipFile in, String marker) throws IOException {
            this.in = in;
            phone = marker.replaceFirst("(?s).*?\n" + PHONE, "").trim();
            for (Enumeration<? extends ZipEntry> all = in.entries(); all.hasMoreElements(); ) {
                String name = all.nextElement().getName();
                if (name.matches("keys/(?:own-)?\\d{1,9}\\.icp")) keys.put(name.substring(5, name.length() - 4), text(in, name));
            }
            for (String text; (text = text(in, "games/" + games.size() + "/" + GAME)) != null; ) games.add(AgvnWholeGame.parse(text));
        }

        /** When it was made. */
        long made() {
            return in.getEntry(MARKER).getTime();
        }

        /** The {@code file} of {@code game}, written to {@code to}; false when the copy has none. */
        boolean take(AgvnWholeGame game, String file, File to) throws IOException {
            ZipEntry entry = in.getEntry("games/" + games.indexOf(game) + "/" + file);
            if (entry == null) return false;
            to.getParentFile().mkdirs();
            File part = new File(to.getPath() + AgvnSaveCopy.PART);
            try {
                try (InputStream from = in.getInputStream(entry); FileOutputStream out = new FileOutputStream(part)) {
                    byte[] buffer = new byte[64 * 1024];
                    for (int n; (n = from.read(buffer)) != -1; ) out.write(buffer, 0, n);
                }
                AgvnSaveCopy.replace(part, to);
            } finally {
                part.delete();
            }
            return true;
        }

        @Override
        public void close() throws IOException {
            in.close();
        }
    }

    /** {@code zip} to read, or null when it is no such file, or not all of one. */
    static Reader open(File zip) throws IOException {
        ZipFile in;
        try {
            in = new ZipFile(zip);
        } catch (IOException | RuntimeException e) { // no zip, one cut short
            return null;
        }
        Reader reader = null;
        try {
            String marker = text(in, MARKER);
            return marker != null ? reader = new Reader(in, marker) : null;
        } finally {
            if (reader == null) in.close();
        }
    }

    /** True for such a file, which "Nhập save" is not to take apart into a game's saves. */
    static boolean is(AgvnSaveTransfer.Source zip) throws IOException {
        return AgvnSaveTransfer.isZip(zip) && AgvnSaveTransfer.names(zip).contains(MARKER);
    }

    private static String text(ZipFile in, String name) throws IOException {
        ZipEntry entry = in.getEntry(name);
        if (entry == null || entry.getSize() > LARGEST_TEXT) return null;
        try (InputStream from = in.getInputStream(entry)) {
            return new String(AgvnSaveTransfer.readAll(from), StandardCharsets.UTF_8);
        }
    }

    /** {@code zip}'s copy of what {@code in} holds; the phone may have no room for it. */
    static void fetch(InputStream in, File zip) throws IOException {
        try (InputStream from = in; OutputStream out = new FileOutputStream(zip)) {
            byte[] buffer = new byte[64 * 1024];
            for (int n; (n = from.read(buffer)) != -1; ) out.write(buffer, 0, n);
        }
    }
}
