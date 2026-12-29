/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Build;

import java.io.Closeable;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The Android version of a game that comes in several parts, which Android takes only all together: a package (.xapk,
 * .apks, .apkm: a ZIP of APKs) or the folder one was unpacked into. {@link AgvnApkInstall} hands them over. Pure Java
 * (JVM-testable); reads the storage.
 */
final class AgvnApkSet {
    private static final List<String> PACKAGES = Arrays.asList(".xapk", ".apks", ".apkm");
    /** Of a package made with bundletool: the same app once more, for old phones and for trying it out. */
    private static final List<String> OTHER_COPIES = Arrays.asList("standalones/", "instant/");

    private static final int MAX_TOC = 16 << 20;

    /** One APK of the game. */
    static final class Part {
        final String name;
        final long size;

        private Part(String name, long size) {
            this.name = name;
            this.size = Math.max(0, size);
        }
    }

    /** The package, or the folder the parts are in. */
    final File source;
    final List<Part> parts = new ArrayList<>();
    /** It brings data of its own too (.obb), which Android lets no other app put in its place. */
    boolean data;

    private AgvnApkSet(File source) {
        this.source = source;
    }

    static boolean isPackage(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (String end : PACKAGES) if (lower.endsWith(end)) return true;
        return false;
    }

    /** What the package {@code file} brings for this phone; an IOException when it cannot be read or has no APK. */
    static AgvnApkSet ofPackage(File file) throws IOException {
        return ofPackage(file, Build.VERSION.SDK_INT);
    }

    static AgvnApkSet ofPackage(File file, int sdk) throws IOException {
        AgvnApkSet set = new AgvnApkSet(file);
        try (ZipFile zip = new ZipFile(file)) {
            for (ZipEntry e : Collections.list(zip.entries())) {
                String lower = e.getName().toLowerCase(Locale.ROOT);
                if (lower.endsWith(".obb")) set.data = true;
                if (lower.endsWith(".apk") && !otherCopy(lower)) set.parts.add(new Part(e.getName(), e.getSize()));
            }
            ZipEntry toc = zip.getEntry("toc.pb");
            if (toc != null && toc.getSize() < MAX_TOC) {
                Set<String> names = new HashSet<>();
                for (Part part : set.parts) names.add(part.name);
                byte[] list = new byte[(int) Math.max(0, toc.getSize())];
                try (DataInputStream in = new DataInputStream(zip.getInputStream(toc))) {
                    in.readFully(list);
                }
                Set<String> others = AgvnApkVariants.notFor(list, sdk, names);
                set.parts.removeIf(part -> others.contains(part.name));
            }
        } catch (IllegalArgumentException e) { // a name that is no text
            throw new IOException(e);
        }
        if (set.parts.isEmpty()) throw new IOException("no APK in " + file);
        return set;
    }

    private static boolean otherCopy(String lower) {
        for (String folder : OTHER_COPIES) if (lower.startsWith(folder)) return true;
        return false;
    }

    /**
     * {@code apks}, all that a folder has: one APK, one package, or the parts of one app lying side by side. Null when
     * they may be different apps, or cannot be read. {@code data}: there is an .obb with them.
     */
    static AgvnApkSet of(List<File> apks, boolean data) {
        AgvnApkSet set;
        if (apks.size() == 1 && isPackage(apks.get(0).getName())) {
            try {
                set = ofPackage(apks.get(0));
            } catch (IOException e) {
                return null;
            }
        } else {
            if (apks.isEmpty() || apks.size() > 1 && !oneApp(apks)) return null;
            set = new AgvnApkSet(apks.get(0).getParentFile());
            for (File apk : apks) set.parts.add(new Part(apk.getName(), apk.length()));
        }
        set.data |= data;
        return set;
    }

    /** One APK and its splits by their names, or a package's own list beside them. */
    private static boolean oneApp(List<File> apks) {
        File dir = apks.get(0).getParentFile();
        int whole = 0;
        for (File apk : apks) {
            if (isPackage(apk.getName()) || !dir.equals(apk.getParentFile())) return false;
            String name = apk.getName().toLowerCase(Locale.ROOT);
            if (!name.startsWith("split_") && !name.startsWith("config.")) whole++;
        }
        return whole == 1 || new File(dir, "manifest.json").isFile();
    }

    long bytes() {
        long sum = 0;
        for (Part part : parts) sum += part.size;
        return sum;
    }

    /** Reads the parts; closed when all are read. */
    Reader open() throws IOException {
        return new Reader(source);
    }

    static final class Reader implements Closeable {
        private final File source;
        private final ZipFile zip;

        private Reader(File source) throws IOException {
            this.source = source;
            this.zip = source.isDirectory() ? null : new ZipFile(source);
        }

        InputStream read(Part part) throws IOException {
            if (zip == null) return new FileInputStream(new File(source, part.name));
            InputStream in = zip.getInputStream(zip.getEntry(part.name));
            if (in == null) throw new IOException("gone from " + source + ": " + part.name);
            return in;
        }

        @Override
        public void close() throws IOException {
            if (zip != null) zip.close();
        }
    }
}
