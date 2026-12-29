/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

/**
 * The one place kept in a web game ({@link AgvnHtmlResume}): a text in a file of its own, replaced whole. Any thread.
 * Pure Java.
 */
final class AgvnHtmlResumeFile {
    /** The player's saves; not the options, nor what a plugin writes for itself, at each start even. */
    private static final Pattern SLOT = Pattern.compile("file\\d+\\.(?:rpgsave|rmmzsave)");

    private final File file;
    /** Written or offered since the game was opened: this session's, to be gone when the player quits. */
    private boolean ours, closed;

    AgvnHtmlResumeFile(File dir, String key) {
        file = new File(dir, key);
    }

    synchronized boolean exists() {
        return file.length() > 0;
    }

    /** Something to go on with: a place the player has saved after, here or in the Windows version, is dropped. */
    synchronized boolean stands(File saves) {
        File[] slots = saves.listFiles((dir, name) -> SLOT.matcher(name).matches());
        if (slots != null) for (File slot : slots) if (slot.lastModified() > time()) drop();
        return exists();
    }

    long time() {
        return file.lastModified();
    }

    /** What was written; "" for nothing, which the page then says does not load. */
    synchronized String read() {
        try {
            return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    /** False when it could not be written, and the one before is still there. */
    synchronized boolean write(String text) {
        if (closed || text == null || text.isEmpty()) return false;
        File part = new File(file.getPath() + ".part");
        try {
            Files.createDirectories(file.getParentFile().toPath());
            Files.write(part.toPath(), text.getBytes(StandardCharsets.UTF_8));
            Files.move(part.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            ours = true;
            return true;
        } catch (IOException e) {
            part.delete();
            return false;
        }
    }

    synchronized void offered() {
        ours = true;
    }

    synchronized void drop() {
        file.delete();
    }

    /** The player went on without it. One that was not offered yet stays for the next time. */
    synchronized void passed() {
        if (ours) drop();
    }

    /** Nothing is written from now on; after a {@code quit} of the player's there is nothing to go on with. */
    synchronized void close(boolean quit) {
        closed = true;
        if (quit) passed();
    }
}
