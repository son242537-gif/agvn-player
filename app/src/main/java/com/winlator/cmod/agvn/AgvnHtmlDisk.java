/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceResponse;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.function.Supplier;

/**
 * window.{@value #NAME}: the files a page game writes with Node's fs (assets/agvn/html-disk.js), in {@value #FOLDER}/ of
 * the game's folder. They were in the page's own storage, 5 MB at most, and a picture a plugin had saved was at no
 * address the page could show. What is here is answered before the game's own file of that name, which is never touched
 * ({@link #answer}). Written only for a game whose player turned it on ({@link AgvnHtmlChoices#FILES}); read always.
 *
 * <p>The page calls on a thread of WebView's and waits; a file is whole or not there, as it takes its name at the end.
 */
final class AgvnHtmlDisk {
    static final String NAME = "AgvnDisk", FOLDER = "agvn-files";
    static final String ZIP = "web-files"; // its folder in an exported zip
    /** Of the page's storage: the key of a file it keeps there, and the start of one that is bytes (html-compat.js). */
    static final String PREFIX = "agvn_fs:", BYTES = "\0agvn-b64:";

    private final File root;
    private final Supplier<File> place;
    private final boolean on;
    private final Runnable wrote;
    private File dir;
    private volatile boolean used;

    /**
     * For the page in {@code root}; {@code place}: the folder {@value #FOLDER}/ goes in; {@code on}: files are written
     * there; {@code wrote}: runs when the page writes one and they are not.
     */
    AgvnHtmlDisk(File root, Supplier<File> place, boolean on, Runnable wrote) {
        this.root = root;
        this.place = place;
        this.on = on;
        this.wrote = wrote;
    }

    /** Adds the folder to {@code places}, after the game's saves, for a game whose first page is {@code index}. */
    static void add(List<AgvnSaveLocations.Location> places, String index, File agvnPlayer, boolean light) {
        if (index.isEmpty()) return;
        File at = AgvnHtmlStorePlace.folder(AgvnLightGame.folderOf(new File(index)), agvnPlayer);
        places.add(new AgvnSaveLocations.Location(new File(at, FOLDER), ZIP, null, light));
    }

    private synchronized File dir() {
        if (dir != null) return dir;
        File at = new File(place.get(), FOLDER);
        String[] there = at.list();
        used = there != null && there.length > 0;
        return dir = at;
    }

    /** "on"; "used": off, but there are files; "" for neither. */
    @JavascriptInterface
    public String state() {
        dir();
        return on ? "on" : used ? "used" : "";
    }

    @JavascriptInterface
    public void wrote() {
        wrote.run();
    }

    @JavascriptInterface
    public boolean has(String path) {
        File f = at(path);
        return f != null && f.isFile();
    }

    @JavascriptInterface
    public synchronized boolean remove(String path) {
        File f = at(path);
        return f != null && f.isFile() && f.delete();
    }

    /** {@code data} is the file, or its bytes in base64; false: it cannot be written here, and what was there is. */
    @JavascriptInterface
    public synchronized boolean write(String path, String data, boolean base64) {
        File to = at(path), part = new File(dir(), "new" + AgvnSaveCopy.PART);
        if (to == null || to.isDirectory()) return false;
        try {
            byte[] bytes = base64 ? Base64.getDecoder().decode(data) : data.getBytes(StandardCharsets.UTF_8);
            File folder = to.getParentFile();
            if (!folder.isDirectory() && !folder.mkdirs()) return false;
            try (FileOutputStream out = new FileOutputStream(part)) {
                out.write(bytes);
            }
            AgvnSaveCopy.replace(part, to);
            return used = true;
        } catch (IOException | RuntimeException e) { // a full phone, a name the memory card does not take
            Log.w("AGVN", "a file of the page's not written: " + path, e);
            return false;
        } finally {
            part.delete();
        }
    }

    /** True when {@code text} was added to a file that is here. */
    @JavascriptInterface
    public synchronized boolean append(String path, String text) {
        File f = at(path);
        if (f == null || !f.isFile()) return false;
        try (FileOutputStream out = new FileOutputStream(f, true)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (IOException e) {
            Log.w("AGVN", "a file of the page's not added to: " + path, e);
            return false;
        }
    }

    /** The file whose text in the page's storage is {@code value}. */
    static byte[] bytes(String value) {
        return value.startsWith(BYTES) ? Base64.getDecoder().decode(value.substring(BYTES.length())) : value.getBytes(StandardCharsets.UTF_8);
    }

    /** The file of the page's path {@code path}, there or not, found ignoring case; null for one that is no path here. */
    private File at(String path) {
        String inRoot = AgvnHtmlFiles.withoutRootName(root, path.replace("%", "%25"));
        File at = dir();
        for (String part : (inRoot != null ? AgvnHtmlFiles.decode(inRoot) : path).split("/")) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..") || part.endsWith(AgvnSaveCopy.PART)) return null;
            File exact = new File(at, part);
            String[] names = exact.exists() ? null : at.list();
            if (names != null) for (String name : names) if (name.equalsIgnoreCase(part)) exact = new File(at, name);
            at = exact;
        }
        return at.equals(dir()) ? null : at;
    }

    /** The answer for {@code urlPath}, else {@code game}'s: a file, its facts, or a folder's names with the game's. */
    WebResourceResponse answer(String method, String urlPath, Supplier<WebResourceResponse> game) {
        if (urlPath == null || !used) return game.get();
        boolean asks = AgvnHtmlFs.handles(urlPath);
        File f = at(AgvnHtmlFiles.decode(asks ? AgvnHtmlFs.path(urlPath) : urlPath));
        try {
            if (!asks && f != null && f.isFile()) {
                String mime = AgvnHtmlFiles.mimeType(urlPath);
                if ("HEAD".equalsIgnoreCase(method)) return AgvnHtmlFs.json("");
                return AgvnHtmlResponse.file(mime, AgvnHtmlFiles.isText(mime) ? "UTF-8" : null, new FileInputStream(f));
            }
            if (!asks) return game.get();
            if (f == null) f = dir(); // the game's folder itself
            String op = AgvnHtmlFs.op(urlPath);
            if (op.equals("stat") && f.isFile()) return AgvnHtmlFs.json(AgvnHtmlFs.stat(false, f.length(), f.lastModified()));
            WebResourceResponse answer = game.get();
            if (!f.isDirectory()) return answer;
            boolean there = answer.getStatusCode() == 200;
            if (op.equals("list")) return AgvnHtmlFs.json(list(there ? text(answer.getData()) : "[]", f));
            return there ? answer : AgvnHtmlFs.json(AgvnHtmlFs.stat(true, 0, f.lastModified()));
        } catch (IOException e) {
            return game.get();
        }
    }

    /** {@code game}, the list of a folder of the game, with what {@code dir} has of the page's. */
    static String list(String game, File dir) {
        JsonArray all = JsonParser.parseString(game).getAsJsonArray();
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) {
            boolean known = f.getName().endsWith(AgvnSaveCopy.PART);
            for (JsonElement e : all) known |= e.getAsJsonObject().get("name").getAsString().equalsIgnoreCase(f.getName());
            if (known) continue;
            JsonObject entry = new JsonObject();
            entry.addProperty("name", f.getName());
            entry.addProperty("dir", f.isDirectory());
            all.add(entry);
        }
        return all.toString();
    }

    private static String text(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
