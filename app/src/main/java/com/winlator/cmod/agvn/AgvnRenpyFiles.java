/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * A Ren'Py engine for "Chạy nhẹ", unpacked into the app's own files, where its library runs it from
 * (ANDROID_PRIVATE): Ren'Py 8 (assets/agvn/renpy8.zip, made by app/agvn-renpy.gradle, for librenpython.so) or Ren'Py 7
 * (renpy7.zip, app/agvn-renpy7.gradle, for librenpython7.so; {@link AgvnRenpy7}). Unpacked on the first game that
 * needs it, and again only when an app update brings a different engine (assets/agvn/renpy8.txt, renpy7.txt). It goes
 * into a new folder first, so an unpack cut short (phone full, app closed) is never used. Pure Java (JVM-testable)
 * except prepare().
 */
final class AgvnRenpyFiles {
    private static final String TAG = "AGVN";
    static final String STAMP = ".agvn-version";

    private AgvnRenpyFiles() {}

    /** The folder of engine 8 or 7 in the app's files: "renpy8", "renpy7". */
    static String dir(int engine) {
        return "renpy" + engine;
    }

    static String zip(int engine) {
        return "agvn/renpy" + engine + ".zip";
    }

    private static String versionAsset(int engine) {
        return "agvn/renpy" + engine + ".txt";
    }

    /** The engine folder, unpacked first when missing or from another app version. */
    static File prepare(Context ctx, int engine) throws IOException {
        if (engine == AgvnRenpy86.ENGINE) return AgvnRenpy86.prepare(ctx); // from its part, not from the APK
        File dir = new File(ctx.getFilesDir(), dir(engine));
        String version = version(ctx, engine);
        if (ready(dir, version)) return dir;
        Log.i(TAG, "unpacking Ren'Py " + engine + " engine " + version + " into " + dir);
        long start = System.currentTimeMillis();
        try (InputStream zip = ctx.getAssets().open(zip(engine))) {
            unpack(zip, dir, version);
        }
        Log.i(TAG, "Ren'Py engine unpacked in " + (System.currentTimeMillis() - start) + " ms");
        return dir;
    }

    /** True when the engine still has to be unpacked (the first Ren'Py game after install or update). */
    static boolean needsUnpack(Context ctx, int engine) {
        if (engine == AgvnRenpy86.ENGINE) return false; // AgvnRenpy86Gate has seen to it
        try {
            return !ready(new File(ctx.getFilesDir(), dir(engine)), version(ctx, engine));
        } catch (IOException e) {
            return true;
        }
    }

    /** True when this APK holds the engine. */
    static boolean bundled(Context ctx, int engine) {
        try (InputStream in = ctx.getAssets().open(versionAsset(engine))) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    static String version(Context ctx, int engine) throws IOException {
        try (InputStream in = ctx.getAssets().open(versionAsset(engine))) {
            return new String(readAll(in), StandardCharsets.UTF_8).trim();
        }
    }

    /** True when {@code dir} holds the engine of {@code version}. */
    static boolean ready(File dir, String version) {
        return new File(dir, "main.py").isFile() && marked(dir, STAMP, version);
    }

    /** True when the file {@code stamp} in {@code dir} says {@code version}. */
    static boolean marked(File dir, String stamp, String version) {
        try (InputStream in = new FileInputStream(new File(dir, stamp))) {
            return version.equals(new String(readAll(in), StandardCharsets.UTF_8).trim());
        } catch (IOException e) {
            return false;
        }
    }

    /** Unpacks {@code zip} into {@code dir}, replacing what was there, and marks it with {@code version}. */
    static void unpack(InputStream zip, File dir, String version) throws IOException {
        File fresh = new File(dir.getPath() + ".new");
        delete(fresh);
        if (!fresh.mkdirs()) throw new IOException("cannot create " + fresh);
        Path root = fresh.toPath().normalize();
        byte[] buffer = new byte[64 * 1024];
        try (ZipInputStream in = new ZipInputStream(new BufferedInputStream(zip))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                Path path = root.resolve(e.getName()).normalize();
                if (!path.startsWith(root) || path.equals(root)) throw new IOException("bad entry " + e.getName());
                File target = path.toFile();
                if (e.isDirectory()) {
                    target.mkdirs();
                    continue;
                }
                File parent = target.getParentFile();
                if (!parent.isDirectory() && !parent.mkdirs()) throw new IOException("cannot create " + parent);
                try (OutputStream out = new FileOutputStream(target)) {
                    for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
                }
            }
        }
        mark(fresh, STAMP, version);
        delete(dir);
        if (!fresh.renameTo(dir)) throw new IOException("cannot move " + fresh + " to " + dir);
    }

    static void mark(File dir, String stamp, String version) throws IOException {
        try (OutputStream out = new FileOutputStream(new File(dir, stamp))) {
            out.write(version.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
        return out.toByteArray();
    }

    private static void delete(File f) {
        File[] children = f.isDirectory() ? f.listFiles() : null;
        if (children != null) for (File c : children) delete(c);
        f.delete();
    }
}
