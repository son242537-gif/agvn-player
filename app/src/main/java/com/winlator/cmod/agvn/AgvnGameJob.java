/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * One download of "Tải game từ đường dẫn" ({@link AgvnGameDownload}): where its bytes go, how far it is, and the
 * work itself, from the first byte to the checked archive under its own name. A file of that name and size that is
 * already in the folder (downloaded before, by the app or a browser) is checked and used; one that is another file
 * stays, and the download takes the next free name. Pure Java.
 */
final class AgvnGameJob {
    enum Stage { DOWNLOADING, CHECKING, DONE, FAILED, STOPPED }

    /** The archive's bytes did not match the host's size or SHA-256. */
    static final String DAMAGED = "damaged";
    /** Room kept free beyond the file itself. */
    static final long MARGIN = 64L << 20;

    final AgvnGameLink link;
    final AgvnGameLink.Info info;
    final File part;
    final AtomicBoolean cancel = new AtomicBoolean();
    volatile File file;
    volatile Stage stage = Stage.DOWNLOADING;
    /** Bytes downloaded; bytes checked. */
    volatile long have, checked;
    volatile IOException error;
    /** The player sent the progress box away: it comes back from "Tải game từ đường dẫn". */
    volatile boolean hidden;

    AgvnGameJob(AgvnGameLink link, AgvnGameLink.Info info, File folder) {
        this.link = link;
        this.info = info;
        this.part = partFile(folder, link, info);
        this.file = new File(folder, AgvnGameLink.fileName(info.name));
        this.have = part.length();
    }

    boolean over() {
        return stage == Stage.DONE || stage == Stage.FAILED || stage == Stage.STOPPED;
    }

    /** Where a download is kept until it is whole: beside the file it becomes, named after the link too. */
    static File partFile(File folder, AgvnGameLink link, AgvnGameLink.Info info) {
        return new File(folder, AgvnGameLink.fileName(info.name) + "." + link.id + ".part");
    }

    /** A name in {@code folder} that is free: "Game.zip", then "Game (1).zip"… */
    static File free(File folder, String name) {
        int dot = name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name, ext = dot > 0 ? name.substring(dot) : "";
        File f = new File(folder, name);
        for (int n = 1; f.exists(); n++) f = new File(folder, stem + " (" + n + ")" + ext);
        return f;
    }

    /** Bytes that must be free in the folder to finish a download of which {@code have} bytes are there. */
    static long need(AgvnGameLink.Info info, long have) {
        return Math.max(0, info.size - have) + MARGIN;
    }

    /**
     * The work, on the caller's thread: ends with {@link #stage} DONE ({@link #file} is the archive), STOPPED (the
     * part file stays, to go on with) or FAILED ({@link #error}; the part stays unless it was damaged).
     * {@code api}: the file's address ({@link AgvnGameLink#api}); {@code shown}: called as the bytes come.
     */
    void run(String api, AgvnGameFetch.Progress shown) {
        try {
            File old = file;
            if (old.isFile() && old.length() == info.size && !info.sha256.isEmpty()) {
                stage = Stage.CHECKING;
                if (AgvnGameFetch.verify(old, info, (done, size) -> checked = done, cancel)) {
                    have = info.size;
                    stage = Stage.DONE;
                    return;
                }
                checked = 0;
                stage = Stage.DOWNLOADING;
            }
            AgvnGameFetch.download(api, info, part, (got, size) -> {
                have = got;
                shown.at(got, size);
            }, cancel);
            have = info.size;
            stage = Stage.CHECKING;
            if (!AgvnGameFetch.verify(part, info, (done, size) -> checked = done, cancel)) {
                part.delete();
                throw new AgvnGameFetch.Refused(0, DAMAGED);
            }
            File to = free(file.getParentFile(), file.getName());
            if (!part.renameTo(to)) throw new IOException("the part file could not be renamed to " + to.getName());
            file = to;
            stage = Stage.DONE;
        } catch (AgvnGameFetch.Stopped e) {
            stage = Stage.STOPPED;
        } catch (IOException | RuntimeException e) {
            error = e instanceof IOException ? (IOException) e : new IOException(e);
            stage = Stage.FAILED;
        }
    }
}
