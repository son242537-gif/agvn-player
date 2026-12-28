/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * The passwords that opened archives before, the last one first; {@link AgvnUnpackKeys} tries them on the next locked
 * archive. They stay on this phone: one per line in a file of the app's private storage that no backup takes along.
 * Never in the app's settings (those go into the log package, {@link DiagnosticsExporter}) and never in a log. The
 * player deletes them in "Cài đặt". Files only: never on the main thread.
 */
final class AgvnPasswords {
    /** Kept at most: each one is a try, a second long for some archives, before the player is asked. */
    static final int KEPT = 5;

    private final File file;

    AgvnPasswords(File file) {
        this.file = file;
    }

    static AgvnPasswords of(Context ctx) {
        return new AgvnPasswords(new File(ctx.getNoBackupFilesDir(), "agvn-archive-passwords.txt"));
    }

    List<String> read() {
        List<String> all = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8))
                if (!line.isEmpty() && all.size() < KEPT) all.add(line);
        } catch (IOException e) {
            // none yet
        }
        return all;
    }

    void remember(String password) {
        String line = password.replace("\r", "").replace("\n", "");
        if (line.isEmpty()) return;
        List<String> all = read();
        if (!all.isEmpty() && all.get(0).equals(line)) return;
        all.remove(line);
        all.add(0, line);
        try {
            Files.write(file.toPath(), all.subList(0, Math.min(KEPT, all.size())), StandardCharsets.UTF_8);
        } catch (IOException e) {
            // no room: asked for again next time
        }
    }

    boolean any() {
        return file.length() > 0;
    }

    void forget() {
        file.delete();
    }
}
