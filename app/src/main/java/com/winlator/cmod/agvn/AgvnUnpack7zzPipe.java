/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.agvn.AgvnUnpack7zzList.Entry;
import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;

/**
 * An archive 7-Zip unpacks to its output, one file after the other, and {@link AgvnUnpack} writes under names of its own:
 * for a ZIP whose names 7-Zip cannot read ({@link AgvnZipNames}). Where a file ends its size tells. Pure Java
 * (JVM-testable with a 7zz of the build machine).
 */
final class AgvnUnpack7zzPipe implements AgvnArchiveReader {
    private final List<Entry> entries;
    private final List<Item> items = new ArrayList<>();
    /** Where in the output each entry begins; behind the last, where it ends. */
    private final long[] starts;
    private final AgvnArchiveKind.Volumes volumes;
    private final String password;
    private final File gamesRoot;
    private final FutureTask<AgvnUnpack7zzProcess.Outcome> run;
    private final BlockingQueue<InputStream> output = new ArrayBlockingQueue<>(2);
    private final CountDownLatch read = new CountDownLatch(1);
    private volatile boolean closed;
    private InputStream in;
    private long at;

    /** {@code names}: of {@code entries}, 7-Zip's list of the archive. */
    AgvnUnpack7zzPipe(String exe, AgvnArchiveKind.Volumes volumes, String password, List<Entry> entries, List<String> names,
                      File gamesRoot, AgvnUnpack.Listener listener) {
        this.entries = entries;
        this.volumes = volumes;
        this.password = password;
        this.gamesRoot = gamesRoot;
        starts = new long[entries.size() + 1];
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            items.add(new Item(names.get(i), e.size, e.dir, e.encrypted));
            starts[i + 1] = starts[i] + (e.dir ? 0 : e.size);
        }
        AgvnUnpack.Listener stop = new AgvnUnpack.Listener() {
            @Override
            public void onProgress(long doneBytes, long totalBytes, String name) {
                // told by the files as they are written
            }

            @Override
            public boolean cancelled() {
                return closed || listener.cancelled();
            }
        };
        List<String> command = Arrays.asList(exe, "x", "-so", "-bso0", "-bsp0", "-sccUTF-8", "-p" + (password != null ? password : ""),
                "--", volumes.first.getAbsolutePath());
        run = new FutureTask<>(() -> {
            try {
                return AgvnUnpack7zzProcess.run(command, null, from -> {
                    output.add(from);
                    try {
                        read.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }, null, null, stop);
            } finally {
                output.add(new ByteArrayInputStream(new byte[0])); // not started: nobody waits for it
            }
        });
    }

    @Override
    public List<Item> items() {
        return items;
    }

    @Override
    public InputStream open(int index) throws IOException {
        skipTo(starts[index]);
        long end = starts[index + 1];
        return new InputStream() {
            @Override
            public int read() throws IOException {
                byte[] one = new byte[1];
                return read(one, 0, 1) < 0 ? -1 : one[0] & 0xFF;
            }

            @Override
            public int read(byte[] b, int off, int len) throws IOException {
                return at >= end ? -1 : take(b, off, (int) Math.min(len, end - at));
            }
        };
    }

    /** Past the files that are not unpacked. */
    private void skipTo(long offset) throws IOException {
        if (in == null) {
            Thread t = new Thread(run, "agvn-7zz-pipe");
            t.setDaemon(true);
            t.start();
            try {
                in = output.take();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException(e);
            }
        }
        byte[] buffer = new byte[1 << 14];
        while (at < offset) take(buffer, 0, (int) Math.min(buffer.length, offset - at));
    }

    private int take(byte[] b, int off, int len) throws IOException {
        int n = in.read(b, off, len);
        if (n < 0) throw new EOFException("7-Zip's output ended");
        at += n;
        return n;
    }

    /** 7-Zip checks each file behind its last byte: only its end tells that all of them are whole. */
    @Override
    public void finish() throws AgvnUnpackException {
        try {
            skipTo(starts[items.size()]);
            if (in.read() >= 0) {
                closed = true;
                throw new IOException("more than the list tells");
            }
        } catch (IOException e) {
            throw failure(e, null, false);
        }
        AgvnUnpackException wrong = ended();
        if (wrong != null) throw wrong;
    }

    @Override
    public AgvnUnpackException failure(Exception e, Item item, boolean verified) {
        AgvnUnpackException wrong = ended();
        return wrong != null ? wrong : new AgvnUnpackException(Reason.DAMAGED, item != null ? item.path : null, 0, e);
    }

    /** What 7-Zip said went wrong; null for nothing. */
    private AgvnUnpackException ended() {
        AgvnUnpack7zzProcess.Outcome end;
        read.countDown();
        try {
            end = run.get();
        } catch (Exception e) { // the program could not be started
            return new AgvnUnpackException(Reason.UNSUPPORTED_METHOD, null, 0, e);
        }
        if (end.cancelled) return closed ? null : new AgvnUnpackException(Reason.CANCELLED);
        if (AgvnUnpack7zzErrors.ok(end.exit, end.errors)) return null;
        AgvnUnpackException e = AgvnUnpack7zz.failure(end, password, entries, volumes, gamesRoot);
        for (int i = 0; i < entries.size(); i++) // the file's own name for 7-Zip's
            if (entries.get(i).path.equals(e.detail)) return new AgvnUnpackException(e.reason, items.get(i).path, e.bytes, e);
        return e;
    }

    @Override
    public void close() {
        closed = true;
        read.countDown();
    }
}
