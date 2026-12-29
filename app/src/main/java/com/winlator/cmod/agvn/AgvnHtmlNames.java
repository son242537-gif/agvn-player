/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * The names in the folders of a web game, to find one ignoring upper and lower case as Windows does. Each look read the
 * whole folder, and a picture a game lacks is looked for up to five times: 16 ms each on a PC in a folder of 5000 files,
 * while a page that asks with fs.existsSync stands still. A folder is now read once and kept until its time changes,
 * which the system sets when a file comes, goes or gets another name, whoever does it. That time counts whole seconds on
 * some memory cards, so a folder changed in the last {@link #SETTLED} ms is read each time; and should a phone's storage
 * tell an old time, a folder is read again after {@link #LONGEST} ms.
 */
final class AgvnHtmlNames {
    static final long SETTLED = 3000, LONGEST = 30000;
    /** The folders kept, those asked for last; a game has some twenty. */
    private static final int MOST = 32;
    private static final Map<String, AgvnHtmlNames> KEPT = new LinkedHashMap<String, AgvnHtmlNames>(MOST, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, AgvnHtmlNames> eldest) {
            return size() > MOST;
        }
    };

    private final long time, read;
    private final Map<String, String> names = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    private AgvnHtmlNames(long time, long read, String[] list) {
        this.time = time;
        this.read = read;
        for (String name : list) names.putIfAbsent(name, name);
    }

    /** The file or folder of {@code dir} with {@code name} in any case, or null. */
    static File find(File dir, String name) {
        AgvnHtmlNames in = of(dir, System.currentTimeMillis());
        return in != null ? in.file(dir, name) : null;
    }

    File file(File dir, String name) {
        String real = names.get(name);
        return real != null ? new File(dir, real) : null;
    }

    /** What is in {@code dir} at {@code now}; null when it cannot be read. */
    static AgvnHtmlNames of(File dir, long now) {
        String at = dir.getPath();
        long time = dir.lastModified(); // before the list: a file that comes in between is found the next time
        synchronized (KEPT) {
            AgvnHtmlNames kept = KEPT.get(at);
            if (kept != null && kept.time == time && Math.abs(now - kept.read) < LONGEST) return kept;
        }
        String[] list = dir.list();
        AgvnHtmlNames read = list != null ? new AgvnHtmlNames(time, now, list) : null;
        synchronized (KEPT) {
            if (read != null && time > 0 && now - time > SETTLED) KEPT.put(at, read);
            else KEPT.remove(at);
        }
        return read;
    }
}
