/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Reads the library off the screen's thread. It was read on it, twice each time the library opened, every card with its
 * settings and its icon, and the files of all the cards were looked for once more whenever one cover was ready: with
 * many games the app stood still meanwhile. What is asked for while a reading waits is done by one reading.
 *
 * @param <C> a game as its card holds it
 * @param <I> the same as the list shows it
 */
public final class AgvnLibraryLoad<C, I> {
    private static final Executor READER = Executors.newSingleThreadExecutor(task -> new Thread(task, "AgvnLibraryLoad"));

    private final Executor reader, screen;
    private final Supplier<List<C>> read;
    private final Function<List<C>, List<I>> describe;
    private final BiConsumer<List<C>, List<I>> shown;
    private int asked;
    private boolean again = true;
    /** Of the reader's thread only. */
    private List<C> cards;

    /** {@code shown} gets, on the screen's thread, the games read anew (null: only their pictures were) and the list. */
    public AgvnLibraryLoad(Supplier<List<C>> read, Function<List<C>, List<I>> describe, BiConsumer<List<C>, List<I>> shown) {
        this(READER, new Handler(Looper.getMainLooper())::post, read, describe, shown);
    }

    AgvnLibraryLoad(Executor reader, Executor screen, Supplier<List<C>> read, Function<List<C>, List<I>> describe,
                    BiConsumer<List<C>, List<I>> shown) {
        this.reader = reader;
        this.screen = screen;
        this.read = read;
        this.describe = describe;
        this.shown = shown;
    }

    /** The games, their settings and their pictures. */
    public void games() {
        ask(true);
    }

    /** A cover or an icon is ready: only what the list shows of the games read last. */
    public void pictures() {
        ask(false);
    }

    private synchronized void ask(boolean games) {
        again |= games;
        int me = ++asked;
        reader.execute(() -> run(me));
    }

    private void run(int me) {
        boolean games;
        synchronized (this) {
            if (me != asked) return; // a later one does it
            games = again;
            again = false;
        }
        long start = System.nanoTime();
        if (games) cards = read.get();
        List<I> items = describe.apply(cards);
        List<C> now = games ? new ArrayList<>(cards) : null;
        if (games) Log.i("AGVN", "library: " + items.size() + " games read in " + (System.nanoTime() - start) / 1_000_000 + " ms");
        screen.execute(() -> shown.accept(now, items));
    }
}
