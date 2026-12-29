/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A game's files against the list that came with it ({@link AgvnFileList}): which are missing, and which are not the
 * listed ones (a download or an unpacking that went wrong, a file changed since). Pure Java (JVM-testable).
 */
final class AgvnFileCheck {
    /** Paths in the game's folder. What cannot be read counts as changed. */
    final List<String> missing = new ArrayList<>(), changed = new ArrayList<>();
    /** How many files the list has; 0: no list came with the game. */
    final int files;

    private AgvnFileCheck(int files) {
        this.files = files;
    }

    boolean good() {
        return missing.isEmpty() && changed.isEmpty();
    }

    /** Reads every listed file of the game in {@code game}: minutes for several GB. Null when cancelled. */
    static AgvnFileCheck run(File game, AgvnUnpack.Listener listener) {
        AgvnFileList list = AgvnFileList.find(game);
        if (list == null) return new AgvnFileCheck(0);
        MessageDigest sha;
        try {
            sha = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) { // every Android has it
            throw new IllegalStateException(e);
        }
        AgvnFileCheck check = new AgvnFileCheck(list.files.size());
        long total = 0, done = 0;
        for (String path : list.files.keySet()) total += new File(list.dir, path).length();
        byte[] buffer = new byte[1 << 18];
        for (Map.Entry<String, String> e : list.files.entrySet()) {
            String path = e.getKey();
            File file = new File(list.dir, path);
            if (!file.isFile()) {
                check.missing.add(path);
                continue;
            }
            try (InputStream in = new FileInputStream(file)) {
                for (int n; (n = in.read(buffer)) > 0; ) {
                    if (listener.cancelled()) return null;
                    sha.update(buffer, 0, n);
                    done += n;
                    listener.onProgress(done, total, path);
                }
                if (!String.format(Locale.ROOT, "%064x", new BigInteger(1, sha.digest())).equals(e.getValue())) check.changed.add(path);
            } catch (IOException unreadable) {
                sha.reset();
                check.changed.add(path);
            }
        }
        return check;
    }
}
