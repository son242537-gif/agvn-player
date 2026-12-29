/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;
import android.webkit.JavascriptInterface;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * window.{@value #NAME} of a page game that is no RPG Maker one (Tyrano, NW.js, Electron): its saves in a file
 * ({@link AgvnHtmlStoreFile}). Such a game keeps them in the page's own storage (localStorage): gone with the app's data,
 * and out of reach of "Xuất save", "Nhập save" and a new version of the game in another folder.
 *
 * <p>assets/agvn/html-store.js, the page's first script, asks for the file before the game runs ({@link #read}), then
 * hands over what changed ({@link #put}, {@link #done}). The page's storage is what counts, and the file follows it.
 * WebView calls these methods on a thread of its own while the page waits, so the file is written on another one.
 */
final class AgvnHtmlStore {
    static final String NAME = "AgvnPageStore", SCRIPT = "agvn/html-store.js";
    /** Between two writes while the game is played: one that keeps a large store changing costs 50 KB a second at most. */
    private static final long PAUSE_MS = 3_000, BYTES_PER_MS = 50, AFTER_ERROR_MS = 30_000;

    private final AgvnHtmlStoreFile file;
    private final ExecutorService writer = Executors.newSingleThreadExecutor(r -> new Thread(r, "AgvnHtmlStore"));
    /** The page's keys and values as it handed them over, each a JSON text. */
    private final Map<String, String> entries = new TreeMap<>();
    /** {@link #entries} are all the page has: while they are a part of it they are not written. */
    private boolean complete;
    /** The page has begun to hand over what it has; some of it is not in the file. */
    private boolean begun, changed;
    /** The file holds {@link #entries} as they are. */
    private boolean kept;
    /** No write before this time, in ms of {@link System#nanoTime}, but when the page is being left. */
    private long next = Long.MIN_VALUE;

    AgvnHtmlStore(AgvnHtmlStoreFile file) {
        this.file = file;
    }

    /** For the game whose first page is {@code index}; {@code first}: what it starts with when it has never kept anything. */
    static AgvnHtmlStore of(Context ctx, File index, Supplier<Map<String, String>> first) {
        AgvnHtmlStoreFile file = AgvnHtmlStoreFile.of(ctx, index);
        file.first = first;
        return new AgvnHtmlStore(file);
    }

    /** The file the page is to take, or null when it goes on with what it has; {@code empty}: it has nothing. */
    @JavascriptInterface
    public String read(boolean empty) {
        boolean first;
        synchronized (entries) {
            first = !begun; // later the game itself emptied it
        }
        return file.forPage(empty && first);
    }

    /** The page has all that {@link #read} gave; not {@code whole}: it cannot use it, and has what it had. */
    @JavascriptInterface
    public void taken(boolean whole) {
        file.taken(whole);
    }

    /** What follows is all the page has. */
    @JavascriptInterface
    public void begin() {
        synchronized (entries) {
            begun = changed = true;
            complete = kept = false;
            entries.clear();
        }
    }

    /** {@code value} null: the page has {@code key} no more. */
    @JavascriptInterface
    public void put(String key, String value) {
        synchronized (entries) {
            changed = true;
            kept = false;
            if (value != null) entries.put(key, value);
            else entries.remove(key);
        }
    }

    /** The page has handed over every change, as it does every 2 seconds; {@code now}: it is being left. */
    @JavascriptInterface
    public void done(boolean now) {
        synchronized (entries) {
            complete = true;
            if (!changed || writer.isShutdown() || !now && System.nanoTime() / 1_000_000 < next) return;
            changed = false;
            next = Long.MAX_VALUE; // until this one is written
            Map<String, String> all = new TreeMap<>(entries);
            writer.execute(() -> write(all));
        }
    }

    private void write(Map<String, String> all) {
        long wait = AFTER_ERROR_MS;
        boolean failed = false;
        try {
            wait = PAUSE_MS + file.write(all) / BYTES_PER_MS;
        } catch (IOException | RuntimeException e) { // a full phone: the page has them all still
            Log.w("AGVN", "the page's saves not written to their file", e);
            failed = true;
        }
        synchronized (entries) {
            changed |= failed;
            kept = !changed;
            next = System.nanoTime() / 1_000_000 + wait;
        }
    }

    /** The page is gone; what is not in the file yet still goes there. */
    void close() {
        synchronized (entries) {
            if (complete) done(true);
            writer.shutdown();
        }
    }

    /** All the page has handed over is in the file. */
    boolean whole() {
        synchronized (entries) {
            return complete && kept;
        }
    }

    /** Waits for that, at most 10 seconds. */
    boolean written() throws InterruptedException {
        return writer.awaitTermination(10, TimeUnit.SECONDS);
    }
}
