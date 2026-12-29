/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.agvn.AgvnArchiveReader.Item;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A web game whose pages are packed: in a package.nw beside the exe or in the exe itself, as NW.js takes them
 * ({@link AgvnWebPackZip}), or in an exe of Enigma Virtual Box ({@link AgvnWebPackEnigma}). "Chạy nhẹ" reads files, so
 * such a game ran on Windows only. Its pages are unpacked, into {@link #FOLDER} in the game's folder, without the parts
 * of NW.js; from then on the game is known by them ({@link GameExeResolver#detectEngine}) and runs as any other. What
 * lies loose beside the exe and the saves stay there, where Windows has them too ({@link AgvnWebPackPlace}). The files
 * the game came with are never written to: Windows still runs them. When they are replaced, the pages are old
 * ({@link AgvnWebPackMark}). Pure Java (JVM-testable); reads the storage.
 */
final class AgvnWebPack implements AgvnArchiveReader {
    /** In the game's folder; never renamed: games in the library start from there. */
    static final String FOLDER = "agvn-web";
    /** NW.js itself, beside the pages when a whole game is packed. */
    private static final List<String> RUNTIME_ENDS = Arrays.asList(".dll", ".exe", ".pak");
    private static final List<String> RUNTIME = Arrays.asList("icudtl.dat", "natives_blob.bin", "snapshot_blob.bin",
            "v8_context_snapshot.bin", "debug.log");
    private static final List<String> RUNTIME_FOLDERS = Arrays.asList("swiftshader/", "pnacl/");
    /** NW.js's own texts: a game may keep its languages in a folder of that name too. */
    private static final Pattern RUNTIME_TEXTS = Pattern.compile("locales/[^/]+\\.pak(\\.info)?");

    private final AgvnArchiveReader packed;
    private final File exe;
    /** The files that are unpacked, and where each is in {@link #packed}. */
    private final List<Item> items = new ArrayList<>();
    private final List<Integer> at = new ArrayList<>();
    /** What they take. */
    final long bytes;
    /** The game they are unpacked for. */
    private File gameDir;

    private AgvnWebPack(AgvnArchiveReader packed, String root, File exe) {
        this.packed = packed;
        this.exe = exe;
        long sum = 0;
        List<Item> all = packed.items();
        for (int i = 0; i < all.size(); i++) {
            Item item = all.get(i);
            String path = AgvnArchiveNames.clean(item.path);
            if (path == null || !path.startsWith(root) || path.length() == root.length()) continue;
            path = path.substring(root.length());
            if (runtime(path.toLowerCase(Locale.ROOT))) continue;
            items.add(new Item(path, item.size, item.dir, item.encrypted));
            at.add(i);
            sum += item.size;
        }
        bytes = sum;
    }

    private static boolean runtime(String path) {
        for (String folder : RUNTIME_FOLDERS) if (path.startsWith(folder)) return true;
        if (RUNTIME_TEXTS.matcher(path).matches()) return true;
        if (path.contains("/")) return false;
        for (String end : RUNTIME_ENDS) if (path.endsWith(end)) return true;
        return RUNTIME.contains(path);
    }

    /** Where {@code gameDir}'s pages were unpacked to, or null. */
    static File folder(File gameDir) {
        File dir = gameDir != null ? new File(gameDir, FOLDER) : null;
        return dir != null && dir.isDirectory() ? dir : null;
    }

    /** The folder with the game's own files: {@link #folder}, else {@code gameDir}. */
    static File filesOf(File gameDir) {
        File dir = folder(gameDir);
        return dir != null ? dir : gameDir;
    }

    /**
     * The pages packed in {@code gameDir} or in its {@code exe}, when "Chạy nhẹ" can run them; else null, as when they
     * are unpacked already and no others have come since. To be closed. Slow: off the main thread.
     */
    static AgvnWebPack find(File gameDir, File exe) {
        AgvnWebPackPlace.mend(gameDir);
        AgvnWebPackPlace.clear(gameDir);
        boolean older = folder(gameDir) != null;
        File nw = new File(gameDir, AgvnWebPackMark.NW), from = older ? AgvnWebPackMark.changed(gameDir, exe) : exe;
        if (older && from == null) return null;
        AgvnWebPack found = nw.isFile() ? of(() -> AgvnWebPackZip.open(nw), from) : null;
        if (found == null && from != null && from.isFile()) found = of(() -> AgvnWebPackZip.open(from), from);
        return found != null || from == null ? found : of(() -> AgvnWebPackEnigma.open(from), from);
    }

    private interface Opener {
        /** Null when the file is nothing of the kind. */
        AgvnArchiveReader open() throws IOException;
    }

    private static AgvnWebPack of(Opener opener, File exe) {
        AgvnArchiveReader packed = null;
        AgvnWebPack found = null;
        try {
            packed = opener.open();
            String root = packed != null ? root(packed.items()) : null;
            if (root != null) {
                AgvnWebPack pack = new AgvnWebPack(packed, root, exe);
                if (pack.runs()) found = pack;
            }
        } catch (IOException | AgvnUnpackException | RuntimeException e) {
            // damaged, or made in a way this does not know: the game runs on Windows, as before
        } finally {
            if (packed != null && found == null) packed.close();
        }
        return found;
    }

    /** The folder of the topmost package.json, "" or "name/"; null without one. */
    private static String root(List<Item> items) {
        String root = null;
        for (Item item : items) {
            String path = item.dir ? null : AgvnArchiveNames.clean(item.path);
            if (path == null || !path.substring(path.lastIndexOf('/') + 1).equalsIgnoreCase(AgvnNwjsGame.PACKAGE)) continue;
            String dir = path.substring(0, path.lastIndexOf('/') + 1);
            if (root == null || dir.length() < root.length()) root = dir;
        }
        return root;
    }

    /** Is there a page "Chạy nhẹ" takes? By the names, as {@link AgvnHtmlGame#indexFor} looks for it in a folder. */
    private boolean runs() throws IOException, AgvnUnpackException {
        Set<String> names = new HashSet<>();
        boolean tyrano = false, node = false;
        int json = -1;
        for (int i = 0; i < items.size(); i++) {
            String name = items.get(i).path.toLowerCase(Locale.ROOT);
            names.add(name);
            tyrano |= name.startsWith("tyrano/");
            node |= name.startsWith("node_modules/") || name.endsWith(".node") && !name.contains("/");
            if (name.equals(AgvnNwjsGame.PACKAGE)) json = i;
        }
        for (String www : new String[]{"www/", ""})
            if (names.contains(www + "index.html") && (names.contains(www + "js/rpg_core.js") || names.contains(www + "js/rmmz_core.js"))) return true;
        if (tyrano && names.contains("index.html")) return true;
        if (node || json < 0) return false;
        String text = text(json), page = AgvnNwjsGame.page(AgvnNwjsGame.main(text));
        return page != null && names.contains(page.toLowerCase(Locale.ROOT)) && !AgvnNwjsGame.NODE.matcher(text).find();
    }

    private String text(int index) throws IOException, AgvnUnpackException {
        try (InputStream in = open(index)) {
            byte[] buf = new byte[AgvnNwjsGame.MAX_PACKAGE];
            int n = 0, r;
            while (n < buf.length && (r = in.read(buf, n, buf.length - n)) > 0) n += r;
            return new String(buf, 0, n, StandardCharsets.UTF_8);
        }
    }

    /**
     * Unpacks them into {@link #FOLDER}, which is there only once all of it is, and closes the pack. The pages unpacked
     * from an older one are gone then, not before. {@code freeBytes}: the room to count on, -1 to ask the storage (tests).
     */
    File unpack(File gameDir, AgvnUnpack.Listener listener, long freeBytes) throws AgvnUnpackException {
        AgvnArchiveKind.Volumes named = new AgvnArchiveKind.Volumes();
        named.baseName = FOLDER;
        this.gameDir = gameDir;
        try {
            return AgvnWebPackPlace.settle(gameDir, AgvnUnpack.write(this, named, false, gameDir, listener, freeBytes).dir);
        } finally {
            AgvnWebPackPlace.mend(gameDir);
        }
    }

    @Override
    public void finish() throws AgvnUnpackException {
        AgvnWebPackPlace.ready(gameDir, exe);
    }

    @Override
    public List<Item> items() {
        return items;
    }

    @Override
    public InputStream open(int index) throws IOException, AgvnUnpackException {
        return packed.open(at.get(index));
    }

    @Override
    public AgvnUnpackException failure(Exception e, Item item, boolean verified) {
        return packed.failure(e, item, verified);
    }

    @Override
    public void close() {
        packed.close();
    }
}
