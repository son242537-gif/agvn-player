/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.webkit.WebResourceResponse;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A WOLF RPG Editor game (2.x, 3.x) on "Chạy nhẹ": wolf-web ({@link AgvnWolfWeb}) plays it on a page of the app's own,
 * assets/agvn/wolf.html. Only the player's choice in "Cách chạy", never the app's: the engine is new, plays no WMV
 * movie, and the way letters of a translated 2.x game show is not known. Windows stays the way such a game runs, and
 * nothing here offers the other while the engine is not published. The game's exe is its "page" in the library.
 *
 * <p>The page asks for the list of the game's files, then for parts of them as the game needs them: an archive of a
 * gigabyte is never read whole. The engine's saves are files too ({@link AgvnWolfSaves}). Pure Java but the answers.
 */
final class AgvnWolfGame {
    /** The page's name in the game's folder. */
    static final String PAGE = "agvn-wolf.html";
    private static final String PREFIX = "/__agvn/wolf/";
    static final String ENGINE = PREFIX + "engine/", FILES = PREFIX + "files.json", READ = PREFIX + "read/",
            SOUND_FONT = PREFIX + "soundfont.sf2";
    /** The most the engine asks for at once (wolf.mjs, SAB_PAYLOAD_BYTES). */
    static final int MAX_READ = 4 << 20;
    /** On every answer of the page: with it the browser gives the page and its workers memory they share. */
    private static final String ISOLATED = "Document-Isolation-Policy", HOW = "isolate-and-credentialless";

    private AgvnWolfGame() {}

    /** The exe that stands for the game in {@code gameDir}; null for no such game, and while wolf-web is not published. */
    static File exe(GameExeResolver.Engine engine, File gameDir, File exe) {
        return AgvnWolfWeb.PART.published() ? find(engine, gameDir, exe) : null;
    }

    static File find(GameExeResolver.Engine engine, File gameDir, File exe) {
        if (engine != GameExeResolver.Engine.WOLFRPG || exe == null || !exe.isFile()) return null;
        if (!gameDir.equals(exe.getParentFile())) return null;
        // its data beside the exe, loose or in one pack
        return AgvnRgssGame.child(gameDir, "Data") != null || AgvnRgssGame.child(gameDir, "Data.wolf") != null ? exe : null;
    }

    /** True for the "page" of such a game. */
    static boolean isExe(File index) {
        return GameExeResolver.isExe(index.getName());
    }

    /**
     * The app's answer for URL path {@code path}: {@code page} (wolf.html), the engine in {@code engine}, the game's files,
     * the sound font of MIDI music. Null for another address, answered as in any web game.
     */
    static WebResourceResponse serve(String path, File root, String page, File engine, Supplier<File> soundFont) {
        if (path == null || !path.startsWith(PREFIX) && !path.equals("/" + PAGE)) return null;
        WebResourceResponse answer = answer(path, root, page, engine, soundFont);
        Map<String, String> headers = new HashMap<>(AgvnHtmlResponse.HEADERS);
        headers.put(ISOLATED, HOW);
        answer.setResponseHeaders(headers);
        return answer;
    }

    private static WebResourceResponse answer(String path, File root, String page, File engine, Supplier<File> soundFont) {
        if (path.equals("/" + PAGE)) return AgvnHtmlResponse.text("text/html", page.getBytes(StandardCharsets.UTF_8), true);
        if (path.startsWith(ENGINE)) return AgvnEnginePart.serve(engine, path.substring(ENGINE.length() - 1));
        if (path.equals(SOUND_FONT)) {
            File font = soundFont.get();
            return AgvnEnginePart.serve(font.getParentFile(), "/" + font.getName());
        }
        if (path.equals(FILES)) return AgvnHtmlFs.json(files(root));
        byte[] part = path.startsWith(READ) ? read(root, path.substring(READ.length())) : null;
        if (part == null) return AgvnHtmlFs.missing();
        return AgvnHtmlResponse.file("application/octet-stream", null, new ByteArrayInputStream(part));
    }

    /**
     * The game's files for the engine, as JSON: [{"path":"Data/MapData/Map001.mps","sizeBytes":12}, ...]. Not the
     * programs, which it cannot run, nor what the app has put there, nor the saves of Windows ({@link AgvnWolfSaves}).
     */
    static String files(File root) {
        StringBuilder out = new StringBuilder("[");
        Path from = root.toPath();
        try {
            Files.walkFileTree(from, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes a) {
                    boolean saves = from.equals(dir.getParent()) && dir.getFileName().toString().equalsIgnoreCase("Save");
                    return saves ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes a) {
                    String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
                    if (!a.isRegularFile() || name.endsWith(".exe") || name.endsWith(".dll") || name.startsWith("agvn-")
                            || name.startsWith(".")) return FileVisitResult.CONTINUE;
                    String path = from.relativize(file).toString().replace(File.separatorChar, '/');
                    out.append(out.length() > 1 ? ",\n" : "").append("{\"path\":\"")
                            .append(path.replace("\\", "\\\\").replace("\"", "\\\""))
                            .append("\",\"sizeBytes\":").append(a.size()).append('}');
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException e) {
                    return FileVisitResult.CONTINUE; // one that cannot be read is missing, as on a PC
                }
            });
        } catch (IOException e) {
            android.util.Log.w("AGVN", "WOLF RPG game's files not listed", e);
        }
        return out.append(']').toString();
    }

    /** What {@code asked} ("offset/length/path of the file", the path URL-encoded) stands for: all of it, or null. */
    static byte[] read(File root, String asked) {
        String[] parts = asked.split("/", 3);
        if (parts.length < 3) return null;
        try {
            long offset = Long.parseLong(parts[0]);
            int length = Integer.parseInt(parts[1]);
            File file = offset < 0 || length < 0 || length > MAX_READ ? null : AgvnHtmlFiles.resolve(root, "/" + parts[2]);
            if (file == null) return null;
            byte[] bytes = new byte[length];
            try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
                in.seek(offset);
                in.readFully(bytes);
            }
            return bytes;
        } catch (IOException | NumberFormatException e) {
            return null;
        }
    }
}
