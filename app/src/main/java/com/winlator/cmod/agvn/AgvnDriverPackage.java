/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Installs a graphics driver from its package: a ZIP with the driver's library and a meta.json that names both. It
 * comes from somebody else's repository or from the player's own files, so it is refused whole when it is cut short,
 * lacks its library or writes outside its folder, and nothing of it stays. What a broken package had left in "tmp" was
 * unpacked over by the next one and became part of it, and showed up meanwhile as a driver of its own. Pure Java.
 */
public final class AgvnDriverPackage {
    private AgvnDriverPackage() {}

    /**
     * Unpacks {@code zip} into a folder of {@code drivers} with the driver's name, and returns that name; "" when the
     * package is no whole driver, or a driver of that name is there already. One at a time: all go through one folder.
     */
    public static synchronized String install(InputStream zip, File drivers) throws IOException {
        File tmp = new File(drivers, "tmp");
        FileUtils.delete(tmp);
        try {
            unpack(zip, tmp);
            String name = name(tmp);
            File driver = new File(drivers, name);
            return !name.isEmpty() && !driver.exists() && tmp.renameTo(driver) ? name : "";
        } finally {
            FileUtils.delete(tmp);
        }
    }

    private static void unpack(InputStream zip, File dir) throws IOException {
        if (zip == null || !dir.mkdirs()) throw new IOException("cannot unpack a driver to " + dir);
        try (ZipInputStream in = new ZipInputStream(zip)) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                if (e.isDirectory()) continue; // made with the first file in it
                File out = AgvnArchiveNames.target(dir, e.getName());
                if (out == null) throw new IOException("the driver package writes outside its folder: " + e.getName());
                File parent = out.getParentFile();
                if (!parent.isDirectory() && !parent.mkdirs()) throw new IOException("cannot create " + parent);
                Files.copy(in, out.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    /** The name in the package's meta.json, which becomes its folder's; "" when that file or the library is missing. */
    private static String name(File dir) {
        try {
            JsonObject meta = JsonParser.parseString(FileUtils.readString(new File(dir, "meta.json"))).getAsJsonObject();
            String name = meta.get("name").getAsString();
            boolean whole = new File(dir, meta.get("libraryName").getAsString()).isFile();
            return whole && name.indexOf('/') < 0 ? name : "";
        } catch (RuntimeException e) { // no JSON, or without one of the two
            return "";
        }
    }
}
