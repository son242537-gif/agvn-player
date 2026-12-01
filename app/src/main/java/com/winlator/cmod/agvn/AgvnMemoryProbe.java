/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.system.Os;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

/**
 * Memory figures from /proc. Android shows an app only its own processes there, which here are the app and every
 * Wine process of the game (same uid). DMA-BUF buffers (graphics memory the Vulkan wrapper takes through gralloc) are
 * counted once each, by inode, from /proc/&lt;pid&gt;/fdinfo, since several processes can hold the same buffer.
 *
 * <p>Neither holds what the GPU driver itself keeps for a game: its textures and buffers are the phone's RAM, yet they
 * are no process's resident memory. Wizard School Exchange Student took 5.2 GB of the phone's free RAM while this
 * probe saw 1.7 GB of RSS and 0.2 GB of DMA-BUF, its textures alone being 2.3 GB (POCO, Adreno, 01/12/2026). The
 * driver's memory a process has mapped ({@link #gpuKb}: /dev/kgsl-3d0 on Adreno, /dev/mali0 on Mali, in
 * /proc/&lt;pid&gt;/maps) is the nearest an app can read: an estimate, as a buffer need not be mapped and a mapping
 * need not be filled. Memory Android moved to its compressed swap (VmSwap) is no longer resident either.
 */
final class AgvnMemoryProbe {
    static final class Usage {
        final long rssMb, dmabufMb, swapMb;
        /** GPU driver memory the processes have mapped (MB); -1 when it was not read this time. */
        final long gpuMb;

        Usage(long rssMb, long dmabufMb, long swapMb, long gpuMb) {
            this.rssMb = rssMb;
            this.dmabufMb = dmabufMb;
            this.swapMb = swapMb;
            this.gpuMb = gpuMb;
        }
    }

    private AgvnMemoryProbe() {}

    /** MemAvailable in MB, or -1 when unreadable. */
    static long freeMb() {
        long kb = kb(read(new File("/proc/meminfo")), "MemAvailable:");
        return kb < 0 ? -1 : kb / 1024;
    }

    /** Resident memory of this process (VmRSS) in MB, or -1: the game's own, for an engine in a process of its own. */
    static long processMb() {
        long kb = kb(read(new File("/proc/self/status")), "VmRSS:");
        return kb < 0 ? -1 : kb / 1024;
    }

    /** The phone's RAM (MemTotal) in MB, or 0 when unreadable. */
    static long totalMb() {
        long kb = kb(read(new File("/proc/meminfo")), "MemTotal:");
        return kb < 0 ? 0 : kb / 1024;
    }

    /**
     * Resident and swapped memory of all our processes, and the DMA-BUF buffers they hold; with {@code gpu}, also the
     * GPU driver memory they have mapped (their maps are long: read now and then, not at every sample).
     */
    static Usage appUsage(boolean gpu) {
        long rssKb = 0, swapKb = 0, gpuKb = 0, dmabufBytes = 0;
        Set<Long> seen = new HashSet<>();
        File[] procs = new File("/proc").listFiles((d, name) -> name.matches("\\d+"));
        if (procs == null) return new Usage(0, 0, 0, -1);
        for (File proc : procs) {
            String status = read(new File(proc, "status"));
            long rss = kb(status, "VmRSS:"), swap = kb(status, "VmSwap:");
            if (rss > 0) rssKb += rss;
            if (swap > 0) swapKb += swap;
            if (gpu && rss > 0) gpuKb += gpuMappedKb(new File(proc, "maps"));
            String[] fds = new File(proc, "fd").list();
            if (fds == null) continue;
            for (String fd : fds) {
                try {
                    if (!Os.readlink(proc.getPath() + "/fd/" + fd).contains("dmabuf")) continue;
                } catch (Exception e) {
                    continue; // the fd closed meanwhile
                }
                long[] buf = dmabuf(read(new File(proc, "fdinfo/" + fd)));
                if (buf != null && (buf[1] < 0 || seen.add(buf[1]))) dmabufBytes += buf[0]; // no inode (old kernel): no dedupe
            }
        }
        return new Usage(rssKb / 1024, dmabufBytes >> 20, swapKb / 1024, gpu ? gpuKb / 1024 : -1);
    }

    /** The GPU driver memory mapped in a process, from its maps file, in kB; 0 when unreadable. */
    private static long gpuMappedKb(File maps) {
        long kb = 0;
        try (java.io.BufferedReader in = Files.newBufferedReader(maps.toPath(), StandardCharsets.ISO_8859_1)) {
            for (String line; (line = in.readLine()) != null; ) kb += gpuKb(line);
        } catch (IOException | RuntimeException e) {
            return kb; // the process ended meanwhile
        }
        return kb;
    }

    /**
     * The size in kB of one line of /proc/&lt;pid&gt;/maps when it maps the GPU driver's memory ("7f12a000-7f12e000
     * rw-s 00012000 00:13 1234 /dev/kgsl-3d0", or /dev/mali0), else 0.
     */
    static long gpuKb(String mapsLine) {
        if (!mapsLine.endsWith("/dev/kgsl-3d0") && !mapsLine.endsWith("/dev/mali0")) return 0;
        int dash = mapsLine.indexOf('-'), space = mapsLine.indexOf(' ');
        if (dash <= 0 || space <= dash) return 0;
        try {
            long start = Long.parseUnsignedLong(mapsLine.substring(0, dash), 16);
            long end = Long.parseUnsignedLong(mapsLine.substring(dash + 1, space), 16);
            return end > start ? (end - start) >> 10 : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** The number after {@code key} in a "Key:   123 kB" line, or -1. */
    static long kb(String text, String key) {
        for (String line : text.split("\n")) {
            if (!line.startsWith(key)) continue;
            String digits = line.substring(key.length()).replaceAll("[^0-9]", "");
            return digits.isEmpty() ? -1 : Long.parseLong(digits);
        }
        return -1;
    }

    /** {size in bytes, inode or -1} of a DMA-BUF fdinfo ("size:", "ino:", "exp_name:" lines), or null for other fds. */
    static long[] dmabuf(String fdinfo) {
        long size = -1, ino = -1;
        boolean exported = false;
        for (String line : fdinfo.split("\n")) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length < 2) continue;
            try {
                if (parts[0].equals("size:")) size = Long.parseLong(parts[1]);
                else if (parts[0].equals("ino:")) ino = Long.parseLong(parts[1]);
                else if (parts[0].equals("exp_name:")) exported = true;
            } catch (NumberFormatException ignored) {
                // not a number: not the line we want
            }
        }
        return size >= 0 && (ino >= 0 || exported) ? new long[]{size, ino} : null;
    }

    private static String read(File f) {
        try {
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            return "";
        }
    }
}
