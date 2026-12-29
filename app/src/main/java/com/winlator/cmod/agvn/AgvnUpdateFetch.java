/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.R;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

/**
 * Brings the update's APK, hundreds of MB, over the network a phone has while it is carried around. {@link AgvnPartFetch}
 * does the download, which goes on from where it was; this waits, for as long as {@link #patienceMs}, when there is no
 * network the download may use: none at all, or only mobile data the player has not agreed to. Pure Java.
 */
final class AgvnUpdateFetch {
    /** No network the download may use came within {@link #patienceMs}. */
    static final class WaitedOut extends IOException {
        WaitedOut() {
            super("no network to go on with");
        }
    }

    /** Since the last bytes came: then the player is told, and what came stays. */
    static long patienceMs = 10 * 60 * 1000;
    /** How often the network is looked at. */
    static long lookMs = 1000;

    /** The network of this moment may be used. */
    private final BooleanSupplier usable;
    /** What AgvnPartFetch asks: the player stopped it, or its network may not be used any more. */
    private final AtomicBoolean stop = new AtomicBoolean();
    private volatile boolean cancelled;

    AgvnUpdateFetch(BooleanSupplier usable) {
        this.usable = usable;
    }

    /** The player's "Hủy", from any thread. */
    void cancel() {
        cancelled = true;
        stop.set(true);
    }

    boolean isCancelled() {
        return cancelled;
    }

    /**
     * Downloads {@code url} into {@code file}, going on from what is there. While it waits, {@code progress} hears the
     * same number again. Throws as {@link AgvnPartFetch#download} does.
     */
    void download(String url, long size, File file, AgvnPartFetch.Progress progress) throws IOException {
        long[] came = {now()};
        boolean[] any = {false};
        while (true) {
            go();
            while (file.length() != size && !usable.getAsBoolean()) {
                if (now() - came[0] > patienceMs) throw new WaitedOut();
                progress.at(file.length(), size);
                sleep();
            }
            long[] looked = {now()};
            try {
                AgvnPartFetch.download(url, size, file, (have, all) -> {
                    came[0] = now();
                    any[0] = true;
                    if (now() - looked[0] >= lookMs) {
                        looked[0] = now();
                        if (!usable.getAsBoolean()) stop.set(true);
                    }
                    progress.at(have, all);
                }, stop);
                return;
            } catch (AgvnPartFetch.Refused e) {
                throw e;
            } catch (IOException e) {
                if (cancelled) throw new AgvnPartFetch.Stopped();
                if (e instanceof AgvnPartFetch.Stopped) continue; // the network changed: see above
                // full storage does not mend itself, nor does a server that was never reached; one that was may come back
                if (AgvnPartDialog.why(e) == R.string.agvn_part_write || usable.getAsBoolean() && !any[0]
                        || now() - came[0] > patienceMs) throw e;
            }
        }
    }

    /** {@link AgvnPartFetch#verify}, which "Hủy" ends too. */
    boolean verify(File file, long size, String sha256) throws IOException {
        go();
        return AgvnPartFetch.verify(file, size, sha256, stop);
    }

    private void go() throws AgvnPartFetch.Stopped {
        stop.set(false);
        if (cancelled) throw new AgvnPartFetch.Stopped();
    }

    private void sleep() throws AgvnPartFetch.Stopped {
        try {
            Thread.sleep(lookMs);
        } catch (InterruptedException e) {
            throw new AgvnPartFetch.Stopped();
        }
        if (cancelled) throw new AgvnPartFetch.Stopped();
    }

    private static long now() {
        return System.nanoTime() / 1_000_000;
    }
}
