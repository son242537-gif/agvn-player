/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

/**
 * Takes single DLLs out of a Windows installer (a Visual C++ redistributable, oalinst.exe, PhysX's) without running it:
 * the cabinets inside its exe, the MSI and cabinets inside those, and whatever else 7-Zip opens. A DLL is known by the
 * name in its own export table ({@link AgvnPeName}), for the names in a cabinet differ with every version. Pure Java.
 */
final class AgvnInstallerFiles {
    private static final int DEPTH = 4, CABINET_HEADER = 36;
    private static final long MAX_INSTALLER = 300L << 20, MAX_UNPACKED = 1L << 30, SPARE = 200L << 20;

    private final File sevenZip, work;
    private final int machine;
    private final Predicate<String> wanted;
    private final Map<String, File> found = new HashMap<>();
    private int folders;

    /** {@code work}: an empty folder for what is unpacked; the caller empties it. {@code wanted}: by a DLL's own name. */
    AgvnInstallerFiles(File sevenZip, File work, int machine, Predicate<String> wanted) {
        this.sevenZip = sevenZip;
        this.work = work;
        this.machine = machine;
        this.wanted = wanted;
    }

    /** The wanted DLLs of {@code installer} by their names, the newest of each; they lie in the work folder. */
    Map<String, File> take(File installer) throws IOException {
        if (installer.length() <= MAX_INSTALLER) open(installer, 0);
        return found;
    }

    private void open(File file, int depth) throws IOException {
        byte[] head = head(file);
        if (head == null) return;
        if (head[0] == 'M' && head[1] == 'Z') {
            String dll = AgvnPeName.dll(file, machine);
            if (!dll.isEmpty()) {
                File other = found.get(dll);
                if (wanted.test(dll) && (other == null || AgvnPeName.version(file) > AgvnPeName.version(other)))
                    found.put(dll, file);
                return;
            }
            if (depth >= DEPTH || !AgvnPeName.program(file)) return;
            for (File cabinet : cabinets(file)) open(cabinet, depth + 1);
            if (found.isEmpty()) unpack(file, depth); // no plain cabinet: NSIS, its resources, an MSI
        } else if (depth < DEPTH && packed(head)) {
            unpack(file, depth);
        }
    }

    /** Cabinet, MSI, ZIP or 7z, by its first bytes. */
    static boolean packed(byte[] b) {
        return b[0] == 'M' && b[1] == 'S' && b[2] == 'C' && b[3] == 'F' || b[0] == (byte) 0xd0 && b[1] == (byte) 0xcf
                || b[0] == 'P' && b[1] == 'K' && b[2] == 3 || b[0] == '7' && b[1] == 'z' && b[2] == (byte) 0xbc;
    }

    private void unpack(File archive, int depth) throws IOException {
        List<AgvnUnpack7zzList.Entry> entries = list(archive);
        long total = 0;
        for (AgvnUnpack7zzList.Entry e : entries) total += e.size;
        if (entries.isEmpty() || total > MAX_UNPACKED || total > work.getUsableSpace() - SPARE) return;
        File dir = new File(work, "x" + folders++);
        AgvnUnpack7zzProcess.run(Arrays.asList(sevenZip.getPath(), "x", "-y", "-bsp0", "-bso0", "-snl-", "-snh-", "-p",
                "-o" + dir.getPath(), "--", archive.getPath()), null, null, null, null, null);
        walk(dir, depth + 1); // also after an error: what came out whole is of use, and each DLL is looked at
    }

    private List<AgvnUnpack7zzList.Entry> list(File archive) throws IOException {
        AtomicReference<List<AgvnUnpack7zzList.Entry>> listed = new AtomicReference<>(new ArrayList<>());
        AgvnUnpack7zzProcess.run(Arrays.asList(sevenZip.getPath(), "l", "-slt", "-ba", "-sccUTF-8", "-p", "--",
                archive.getPath()), null, in -> listed.set(AgvnUnpack7zzList.parse(in)), null, null, null);
        return listed.get();
    }

    private void walk(File dir, int depth) throws IOException {
        File[] files = dir.listFiles();
        if (files == null) return;
        Arrays.sort(files);
        for (File f : files) {
            if (f.isDirectory()) walk(f, depth);
            else open(f, depth);
        }
    }

    private static byte[] head(File file) throws IOException {
        if (file.length() < 1024) return null;
        byte[] b = new byte[4];
        try (RandomAccessFile f = new RandomAccessFile(file, "r")) {
            f.readFully(b);
        }
        return b;
    }

    /**
     * The cabinets stored as they are in {@code exe}, each written to a file of its own. 7-Zip opens only the first of
     * a Visual C++ 2012 or newer installer, which holds its pictures and texts; the libraries are in the second.
     */
    private List<File> cabinets(File exe) throws IOException {
        List<File> out = new ArrayList<>();
        try (RandomAccessFile f = new RandomAccessFile(exe, "r")) {
            byte[] b = new byte[1 << 20];
            for (long at = 0; at < f.length(); ) {
                f.seek(at);
                int n = (int) Math.min(b.length, f.length() - at);
                f.readFully(b, 0, n);
                long next = at + Math.max(1, n - CABINET_HEADER + 1);
                for (int i = 0; i + CABINET_HEADER <= n; i++) {
                    long size = b[i] == 'M' ? cabinet(b, i) : 0;
                    if (size == 0 || at + i + size > f.length()) continue;
                    File cab = new File(work, "c" + folders++ + ".cab");
                    copy(f, at + i, size, cab);
                    out.add(cab);
                    next = at + i + size;
                    break;
                }
                at = next;
            }
        }
        return out;
    }

    /** The size of the cabinet that begins at {@code i}, or 0 for none: "MSCF", zeros where it has zeros, version 1.3. */
    static long cabinet(byte[] b, int i) {
        if (b[i] != 'M' || b[i + 1] != 'S' || b[i + 2] != 'C' || b[i + 3] != 'F' || u32(b, i + 4) != 0
                || u32(b, i + 12) != 0 || u32(b, i + 20) != 0 || b[i + 24] != 3 || b[i + 25] != 1) return 0;
        long size = u32(b, i + 8);
        return size > CABINET_HEADER ? size : 0;
    }

    private static void copy(RandomAccessFile from, long at, long size, File to) throws IOException {
        byte[] b = new byte[1 << 16];
        from.seek(at);
        try (OutputStream out = new BufferedOutputStream(new FileOutputStream(to), 1 << 16)) {
            for (long left = size; left > 0; ) {
                int n = (int) Math.min(b.length, left);
                from.readFully(b, 0, n);
                out.write(b, 0, n);
                left -= n;
            }
        }
    }

    private static long u32(byte[] b, int at) {
        return (b[at] & 0xffL) | (b[at + 1] & 0xffL) << 8 | (b[at + 2] & 0xffL) << 16 | (b[at + 3] & 0xffL) << 24;
    }
}
