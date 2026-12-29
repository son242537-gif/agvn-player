/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.FileUtils;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The files a page game's scripts wrote on "Chạy nhẹ" with Node's fs, by the paths they have for them: in the page's
 * storage, or in a folder ({@link AgvnHtmlDisk}), which counts first. For {@link AgvnWindowsPageSaves}.
 */
final class AgvnPageWritten {
    private final Map<String, String> page;
    private final File dir;
    private final long time;

    /** {@code page}: the page's storage, last changed at {@code time}; {@code dir}: the folder, there or not. */
    AgvnPageWritten(Map<String, String> page, File dir, long time) {
        this.page = page;
        this.dir = dir;
        this.time = time;
    }

    /** Those in the folder last. */
    List<String> paths() throws IOException {
        List<String> out = new ArrayList<>();
        for (String key : page.keySet()) if (key.startsWith(AgvnHtmlDisk.PREFIX)) out.add(key.substring(AgvnHtmlDisk.PREFIX.length()));
        int base = dir.getPath().length();
        for (File f : AgvnSaveCopy.files(new AgvnSaveLocations.Location(dir, "", null)))
            out.add(f.getPath().substring(base).replace(File.separatorChar, '/'));
        return out;
    }

    boolean has(String path) {
        return new File(dir, path).exists() || page.containsKey(AgvnHtmlDisk.PREFIX + path);
    }

    /** True when {@code there} was written after the one at {@code path}. */
    boolean older(String path, File there) {
        File own = new File(dir, path);
        return there.lastModified() > (own.isFile() ? own.lastModified() : time);
    }

    /** True when {@code there} holds the same as the one at {@code path}. */
    boolean same(String path, File there) throws IOException {
        File own = new File(dir, path);
        if (!there.isFile()) return false;
        return own.isFile() ? FileUtils.contentEquals(own, there) : Arrays.equals(bytes(path), Files.readAllBytes(there.toPath()));
    }

    void add(String path, File to, AgvnSaveCopy copy) throws IOException {
        File own = new File(dir, path);
        if (own.isFile()) copy.add(own, to);
        else copy.add(new ByteArrayInputStream(bytes(path)), to, System.currentTimeMillis());
    }

    private byte[] bytes(String path) {
        return AgvnHtmlDisk.bytes(page.get(AgvnHtmlDisk.PREFIX + path));
    }

    /** Beside the folder {@code dir}, in the game's: for the saves of {@code side} whose place others take now. */
    static File kept(File dir, String side) {
        String date = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
        return new File(dir.getParentFile(), "agvn-" + side + "-save-" + date);
    }
}
